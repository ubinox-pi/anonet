/*

Copyright (c) 2026 Ramjee Prasad
Licensed under a custom Non-Commercial, Attribution, Share-Alike License.
See the LICENSE file in the project root for full license information.

Project: anonet-client
Package: com.anonet.anonetclient.relay
Created by: Ashish Kushwaha on 23-03-2026 10:00
File: PublicRelayManager.java

This source code is intended for educational and non-commercial purposes only.
Redistribution and use in source and binary forms, with or without modification,
are permitted provided that the following conditions are met:
  - Attribution must be given to the original author.
  - The code must be shared under the same license.
  - Commercial use is strictly prohibited.

*/

package com.anonet.anonetclient.relay;

import com.anonet.anonetclient.identity.LocalIdentity;
import com.anonet.anonetclient.logging.AnonetLogger;

import java.io.Closeable;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public final class PublicRelayManager implements Closeable {

    private static final AnonetLogger LOG = AnonetLogger.get(PublicRelayManager.class);

    private static final int HEALTH_CHECK_TIMEOUT_MS = 5000;
    private static final int CONNECT_TIMEOUT_MS = 10000;
    private static final int MAX_RETRIES_PER_RELAY = 2;

    public enum RelayStatus {
        UNKNOWN, HEALTHY, UNHEALTHY, CONNECTING, CONNECTED
    }

    public record RelayNodeInfo(
            String host,
            int port,
            RelayStatus status,
            long latencyMs,
            String resolvedIp,
            String errorMessage
    ) {
        public InetSocketAddress toSocketAddress() {
            return new InetSocketAddress(host, port);
        }

        public String displayAddress() {
            return host + ":" + port;
        }
    }

    public record RelayConnectionResult(
            boolean success,
            RelayClient client,
            RelayNodeInfo relayUsed,
            String errorMessage,
            int relaysAttempted,
            long totalTimeMs
    ) {}

    private final LocalIdentity identity;
    private final CopyOnWriteArrayList<RelayNodeInfo> relayNodes;
    private final ExecutorService executor;
    private Consumer<String> statusCallback;

    public PublicRelayManager(LocalIdentity identity) {
        this.identity = identity;
        this.relayNodes = new CopyOnWriteArrayList<>();
        this.executor = Executors.newCachedThreadPool(r -> {
            Thread t = new Thread(r, "anonet-relay-manager");
            t.setDaemon(true);
            return t;
        });
        LOG.info("PublicRelayManager initialized");
    }

    public void setStatusCallback(Consumer<String> callback) {
        this.statusCallback = callback;
    }

    public void setRelayNodes(List<String> addresses) {
        relayNodes.clear();
        LOG.info("=== Configuring %d public relay nodes ===", addresses.size());

        for (String address : addresses) {
            String trimmed = address.trim();
            if (trimmed.isEmpty()) continue;

            String host;
            int port;

            if (trimmed.contains(":")) {
                String[] parts = trimmed.split(":", 2);
                host = parts[0];
                try {
                    port = Integer.parseInt(parts[1]);
                } catch (NumberFormatException e) {
                    LOG.warn("Invalid port in relay address '%s', using default %d", trimmed, RelayProtocol.RELAY_PORT);
                    port = RelayProtocol.RELAY_PORT;
                }
            } else {
                host = trimmed;
                port = RelayProtocol.RELAY_PORT;
            }

            RelayNodeInfo info = new RelayNodeInfo(host, port, RelayStatus.UNKNOWN, -1, null, null);
            relayNodes.add(info);
            LOG.info("Relay node registered: %s:%d", host, port);
        }

        LOG.info("Total relay nodes configured: %d", relayNodes.size());
    }

    public void healthCheckAll() {
        if (relayNodes.isEmpty()) {
            LOG.warn("No relay nodes configured for health check");
            return;
        }

        LOG.info("=== Starting health check for %d relay nodes ===", relayNodes.size());
        long startTime = System.currentTimeMillis();

        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < relayNodes.size(); i++) {
            int index = i;
            futures.add(executor.submit(() -> healthCheckSingle(index)));
        }

        for (Future<?> f : futures) {
            try {
                f.get(HEALTH_CHECK_TIMEOUT_MS + 2000, TimeUnit.MILLISECONDS);
            } catch (Exception ignored) {
            }
        }

        long elapsed = System.currentTimeMillis() - startTime;
        long healthy = relayNodes.stream().filter(r -> r.status() == RelayStatus.HEALTHY).count();
        LOG.info("=== Health check completed in %dms: %d/%d healthy ===", elapsed, healthy, relayNodes.size());

        relayNodes.sort(Comparator.comparingLong(r -> r.latencyMs() < 0 ? Long.MAX_VALUE : r.latencyMs()));

        for (RelayNodeInfo node : relayNodes) {
            String statusIcon = node.status() == RelayStatus.HEALTHY ? "OK" : "FAIL";
            LOG.info("  [%s] %s:%d (ip=%s, latency=%dms%s)",
                    statusIcon, node.host(), node.port(),
                    node.resolvedIp() != null ? node.resolvedIp() : "unresolved",
                    node.latencyMs(),
                    node.errorMessage() != null ? ", error=" + node.errorMessage() : "");
        }
    }

    private void healthCheckSingle(int index) {
        RelayNodeInfo node = relayNodes.get(index);
        LOG.debug("Health checking relay %s:%d...", node.host(), node.port());

        String resolvedIp = null;
        try {
            InetAddress addr = InetAddress.getByName(node.host());
            resolvedIp = addr.getHostAddress();
            LOG.debug("Resolved %s -> %s", node.host(), resolvedIp);
        } catch (Exception e) {
            LOG.warn("Cannot resolve relay %s: %s", node.host(), e.getMessage());
            relayNodes.set(index, new RelayNodeInfo(node.host(), node.port(), RelayStatus.UNHEALTHY, -1, null, "DNS resolution failed: " + e.getMessage()));
            return;
        }

        long pingStart = System.currentTimeMillis();
        try (Socket testSocket = new Socket()) {
            testSocket.connect(new InetSocketAddress(node.host(), node.port()), HEALTH_CHECK_TIMEOUT_MS);
            long latency = System.currentTimeMillis() - pingStart;

            LOG.info("Relay %s:%d (ip=%s) is HEALTHY (TCP connect in %dms)", node.host(), node.port(), resolvedIp, latency);
            relayNodes.set(index, new RelayNodeInfo(node.host(), node.port(), RelayStatus.HEALTHY, latency, resolvedIp, null));

            notifyStatus("Relay " + node.displayAddress() + " healthy (" + latency + "ms)");
        } catch (IOException e) {
            long elapsed = System.currentTimeMillis() - pingStart;
            LOG.warn("Relay %s:%d (ip=%s) is UNHEALTHY: %s (%dms)", node.host(), node.port(), resolvedIp, e.getMessage(), elapsed);
            relayNodes.set(index, new RelayNodeInfo(node.host(), node.port(), RelayStatus.UNHEALTHY, -1, resolvedIp, e.getMessage()));
        }
    }

    public RelayConnectionResult connectToPeerViaRelay(String targetFingerprint) {
        if (relayNodes.isEmpty()) {
            LOG.error("No relay nodes configured - cannot establish relay connection");
            return new RelayConnectionResult(false, null, null, "No relay nodes configured", 0, 0);
        }

        LOG.info("========================================");
        LOG.info("RELAY FALLBACK: Connecting to peer %s via public relay", targetFingerprint.substring(0, Math.min(16, targetFingerprint.length())));
        LOG.info("Available relay nodes: %d", relayNodes.size());
        LOG.info("========================================");

        long totalStart = System.currentTimeMillis();
        int attempted = 0;

        List<RelayNodeInfo> sortedRelays = new ArrayList<>(relayNodes);
        sortedRelays.sort(Comparator.comparingLong(r -> {
            if (r.status() == RelayStatus.HEALTHY) return r.latencyMs();
            if (r.status() == RelayStatus.UNKNOWN) return 10000L;
            return 100000L;
        }));

        for (RelayNodeInfo relayNode : sortedRelays) {
            attempted++;

            LOG.info("[Relay %d/%d] Trying %s:%d (status=%s, latency=%dms, ip=%s)",
                    attempted, sortedRelays.size(),
                    relayNode.host(), relayNode.port(),
                    relayNode.status(), relayNode.latencyMs(),
                    relayNode.resolvedIp() != null ? relayNode.resolvedIp() : "unknown");

            notifyStatus("Trying relay " + relayNode.displayAddress() + " (" + attempted + "/" + sortedRelays.size() + ")");

            for (int retry = 0; retry < MAX_RETRIES_PER_RELAY; retry++) {
                if (retry > 0) {
                    LOG.debug("Retry %d/%d for relay %s:%d", retry + 1, MAX_RETRIES_PER_RELAY, relayNode.host(), relayNode.port());
                }

                try {
                    RelayClient client = attemptRelayConnection(relayNode, targetFingerprint);
                    if (client != null) {
                        long totalElapsed = System.currentTimeMillis() - totalStart;
                        LOG.info("========================================");
                        LOG.info("RELAY CONNECTION SUCCESSFUL");
                        LOG.info("  Relay: %s:%d (ip=%s)", relayNode.host(), relayNode.port(), relayNode.resolvedIp());
                        LOG.info("  Target: %s", targetFingerprint.substring(0, Math.min(16, targetFingerprint.length())));
                        LOG.info("  Protocol: TCP/%d (ANONET Relay v%s)", relayNode.port(), RelayProtocol.PROTOCOL_VERSION);
                        LOG.info("  Relays attempted: %d/%d", attempted, sortedRelays.size());
                        LOG.info("  Total time: %dms", totalElapsed);
                        LOG.info("  Session: %s", client.getSession().getSessionId());
                        LOG.info("========================================");

                        notifyStatus("Connected via relay " + relayNode.displayAddress());

                        return new RelayConnectionResult(true, client, relayNode, null, attempted, totalElapsed);
                    }
                } catch (Exception e) {
                    LOG.warn("Relay %s:%d attempt %d failed: %s (%s)",
                            relayNode.host(), relayNode.port(), retry + 1,
                            e.getMessage(), e.getClass().getSimpleName());

                    if (retry < MAX_RETRIES_PER_RELAY - 1) {
                        try {
                            Thread.sleep(500L * (retry + 1));
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            break;
                        }
                    }
                }
            }

            LOG.warn("All retries exhausted for relay %s:%d, moving to next", relayNode.host(), relayNode.port());
        }

        long totalElapsed = System.currentTimeMillis() - totalStart;
        LOG.error("========================================");
        LOG.error("RELAY FALLBACK FAILED");
        LOG.error("  All %d relay nodes exhausted in %dms", attempted, totalElapsed);
        LOG.error("  Target: %s", targetFingerprint.substring(0, Math.min(16, targetFingerprint.length())));
        LOG.error("========================================");

        notifyStatus("All relay nodes failed");

        return new RelayConnectionResult(false, null, null, "All " + attempted + " relay nodes failed", attempted, totalElapsed);
    }

    private RelayClient attemptRelayConnection(RelayNodeInfo relayNode, String targetFingerprint) throws IOException, InterruptedException {
        long connectStart = System.currentTimeMillis();
        InetSocketAddress address = relayNode.toSocketAddress();

        LOG.info("Connecting to relay %s:%d via TCP...", relayNode.host(), relayNode.port());

        RelayClient client = new RelayClient(identity, address);
        client.setStatusCallback(status -> LOG.debug("[RelayClient] %s", status));

        boolean connected = client.connect();
        long connectElapsed = System.currentTimeMillis() - connectStart;

        if (!connected) {
            LOG.warn("Failed to connect to relay %s:%d (%dms)", relayNode.host(), relayNode.port(), connectElapsed);
            try { client.close(); } catch (Exception ignored) {}
            return null;
        }

        LOG.info("TCP connected to relay %s:%d in %dms, session=%s",
                relayNode.host(), relayNode.port(), connectElapsed,
                client.getSession().getSessionId());

        LOG.info("Requesting relay to peer %s...", targetFingerprint.substring(0, Math.min(16, targetFingerprint.length())));
        boolean requested = client.requestPeer(targetFingerprint);
        if (!requested) {
            LOG.warn("Relay %s:%d rejected peer request", relayNode.host(), relayNode.port());
            try { client.close(); } catch (Exception ignored) {}
            return null;
        }

        LOG.info("Waiting for peer to accept relay connection (timeout: 30s)...");
        boolean accepted = client.waitForAccept(30000);

        if (!accepted) {
            LOG.warn("Peer did not accept relay connection via %s:%d within timeout", relayNode.host(), relayNode.port());
            try { client.close(); } catch (Exception ignored) {}
            return null;
        }

        long totalElapsed = System.currentTimeMillis() - connectStart;
        LOG.info("Peer accepted relay connection via %s:%d (total: %dms)", relayNode.host(), relayNode.port(), totalElapsed);

        return client;
    }

    public List<RelayNodeInfo> getRelayNodes() {
        return List.copyOf(relayNodes);
    }

    public long getHealthyCount() {
        return relayNodes.stream().filter(r -> r.status() == RelayStatus.HEALTHY).count();
    }

    public boolean hasRelays() {
        return !relayNodes.isEmpty();
    }

    private void notifyStatus(String status) {
        if (statusCallback != null) {
            statusCallback.accept(status);
        }
    }

    @Override
    public void close() {
        LOG.info("Shutting down PublicRelayManager");
        executor.shutdownNow();
    }
}