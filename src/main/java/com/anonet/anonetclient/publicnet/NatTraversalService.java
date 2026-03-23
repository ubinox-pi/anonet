/*

Copyright (c) 2026 Ramjee Prasad
Licensed under a custom Non-Commercial, Attribution, Share-Alike License.
See the LICENSE file in the project root for full license information.

Project: anonet-client
Package: com.anonet.anonetclient.publicnet
Created by: Ashish Kushwaha on 19-01-2026 23:45
File: NatTraversalService.java

This source code is intended for educational and non-commercial purposes only.
Redistribution and use in source and binary forms, with or without modification,
are permitted provided that the following conditions are met:
  - Attribution must be given to the original author.
  - The code must be shared under the same license.
  - Commercial use is strictly prohibited.

*/

package com.anonet.anonetclient.publicnet;

import com.anonet.anonetclient.crypto.session.SessionKeys;
import com.anonet.anonetclient.identity.LocalIdentity;
import com.anonet.anonetclient.logging.AnonetLogger;
import com.anonet.anonetclient.relay.PublicRelayManager;

import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.SocketException;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

public final class NatTraversalService {

    private static final AnonetLogger LOG = AnonetLogger.get(NatTraversalService.class);

    private static final int DEFAULT_LOCAL_PORT = 51821;
    private static final int SOCKET_TIMEOUT_MS = 30000;

    private final LocalIdentity localIdentity;
    private final ExecutorService executor;
    private final AtomicReference<DatagramSocket> activeSocket;
    private final AtomicReference<PublicConnectionAttempt> activeConnection;
    private final AtomicReference<StunLikeClient.ExternalAddress> cachedExternalAddress;
    private final AtomicReference<StunLikeClient.StunResult> cachedStunResult;

    private volatile UdpHolePuncher currentPuncher;
    private volatile PublicRelayManager publicRelayManager;

    public NatTraversalService(LocalIdentity localIdentity) {
        this.localIdentity = localIdentity;
        this.executor = Executors.newCachedThreadPool(r -> {
            Thread t = new Thread(r, "anonet-nat-traversal");
            t.setDaemon(true);
            return t;
        });
        this.activeSocket = new AtomicReference<>();
        this.activeConnection = new AtomicReference<>();
        this.cachedExternalAddress = new AtomicReference<>();
        this.cachedStunResult = new AtomicReference<>();
        LOG.info("NatTraversalService initialized for identity: %s",
                localIdentity.getFingerprint().substring(0, Math.min(16, localIdentity.getFingerprint().length())));
    }

    public void setPublicRelayManager(PublicRelayManager relayManager) {
        this.publicRelayManager = relayManager;
        LOG.info("PublicRelayManager configured with %d relay nodes",
                relayManager != null && relayManager.hasRelays() ? relayManager.getRelayNodes().size() : 0);
    }

    public CompletableFuture<ConnectionResult> connectToPeer(
            PublicPeerEndpoint remoteEndpoint,
            Consumer<ConnectionState> stateCallback) {

        return CompletableFuture.supplyAsync(() -> {
            LOG.info("========================================");
            LOG.info("NAT TRAVERSAL: Connecting to peer %s", remoteEndpoint.getShortFingerprint());
            LOG.info("Peer address: %s, ports: %s", remoteEndpoint.getPublicIpAddress(), remoteEndpoint.getPortCandidates());
            LOG.info("========================================");
            long connectionStartTime = System.currentTimeMillis();

            try {
                ConnectionResult result = performConnection(remoteEndpoint, stateCallback::accept);
                long elapsed = System.currentTimeMillis() - connectionStartTime;
                if (result.success()) {
                    LOG.info("NAT TRAVERSAL: SUCCESS in %dms to peer %s", elapsed, remoteEndpoint.getShortFingerprint());
                } else {
                    LOG.warn("NAT TRAVERSAL: FAILED in %dms to peer %s (reason: %s)",
                            elapsed, remoteEndpoint.getShortFingerprint(), result.failureReason());
                }
                return result;
            } catch (PublicConnectionException e) {
                long elapsed = System.currentTimeMillis() - connectionStartTime;
                LOG.error("NAT TRAVERSAL: EXCEPTION in %dms: %s (reason: %s)", elapsed, e.getMessage(), e.getReason());
                stateCallback.accept(mapFailureToState(e.getReason()));
                return new ConnectionResult(false, null, null, e.getReason());
            } catch (Exception e) {
                long elapsed = System.currentTimeMillis() - connectionStartTime;
                LOG.error("NAT TRAVERSAL: UNEXPECTED ERROR in %dms", elapsed, e);
                stateCallback.accept(ConnectionState.FAILED_NAT);
                return new ConnectionResult(false, null, null,
                        PublicConnectionException.FailureReason.NETWORK_ERROR);
            }
        }, executor);
    }

    private ConnectionResult performConnection(
            PublicPeerEndpoint remoteEndpoint,
            UdpHolePuncher.ConnectionStateCallback stateCallback) {

        stateCallback.onStateChanged(ConnectionState.ATTEMPTING_P2P);

        LOG.info("[Step 1/4] Creating UDP socket...");
        DatagramSocket socket = createSocket();
        activeSocket.set(socket);
        LOG.info("UDP socket bound to local port %d", socket.getLocalPort());

        LOG.info("[Step 2/4] Running STUN NAT detection...");
        long stunStart = System.currentTimeMillis();
        StunLikeClient.StunResult stunResult = StunLikeClient.discoverWithNatDetection(socket);
        long stunElapsed = System.currentTimeMillis() - stunStart;
        cachedStunResult.set(stunResult);

        if (stunResult.primaryAddress() == null) {
            LOG.error("STUN failed after %dms - cannot determine external address", stunElapsed);
            LOG.error("Possible causes: no internet, UDP blocked by firewall, all STUN servers down");
            stateCallback.onStateChanged(ConnectionState.FAILED_NAT);
            closeSocket(socket);
            return new ConnectionResult(false, null, null,
                    PublicConnectionException.FailureReason.STUN_FAILED);
        }

        cachedExternalAddress.set(stunResult.primaryAddress());
        LOG.info("STUN completed in %dms: external=%s:%d, NAT type=%s",
                stunElapsed,
                stunResult.primaryAddress().publicIp(),
                stunResult.primaryAddress().publicPort(),
                stunResult.natType());

        if (stunResult.isSymmetric()) {
            LOG.warn("=== SYMMETRIC NAT DETECTED ===");
            LOG.warn("Mobile hotspot / carrier NAT likely in use");
            LOG.warn("Standard hole punching may fail - will attempt port prediction");
            if (stunResult.portDelta() != 0) {
                LOG.info("Port allocation delta: %d (sequential prediction possible)", stunResult.portDelta());
            } else {
                LOG.warn("Port allocation is random - prediction will use brute-force spread");
            }
        }

        LOG.info("[Step 3/4] Starting UDP hole punch...");
        UdpHolePuncher puncher = new UdpHolePuncher(localIdentity.getFingerprint(), socket);
        puncher.setNatInfo(stunResult.natType(), stunResult.portDelta());
        currentPuncher = puncher;

        long punchStart = System.currentTimeMillis();
        UdpHolePuncher.HolePunchResult punchResult = puncher.punchHole(remoteEndpoint, stateCallback);
        long punchElapsed = System.currentTimeMillis() - punchStart;

        if (!punchResult.success()) {
            LOG.warn("Hole punch failed after %dms", punchElapsed);

            PublicConnectionException.FailureReason directFailReason;
            if (stunResult.isSymmetric()) {
                LOG.warn("Symmetric NAT prevented hole punch. Attempting relay fallback...");
                directFailReason = PublicConnectionException.FailureReason.SYMMETRIC_NAT;
            } else {
                LOG.warn("Hole punch failed. Attempting relay fallback...");
                directFailReason = PublicConnectionException.FailureReason.HOLE_PUNCH_FAILED;
            }
            closeSocket(socket);

            ConnectionResult relayResult = attemptRelayFallback(
                    remoteEndpoint.getPublicKeyFingerprint(), stateCallback);
            if (relayResult != null && relayResult.success()) {
                return relayResult;
            }

            stateCallback.onStateChanged(relayResult != null ? ConnectionState.FAILED_RELAY : mapFailureToState(directFailReason));
            return new ConnectionResult(false, null, null, directFailReason);
        }

        LOG.info("Hole punch succeeded in %dms to %s:%d",
                punchElapsed,
                punchResult.remoteAddress().getAddress().getHostAddress(),
                punchResult.remoteAddress().getPort());

        LOG.info("[Step 4/4] Authenticating peer...");
        long authStart = System.currentTimeMillis();

        PublicConnectionAttempt connectionAttempt = new PublicConnectionAttempt(
                localIdentity,
                remoteEndpoint,
                punchResult.socket(),
                punchResult.remoteAddress(),
                stateCallback
        );

        activeConnection.set(connectionAttempt);

        boolean authenticated = connectionAttempt.authenticate();
        long authElapsed = System.currentTimeMillis() - authStart;

        if (!authenticated) {
            LOG.error("Peer authentication FAILED after %dms", authElapsed);
            closeSocket(socket);
            return new ConnectionResult(false, null, null,
                    PublicConnectionException.FailureReason.AUTHENTICATION_FAILED);
        }

        LOG.info("Peer authenticated in %dms", authElapsed);

        return new ConnectionResult(
                true,
                connectionAttempt,
                connectionAttempt.getSessionKeys(),
                null
        );
    }

    private DatagramSocket createSocket() {
        try {
            DatagramSocket socket = new DatagramSocket(DEFAULT_LOCAL_PORT);
            socket.setReuseAddress(true);
            socket.setSoTimeout(SOCKET_TIMEOUT_MS);
            LOG.debug("Bound UDP socket to default port %d", DEFAULT_LOCAL_PORT);
            return socket;
        } catch (SocketException e) {
            LOG.warn("Port %d in use, binding to random port: %s", DEFAULT_LOCAL_PORT, e.getMessage());
            try {
                DatagramSocket socket = new DatagramSocket();
                socket.setReuseAddress(true);
                socket.setSoTimeout(SOCKET_TIMEOUT_MS);
                LOG.debug("Bound UDP socket to random port %d", socket.getLocalPort());
                return socket;
            } catch (SocketException ex) {
                LOG.error("Failed to create any UDP socket", ex);
                throw new PublicConnectionException("Failed to create UDP socket",
                        PublicConnectionException.FailureReason.NETWORK_ERROR, ex);
            }
        }
    }

    public StunLikeClient.ExternalAddress getExternalAddress() {
        return cachedExternalAddress.get();
    }

    public StunLikeClient.StunResult getStunResult() {
        return cachedStunResult.get();
    }

    public List<Integer> getPortCandidates() {
        DatagramSocket socket = activeSocket.get();
        int localPort = socket != null ? socket.getLocalPort() : DEFAULT_LOCAL_PORT;
        return StunLikeClient.discoverPortCandidates(localPort);
    }

    public void cancelCurrentConnection() {
        LOG.info("Cancelling current connection attempt");
        if (currentPuncher != null) {
            currentPuncher.cancel();
        }

        DatagramSocket socket = activeSocket.get();
        if (socket != null) {
            closeSocket(socket);
        }

        activeConnection.set(null);
    }

    public void disconnect() {
        LOG.info("Disconnecting NAT traversal");
        cancelCurrentConnection();
        activeSocket.set(null);
        cachedExternalAddress.set(null);
        cachedStunResult.set(null);
    }

    public void shutdown() {
        LOG.info("Shutting down NAT traversal service");
        disconnect();
        executor.shutdownNow();
    }

    private void closeSocket(DatagramSocket socket) {
        if (socket != null && !socket.isClosed()) {
            LOG.debug("Closing UDP socket (local port %d)", socket.getLocalPort());
            socket.close();
        }
    }

    private ConnectionResult attemptRelayFallback(
            String targetFingerprint,
            UdpHolePuncher.ConnectionStateCallback stateCallback) {

        if (publicRelayManager == null || !publicRelayManager.hasRelays()) {
            LOG.warn("No public relay nodes configured - relay fallback unavailable");
            return null;
        }

        LOG.info("========================================");
        LOG.info("RELAY FALLBACK: Hole punch failed, trying %d public relay nodes",
                publicRelayManager.getRelayNodes().size());
        LOG.info("========================================");

        stateCallback.onStateChanged(ConnectionState.ATTEMPTING_RELAY);

        long relayStart = System.currentTimeMillis();
        PublicRelayManager.RelayConnectionResult relayResult =
                publicRelayManager.connectToPeerViaRelay(targetFingerprint);
        long relayElapsed = System.currentTimeMillis() - relayStart;

        if (relayResult.success()) {
            LOG.info("========================================");
            LOG.info("RELAY FALLBACK SUCCEEDED in %dms", relayElapsed);
            LOG.info("  Relay: %s (ip=%s)", relayResult.relayUsed().displayAddress(),
                    relayResult.relayUsed().resolvedIp());
            LOG.info("  Session: %s", relayResult.client().getSession().getSessionId());
            LOG.info("  Relays attempted: %d", relayResult.relaysAttempted());
            LOG.info("========================================");

            stateCallback.onStateChanged(ConnectionState.CONNECTED_VIA_RELAY);
            return new ConnectionResult(true, null, null, null);
        }

        LOG.error("RELAY FALLBACK FAILED after %dms (%d relays tried): %s",
                relayElapsed, relayResult.relaysAttempted(), relayResult.errorMessage());
        return null;
    }

    private ConnectionState mapFailureToState(PublicConnectionException.FailureReason reason) {
        return switch (reason) {
            case STUN_FAILED, HOLE_PUNCH_FAILED, SYMMETRIC_NAT, TIMEOUT, PEER_UNREACHABLE, NETWORK_ERROR ->
                    ConnectionState.FAILED_NAT;
            case AUTHENTICATION_FAILED -> ConnectionState.FAILED_AUTH;
        };
    }

    public record ConnectionResult(
            boolean success,
            PublicConnectionAttempt connection,
            SessionKeys sessionKeys,
            PublicConnectionException.FailureReason failureReason
    ) {}
}