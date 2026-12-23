/* ANONET • Copyright (c) 2026 Ramjee Prasad. See LICENSE. */
package com.anonet.anonetclient.ui;

import com.anonet.anonetclient.dht.*;
import com.anonet.anonetclient.identity.*;
import com.anonet.anonetclient.lan.*;
import com.anonet.anonetclient.logging.AppEvent;
import com.anonet.anonetclient.relay.RelayDialer;
import com.anonet.anonetclient.relay.RelayPool;
import java.io.IOException;
import com.anonet.anonetclient.transfer.FileTransferService;
import com.anonet.anonetclient.transfer.FileTransferService.*;
import java.net.*;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

/** One lifecycle per desktop session. All network work happens off the UI thread. */
final class Connections implements AutoCloseable {
    private final LocalIdentity identity;
    private final String handle;
    private final AppSettings settings;
    private final Runnable changed;
    private final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor(Thread.ofVirtual().factory());
    private final LanDiscoveryService lan;
    private volatile DhtClient dht;
    private final RelayPool relays;
    private volatile boolean stopped;
    private volatile int receivePort;
    private volatile String lanState = "Starting";
    private volatile String dhtState = "Off";
    final FileTransferService transfers;

    Connections(LocalIdentity me, AppSettings settings, Consumer<Job> events, Consent consent, Runnable changed) {
        identity = me;
        this.settings = settings;
        this.changed = changed;
        handle = Username.fromFingerprint(settings.getDisplayName(), me.getFingerprint()).toString();
        relays = new RelayPool(me,handle,settings.getRelays());
        lan = new LanDiscoveryService(me);
        transfers = new FileTransferService(me, settings.getMaxConnections(), new IdentityManager().getAnonetDirectory(), events, consent);
    }

    private void notifyChange() { if (!stopped) changed.run(); }

    void start() {
        timer.execute(() -> {
            synchronized (this) {
                if (stopped) return;
                relays.start((address, socket) -> transfers.incoming(socket, Route.INTERNET, address), this::notifyChange);
                try { receivePort = transfers.listen(); AppEvent.LISTENING.record(); }
                catch (Exception e) { lanState = "Receiver unavailable"; AppEvent.LISTEN_FAILED.record(); }
                if (settings.isAutoStartDht()) {
                    dht = new DhtClient(identity, settings.getDisplayName(), 51840);
                    try { dht.start(); dhtState = "Waiting for peers"; AppEvent.DIRECTORY_ON.record(); }
                    catch (Exception e) { dhtState = "Unavailable"; AppEvent.DIRECTORY_ERROR.record(); }
                } else AppEvent.DIRECTORY_OFF.record();
                if (receivePort > 0) {
                    try {
                        lan.advertise(() -> PeerAnnouncement.create(handle, identity.getFingerprint(), identity.getPublicKey(),
                                ports(), identity.getPrivateKey()).toBytes());
                        lan.setOnPeersChangedCallback(() -> {
                            if (stopped) return;
                            AppEvent.NEARBY_CHANGED.record();
                            if (dht != null && dht.isRunning()) {
                                for (var peer : nearby()) if (peer.getDhtPort() > 0)
                                    dht.bootstrap(new InetSocketAddress(peer.getIpAddress(), peer.getDhtPort()));
                            }
                            notifyChange();
                        });
                        lan.start();
                        lanState = "Listening";
                        AppEvent.DISCOVERY_ON.record();
                    } catch (Exception e) { lanState = "Discovery unavailable"; AppEvent.DISCOVERY_FAILED.record(); }
                }
                if (dht != null && dht.isRunning()) timer.scheduleWithFixedDelay(() -> {
                    if (stopped) return;
                    if (receivePort > 0) dht.announce(ports());
                    notifyChange();
                }, 2, 60, TimeUnit.SECONDS);
                notifyChange();
            }
        });
    }

    private List<Integer> ports() {
        return dht != null && dht.isRunning() ? List.of(receivePort, dht.getNode().getActualPort()) : List.of(receivePort);
    }

    List<LanPeer> nearby() { return lan.getDiscoveredPeers(); }
    String localStatus() { return lanState + (receivePort > 0 ? "  ·  TCP " + receivePort : ""); }
    List<RelayPool.Status> relayStatuses() { return relays.statuses(); }

    String internetStatus() {
        var statuses = relayStatuses();
        if (statuses.isEmpty()) return "";
        if (statuses.size() == 1) return statuses.getFirst().online() ? "Relay online" : statuses.getFirst().state();
        long online = statuses.stream().filter(RelayPool.Status::online).count();
        return online + "/" + statuses.size() + " relays online";
    }
    String directoryStatus() {
        if (dht == null || !dht.isRunning()) return dhtState;
        return dht.getKnownPeersCount() + " peers  ·  " + (dht.getNode().announced() ? "Published" : "Publication pending");
    }

    boolean addNode(String input) throws Exception {
        if (dht == null || !dht.isRunning()) throw new IllegalStateException("Enable peer discovery in Settings first.");
        var addr = RelayDialer.Endpoint.parse(input.trim());
        var endpoint = new InetSocketAddress(addr.host(), addr.port());
        if (!dht.getNode().ping(endpoint).get(3,TimeUnit.SECONDS)) return false;
        dht.bootstrap(endpoint);
        if (receivePort > 0) dht.announce(ports());
        return true;
    }

    Optional<PeerAnnouncement> lookup(String query) throws Exception {
        var local = nearby().stream().map(LanPeer::getAnnouncement)
                .filter(p -> query.equals(p.getUsername()) || query.equals(p.getFingerprint())).toList();
        if (local.size() > 1) throw new IllegalArgumentException("Multiple matches. Use the full contact card.");
        if (local.size() == 1) return Optional.of(local.getFirst());
        try {
            var result = relays.lookup(query);
            if (result.isPresent()) return result;
        } catch (IOException e) {
            if (dht == null || !dht.isRunning()) throw e;
        }
        if (dht == null || !dht.isRunning()) return Optional.empty();
        return (query.contains("#") ? dht.lookup(query) : dht.lookupByFingerprint(query))
                .get(11, TimeUnit.SECONDS);
    }

    String presence(String fingerprint) throws Exception {
        if (direct(fingerprint).isPresent()) return "Nearby";
        try {
            if (relays.lookup(fingerprint).isPresent()) return "On relay";
        } catch (IOException e) {
            if (dht == null || !dht.isRunning()) throw e;
        }
        if (dht != null && dht.isRunning() && dht.lookupByFingerprint(fingerprint).get(11,TimeUnit.SECONDS).isPresent())
            return "Directory only";
        return "Unavailable";
    }

    Optional<InetSocketAddress> direct(String fingerprint) {
        return nearby().stream().filter(peer -> peer.getFingerprint().equals(fingerprint))
                .map(peer -> new InetSocketAddress(peer.getIpAddress(), peer.getAnnouncement().getPortCandidates().getFirst()))
                .findFirst();
    }

    void send(Route route, String peer, Path file, String pinned) {
        if (route == Route.LOCAL) {
            var address = direct(peer).orElseThrow(() -> new IllegalStateException("This person left the local network."));
            transfers.send(route, () -> FileTransferService.direct(address), peer, file);
        } else {
            if (relayStatuses().isEmpty()) throw new IllegalStateException("Add a shared relay in Settings.");
            transfers.sendViaRelay(relays,pinned,peer,file);
        }
    }

    @Override public synchronized void close() {
        stopped = true;
        timer.shutdownNow();
        relays.close();
        transfers.close();
        if (dht != null) dht.stop();
        lan.stop();
    }
}
