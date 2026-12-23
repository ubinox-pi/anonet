/*
 * Copyright (c) 2026 Ramjee Prasad
 * Licensed under a custom Non-Commercial, Attribution, Share-Alike License.
 * See the LICENSE file in the project root for full license information.
 *
 * Project: anonet-client
 * Package: com.anonet.anonetclient.lan
 * Created by: Ashish Kushwaha on 19-01-2026 21:50
 * File: LanDiscoveryService.java
 *
 * This source code is intended for educational and non-commercial purposes only.
 * Redistribution and use in source and binary forms, with or without modification,
 * are permitted provided that the following conditions are met:
 *   - Attribution must be given to the original author.
 *   - The code must be shared under the same license.
 *   - Commercial use is strictly prohibited.
 *
 */

package com.anonet.anonetclient.lan;

import com.anonet.anonetclient.identity.LocalIdentity;
import com.anonet.anonetclient.logging.AnonetLogger;

import java.net.InetAddress;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public final class LanDiscoveryService {

    private static final AnonetLogger LOG = AnonetLogger.get(LanDiscoveryService.class);
    private static final int CLEANUP_INTERVAL_MS = 5000;

    private final LocalIdentity localIdentity;
    private final Map<String, LanPeer> discoveredPeers;
    private final AtomicBoolean running;
    private final ScheduledExecutorService cleanupScheduler;

    private LanBroadcaster broadcaster;
    private LanListener listener;
    private Runnable onPeersChangedCallback;

    public LanDiscoveryService(LocalIdentity localIdentity) {
        this.localIdentity = localIdentity;
        this.discoveredPeers = new ConcurrentHashMap<>();
        this.running = new AtomicBoolean(false);
        this.cleanupScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = new Thread(r, "LanDiscoveryCleanup");
            thread.setDaemon(true);
            return thread;
        });
    }

    private java.util.function.Supplier<byte[]> advertisement;

    public void advertise(java.util.function.Supplier<byte[]> value) {
        this.advertisement = value;
    }

    public void start() {
        if (running.compareAndSet(false, true)) {
            String fingerprint = localIdentity.getFingerprint();

            broadcaster = new LanBroadcaster(fingerprint);
            listener = new LanListener(fingerprint, this::onPeerDiscovered);

            broadcaster.advertise(advertisement);
            try {
                listener.start();
                broadcaster.start();
            } catch (RuntimeException failure) {
                stop();
                throw failure;
            }

            cleanupScheduler.scheduleAtFixedRate(
                    this::cleanupStalePeers,
                    CLEANUP_INTERVAL_MS,
                    CLEANUP_INTERVAL_MS,
                    TimeUnit.MILLISECONDS
            );
            LOG.info("LAN discovery started, broadcasting on port %d", LanDiscoveryProtocol.DISCOVERY_PORT);
        }
    }

    public void stop() {
        if (running.compareAndSet(true, false)) {
            cleanupScheduler.shutdownNow();

            if (broadcaster != null) {
                broadcaster.stop();
            }
            if (listener != null) {
                listener.stop();
            }

            discoveredPeers.clear();
        }
    }

    public void setOnPeersChangedCallback(Runnable callback) {
        this.onPeersChangedCallback = callback;
    }

    public List<LanPeer> getDiscoveredPeers() {
        return new ArrayList<>(discoveredPeers.values());
    }

    public int getPeerCount() {
        return discoveredPeers.size();
    }

    public boolean isRunning() {
        return running.get();
    }

    public void setDhtPort(int port) {
        if (broadcaster != null) {
            broadcaster.setDhtPort(port);
        }
    }

    private void onPeerDiscovered(InetAddress address, com.anonet.anonetclient.dht.PeerAnnouncement record) {
        var ports = record.getPortCandidates();
        if (ports.isEmpty() || record.isExpired(30_000)) return;
        var peer = new LanPeer(address, record.getFingerprint(), ports.size() > 1 ? ports.get(1) : 0);
        peer.setAnnouncement(record);
        LanPeer old = discoveredPeers.put(record.getFingerprint(), peer);
        if (old == null || !old.getIpAddress().equals(address)
                || !old.getAnnouncement().getUsername().equals(record.getUsername())
                || !old.getAnnouncement().getPortCandidates().equals(ports)) notifyPeersChanged();
    }

    private void cleanupStalePeers() {
        Instant cutoffTime = Instant.now().minusMillis(LanDiscoveryProtocol.PEER_TIMEOUT_MS);
        boolean removed = discoveredPeers.entrySet().removeIf(
                entry -> entry.getValue().getLastSeen().isBefore(cutoffTime)
        );

        if (removed) {
            notifyPeersChanged();
        }
    }

    private void notifyPeersChanged() {
        if (onPeersChangedCallback != null) {
            onPeersChangedCallback.run();
        }
    }
}
