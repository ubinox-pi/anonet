/*

Copyright (c) 2026 Ramjee Prasad
Licensed under a custom Non-Commercial, Attribution, Share-Alike License.
See the LICENSE file in the project root for full license information.

Project: anonet-client
Package: com.anonet.anonetclient.publicnet
Created by: Ashish Kushwaha on 19-01-2026 23:45
File: UdpHolePuncher.java

This source code is intended for educational and non-commercial purposes only.
Redistribution and use in source and binary forms, with or without modification,
are permitted provided that the following conditions are met:
  - Attribution must be given to the original author.
  - The code must be shared under the same license.
  - Commercial use is strictly prohibited.

*/

package com.anonet.anonetclient.publicnet;

import com.anonet.anonetclient.logging.AnonetLogger;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public final class UdpHolePuncher {

    private static final AnonetLogger LOG = AnonetLogger.get(UdpHolePuncher.class);

    private static final int PUNCH_TIMEOUT_MS = 100;
    private static final int PUNCH_ATTEMPTS = 50;
    private static final int PUNCH_INTERVAL_MS = 100;
    private static final int RECEIVE_TIMEOUT_MS = 5000;
    private static final int SYMMETRIC_PUNCH_ATTEMPTS = 80;
    private static final int SYMMETRIC_PORT_PREDICTIONS = 20;

    private static final String PUNCH_PREFIX = "ANONET_PUNCH|";
    private static final String PUNCH_ACK_PREFIX = "ANONET_PUNCH_ACK|";

    public record HolePunchResult(
            boolean success,
            InetSocketAddress remoteAddress,
            DatagramSocket socket,
            String peerFingerprint
    ) {}

    private final String localFingerprint;
    private final DatagramSocket socket;
    private final AtomicBoolean cancelled;
    private StunLikeClient.NatType natType;
    private int portDelta;

    public UdpHolePuncher(String localFingerprint, DatagramSocket socket) {
        this.localFingerprint = localFingerprint;
        this.socket = socket;
        this.cancelled = new AtomicBoolean(false);
        this.natType = StunLikeClient.NatType.UNKNOWN;
        this.portDelta = 0;
    }

    public void setNatInfo(StunLikeClient.NatType natType, int portDelta) {
        this.natType = natType;
        this.portDelta = portDelta;
        LOG.info("NAT info set: type=%s, portDelta=%d", natType, portDelta);
    }

    public HolePunchResult punchHole(PublicPeerEndpoint remoteEndpoint,
                                      ConnectionStateCallback stateCallback) {
        String peerShortFp = remoteEndpoint.getShortFingerprint();
        LOG.info("=== Starting Hole Punch to peer %s ===", peerShortFp);
        LOG.info("NAT type: %s, port delta: %d", natType, portDelta);

        long startTime = System.currentTimeMillis();

        List<InetSocketAddress> targetAddresses = buildTargetAddresses(remoteEndpoint);
        String expectedFingerprint = remoteEndpoint.getPublicKeyFingerprint();

        LOG.info("Target addresses (%d total):", targetAddresses.size());
        for (int i = 0; i < targetAddresses.size() && i < 10; i++) {
            InetSocketAddress addr = targetAddresses.get(i);
            LOG.debug("  Target[%d]: %s:%d", i, addr.getAddress().getHostAddress(), addr.getPort());
        }
        if (targetAddresses.size() > 10) {
            LOG.debug("  ... and %d more predicted ports", targetAddresses.size() - 10);
        }

        byte[] nonce = generateNonce();
        byte[] punchPacket = createPunchPacket(nonce);

        stateCallback.onStateChanged(ConnectionState.HOLE_PUNCHING);

        int totalAttempts = natType == StunLikeClient.NatType.SYMMETRIC ? SYMMETRIC_PUNCH_ATTEMPTS : PUNCH_ATTEMPTS;
        LOG.info("Will attempt %d punch rounds (%s mode)", totalAttempts, natType == StunLikeClient.NatType.SYMMETRIC ? "symmetric" : "standard");

        int packetsSent = 0;
        int packetsReceived = 0;
        int invalidPackets = 0;

        try {
            socket.setSoTimeout(PUNCH_TIMEOUT_MS);

            for (int attempt = 0; attempt < totalAttempts && !cancelled.get(); attempt++) {
                if (attempt % 10 == 0) {
                    LOG.debug("Punch round %d/%d (sent=%d, received=%d, invalid=%d)",
                            attempt + 1, totalAttempts, packetsSent, packetsReceived, invalidPackets);
                }

                for (InetSocketAddress target : targetAddresses) {
                    sendPunchPacket(target, punchPacket);
                    packetsSent++;
                }

                HolePunchResult result = tryReceivePunchResponse(expectedFingerprint);
                if (result != null) {
                    packetsReceived++;
                    if (result.success()) {
                        long elapsed = System.currentTimeMillis() - startTime;
                        LOG.info("=== Hole punch SUCCESSFUL in %dms (attempt %d/%d) ===", elapsed, attempt + 1, totalAttempts);
                        LOG.info("Connected to %s:%d", result.remoteAddress().getAddress().getHostAddress(), result.remoteAddress().getPort());
                        LOG.info("Stats: sent=%d, received=%d, invalid=%d", packetsSent, packetsReceived, invalidPackets);
                        sendPunchAck(result.remoteAddress(), nonce);
                        return result;
                    } else {
                        invalidPackets++;
                    }
                }

                sleep(PUNCH_INTERVAL_MS);
            }

            LOG.info("All punch rounds exhausted, entering receive-only phase (%dms timeout)", RECEIVE_TIMEOUT_MS);
            socket.setSoTimeout(RECEIVE_TIMEOUT_MS);
            long deadline = System.currentTimeMillis() + RECEIVE_TIMEOUT_MS;

            while (System.currentTimeMillis() < deadline && !cancelled.get()) {
                HolePunchResult result = tryReceivePunchResponse(expectedFingerprint);
                if (result != null) {
                    packetsReceived++;
                    if (result.success()) {
                        long elapsed = System.currentTimeMillis() - startTime;
                        LOG.info("=== Hole punch SUCCESSFUL in receive-only phase (%dms total) ===", elapsed);
                        LOG.info("Connected to %s:%d", result.remoteAddress().getAddress().getHostAddress(), result.remoteAddress().getPort());
                        sendPunchAck(result.remoteAddress(), nonce);
                        return result;
                    } else {
                        invalidPackets++;
                    }
                }
            }

        } catch (IOException e) {
            LOG.error("Hole punch I/O error", e);
            throw new PublicConnectionException("Hole punch failed: " + e.getMessage(),
                    PublicConnectionException.FailureReason.HOLE_PUNCH_FAILED, e);
        }

        long elapsed = System.currentTimeMillis() - startTime;
        if (cancelled.get()) {
            LOG.warn("=== Hole punch CANCELLED after %dms (sent=%d, received=%d) ===", elapsed, packetsSent, packetsReceived);
        } else {
            LOG.warn("=== Hole punch FAILED after %dms (sent=%d, received=%d, invalid=%d) ===", elapsed, packetsSent, packetsReceived, invalidPackets);
            if (natType == StunLikeClient.NatType.SYMMETRIC) {
                LOG.warn("Symmetric NAT detected - port prediction did not succeed. Relay fallback recommended.");
            } else {
                LOG.warn("Peer may be behind symmetric NAT, or firewall is blocking UDP.");
            }
        }

        stateCallback.onStateChanged(ConnectionState.FAILED_NAT);
        return new HolePunchResult(false, null, socket, null);
    }

    private List<InetSocketAddress> buildTargetAddresses(PublicPeerEndpoint remoteEndpoint) {
        List<InetSocketAddress> targets = new ArrayList<>(remoteEndpoint.getAllSocketAddresses());

        if (natType == StunLikeClient.NatType.SYMMETRIC && !targets.isEmpty()) {
            LOG.info("Symmetric NAT: adding predicted port targets for peer");
            InetAddress peerAddress;
            try {
                peerAddress = InetAddress.getByName(remoteEndpoint.getPublicIpAddress());
            } catch (Exception e) {
                LOG.error("Cannot resolve peer address for port prediction: %s", e.getMessage());
                return targets;
            }

            int basePort = remoteEndpoint.getPrimaryPort();

            if (portDelta != 0) {
                LOG.debug("Using sequential port prediction (delta=%d) from base port %d", portDelta, basePort);
                List<Integer> predicted = StunLikeClient.predictPorts(basePort, portDelta, SYMMETRIC_PORT_PREDICTIONS);
                for (int port : predicted) {
                    InetSocketAddress addr = new InetSocketAddress(peerAddress, port);
                    if (!targets.contains(addr)) {
                        targets.add(addr);
                    }
                }
            } else {
                LOG.debug("Using random spread port prediction around base port %d", basePort);
                for (int offset = -50; offset <= 50; offset += 2) {
                    int port = basePort + offset;
                    if (port > 0 && port < 65536) {
                        InetSocketAddress addr = new InetSocketAddress(peerAddress, port);
                        if (!targets.contains(addr)) {
                            targets.add(addr);
                        }
                    }
                }
            }

            LOG.info("Total target addresses after prediction: %d", targets.size());
        }

        return targets;
    }

    private void sendPunchPacket(InetSocketAddress target, byte[] packet) {
        try {
            DatagramPacket datagram = new DatagramPacket(packet, packet.length, target);
            socket.send(datagram);
        } catch (IOException e) {
            LOG.trace("Failed to send punch to %s:%d: %s", target.getAddress().getHostAddress(), target.getPort(), e.getMessage());
        }
    }

    private void sendPunchAck(InetSocketAddress target, byte[] nonce) {
        try {
            byte[] ackPacket = createPunchAckPacket(nonce);
            DatagramPacket datagram = new DatagramPacket(ackPacket, ackPacket.length, target);
            for (int i = 0; i < 3; i++) {
                socket.send(datagram);
            }
            LOG.debug("Sent 3x PUNCH_ACK to %s:%d", target.getAddress().getHostAddress(), target.getPort());
        } catch (IOException e) {
            LOG.warn("Failed to send PUNCH_ACK: %s", e.getMessage());
        }
    }

    private HolePunchResult tryReceivePunchResponse(String expectedFingerprint) {
        byte[] buffer = new byte[512];
        DatagramPacket packet = new DatagramPacket(buffer, buffer.length);

        try {
            socket.receive(packet);

            String data = new String(packet.getData(), 0, packet.getLength(), StandardCharsets.UTF_8);
            InetSocketAddress remoteAddress = new InetSocketAddress(packet.getAddress(), packet.getPort());

            LOG.trace("Received %d bytes from %s:%d", packet.getLength(), packet.getAddress().getHostAddress(), packet.getPort());

            if (data.startsWith(PUNCH_PREFIX)) {
                String fingerprint = data.substring(PUNCH_PREFIX.length()).split("\\|")[0];
                LOG.debug("Received PUNCH from %s:%d (fingerprint: %s...)",
                        packet.getAddress().getHostAddress(), packet.getPort(),
                        fingerprint.length() > 16 ? fingerprint.substring(0, 16) : fingerprint);

                if (matchesFingerprint(expectedFingerprint, fingerprint)) {
                    LOG.info("PUNCH fingerprint MATCH from %s:%d", packet.getAddress().getHostAddress(), packet.getPort());
                    return new HolePunchResult(true, remoteAddress, socket, fingerprint);
                } else {
                    LOG.debug("PUNCH fingerprint mismatch (expected: %s..., got: %s...)",
                            expectedFingerprint.substring(0, Math.min(16, expectedFingerprint.length())),
                            fingerprint.substring(0, Math.min(16, fingerprint.length())));
                }
            }

            if (data.startsWith(PUNCH_ACK_PREFIX)) {
                String fingerprint = data.substring(PUNCH_ACK_PREFIX.length()).split("\\|")[0];
                LOG.debug("Received PUNCH_ACK from %s:%d (fingerprint: %s...)",
                        packet.getAddress().getHostAddress(), packet.getPort(),
                        fingerprint.length() > 16 ? fingerprint.substring(0, 16) : fingerprint);

                if (matchesFingerprint(expectedFingerprint, fingerprint)) {
                    LOG.info("PUNCH_ACK fingerprint MATCH from %s:%d", packet.getAddress().getHostAddress(), packet.getPort());
                    return new HolePunchResult(true, remoteAddress, socket, fingerprint);
                }
            }

            LOG.trace("Received unrecognized packet from %s:%d (starts with: %s)",
                    packet.getAddress().getHostAddress(), packet.getPort(),
                    data.substring(0, Math.min(20, data.length())));

        } catch (SocketTimeoutException ignored) {
        } catch (IOException e) {
            LOG.error("Error receiving punch response: %s", e.getMessage());
            throw new PublicConnectionException("Error receiving punch response",
                    PublicConnectionException.FailureReason.NETWORK_ERROR, e);
        }

        return null;
    }

    private boolean matchesFingerprint(String expected, String actual) {
        if (expected == null || actual == null) {
            return false;
        }
        return expected.equalsIgnoreCase(actual) ||
                expected.replace(":", "").equalsIgnoreCase(actual.replace(":", ""));
    }

    private byte[] createPunchPacket(byte[] nonce) {
        String packet = PUNCH_PREFIX + localFingerprint + "|" + bytesToHex(nonce);
        return packet.getBytes(StandardCharsets.UTF_8);
    }

    private byte[] createPunchAckPacket(byte[] nonce) {
        String packet = PUNCH_ACK_PREFIX + localFingerprint + "|" + bytesToHex(nonce);
        return packet.getBytes(StandardCharsets.UTF_8);
    }

    private byte[] generateNonce() {
        byte[] nonce = new byte[16];
        new SecureRandom().nextBytes(nonce);
        return nonce;
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    public void cancel() {
        LOG.info("Hole punch cancelled by caller");
        cancelled.set(true);
    }

    private void sleep(int millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @FunctionalInterface
    public interface ConnectionStateCallback {
        void onStateChanged(ConnectionState state);
    }
}