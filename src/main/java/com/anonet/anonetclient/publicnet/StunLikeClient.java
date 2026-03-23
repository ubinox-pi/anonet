/*
 * Copyright (c) 2026 Ramjee Prasad
 * Licensed under a custom Non-Commercial, Attribution, Share-Alike License.
 * See the LICENSE file in the project root for full license information.
 *
 * Project: anonet-client
 * Package: com.anonet.anonetclient.publicnet
 * Created by: Ashish Kushwaha on 19-01-2026 23:45
 * File: StunLikeClient.java
 *
 * This source code is intended for educational and non-commercial purposes only.
 * Redistribution and use in source and binary forms, with or without modification,
 * are permitted provided that the following conditions are met:
 *   - Attribution must be given to the original author.
 *   - The code must be shared under the same license.
 *   - Commercial use is strictly prohibited.
 *
 */

package com.anonet.anonetclient.publicnet;

import com.anonet.anonetclient.logging.AnonetLogger;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketTimeoutException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;

public final class StunLikeClient {

    private static final AnonetLogger LOG = AnonetLogger.get(StunLikeClient.class);

    private static final int STUN_TIMEOUT_MS = 3000;
    private static final int STUN_RETRIES = 3;

    public enum NatType {
        FULL_CONE,
        RESTRICTED_CONE,
        SYMMETRIC,
        UNKNOWN
    }

    private static final List<StunServer> PUBLIC_STUN_SERVERS = List.of(
            new StunServer("stun.l.google.com", 19302),
            new StunServer("stun1.l.google.com", 19302),
            new StunServer("stun2.l.google.com", 19302),
            new StunServer("stun3.l.google.com", 19302),
            new StunServer("stun4.l.google.com", 19302),
            new StunServer("stun.stunprotocol.org", 3478),
            new StunServer("stun.voip.blackberry.com", 3478)
    );

    public record ExternalAddress(String publicIp, int publicPort) {
        public InetSocketAddress toSocketAddress() {
            try {
                return new InetSocketAddress(InetAddress.getByName(publicIp), publicPort);
            } catch (Exception e) {
                return null;
            }
        }
    }

    public record StunResult(
            ExternalAddress primaryAddress,
            NatType natType,
            int portDelta,
            List<ExternalAddress> allMappings
    ) {
        public boolean isSymmetric() {
            return natType == NatType.SYMMETRIC;
        }
    }

    private record StunServer(String host, int port) {}

    public static ExternalAddress discoverExternalAddress(DatagramSocket socket) {
        LOG.info("Starting STUN external address discovery (local port: %d)", socket.getLocalPort());
        long startTime = System.currentTimeMillis();

        ExternalAddress address = discoverViaStunServers(socket);
        long elapsed = System.currentTimeMillis() - startTime;

        if (address != null) {
            LOG.info("STUN discovery completed in %dms: %s:%d", elapsed, address.publicIp(), address.publicPort());
        } else {
            LOG.error("STUN discovery FAILED after %dms - all %d servers unreachable", elapsed, PUBLIC_STUN_SERVERS.size());
        }

        return address;
    }

    public static StunResult discoverWithNatDetection(DatagramSocket socket) {
        LOG.info("=== Starting STUN NAT Detection (local port: %d) ===", socket.getLocalPort());
        long startTime = System.currentTimeMillis();

        List<ExternalAddress> mappings = new ArrayList<>();
        List<String> serverNames = new ArrayList<>();

        for (int i = 0; i < PUBLIC_STUN_SERVERS.size() && mappings.size() < 3; i++) {
            StunServer server = PUBLIC_STUN_SERVERS.get(i);
            LOG.debug("Querying STUN server %d/%d: %s:%d", i + 1, PUBLIC_STUN_SERVERS.size(), server.host(), server.port());

            try {
                ExternalAddress address = performStunBinding(socket, server);
                if (address != null) {
                    mappings.add(address);
                    serverNames.add(server.host());
                    LOG.info("STUN server %s responded: %s:%d", server.host(), address.publicIp(), address.publicPort());
                } else {
                    LOG.warn("STUN server %s returned no valid mapping", server.host());
                }
            } catch (Exception e) {
                LOG.warn("STUN server %s failed: %s", server.host(), e.getMessage());
            }
        }

        if (mappings.isEmpty()) {
            long elapsed = System.currentTimeMillis() - startTime;
            LOG.error("NAT detection FAILED in %dms - no STUN server responded", elapsed);
            return new StunResult(null, NatType.UNKNOWN, 0, List.of());
        }

        NatType natType = NatType.UNKNOWN;
        int portDelta = 0;

        if (mappings.size() >= 2) {
            ExternalAddress first = mappings.get(0);
            ExternalAddress second = mappings.get(1);

            boolean sameIp = first.publicIp().equals(second.publicIp());
            boolean samePort = first.publicPort() == second.publicPort();

            LOG.info("NAT Detection - Mapping 1 (%s): %s:%d", serverNames.get(0), first.publicIp(), first.publicPort());
            LOG.info("NAT Detection - Mapping 2 (%s): %s:%d", serverNames.get(1), second.publicIp(), second.publicPort());

            if (sameIp && samePort) {
                natType = NatType.FULL_CONE;
                LOG.info("NAT Type: FULL_CONE (same IP and port across servers) - hole punching should work");
            } else if (sameIp && !samePort) {
                natType = NatType.SYMMETRIC;
                portDelta = second.publicPort() - first.publicPort();
                LOG.warn("NAT Type: SYMMETRIC (same IP but DIFFERENT ports: %d vs %d, delta=%d)",
                        first.publicPort(), second.publicPort(), portDelta);
                LOG.warn("Symmetric NAT detected! Standard hole punching will likely fail.");
                LOG.info("Port delta: %d - will use for port prediction", portDelta);

                if (mappings.size() >= 3) {
                    ExternalAddress third = mappings.get(2);
                    int delta2 = third.publicPort() - second.publicPort();
                    LOG.info("NAT Detection - Mapping 3 (%s): %s:%d (delta2=%d)", serverNames.get(2), third.publicIp(), third.publicPort(), delta2);
                    if (delta2 == portDelta) {
                        LOG.info("Port allocation appears SEQUENTIAL (consistent delta=%d) - prediction feasible", portDelta);
                    } else {
                        LOG.warn("Port allocation appears RANDOM (delta1=%d, delta2=%d) - prediction unreliable", portDelta, delta2);
                        portDelta = 0;
                    }
                }
            } else if (!sameIp) {
                natType = NatType.SYMMETRIC;
                LOG.warn("NAT Type: SYMMETRIC (different public IPs: %s vs %s) - multi-NAT/CGNAT detected", first.publicIp(), second.publicIp());
            }
        } else {
            LOG.warn("Only 1 STUN response received - cannot determine NAT type, assuming RESTRICTED_CONE");
            natType = NatType.RESTRICTED_CONE;
        }

        long elapsed = System.currentTimeMillis() - startTime;
        LOG.info("=== NAT Detection completed in %dms: type=%s, delta=%d, mappings=%d ===", elapsed, natType, portDelta, mappings.size());

        return new StunResult(mappings.getFirst(), natType, portDelta, List.copyOf(mappings));
    }

    private static ExternalAddress discoverViaStunServers(DatagramSocket socket) {
        for (int i = 0; i < PUBLIC_STUN_SERVERS.size(); i++) {
            StunServer server = PUBLIC_STUN_SERVERS.get(i);
            LOG.debug("Trying STUN server %d/%d: %s:%d", i + 1, PUBLIC_STUN_SERVERS.size(), server.host(), server.port());
            try {
                ExternalAddress address = performStunBinding(socket, server);
                if (address != null) {
                    LOG.info("STUN server %s responded: %s:%d", server.host(), address.publicIp(), address.publicPort());
                    return address;
                }
                LOG.debug("STUN server %s returned no valid mapping", server.host());
            } catch (Exception e) {
                LOG.warn("STUN server %s:%d failed: %s", server.host(), server.port(), e.getMessage());
            }
        }
        return null;
    }

    private static ExternalAddress performStunBinding(DatagramSocket socket, StunServer server) {
        try {
            InetAddress serverAddress = InetAddress.getByName(server.host());
            LOG.trace("Resolved %s to %s", server.host(), serverAddress.getHostAddress());

            byte[] request = createStunBindingRequest();

            DatagramPacket requestPacket = new DatagramPacket(
                    request, request.length, serverAddress, server.port());

            int originalTimeout = socket.getSoTimeout();
            socket.setSoTimeout(STUN_TIMEOUT_MS);

            for (int i = 0; i < STUN_RETRIES; i++) {
                try {
                    long sendTime = System.currentTimeMillis();
                    socket.send(requestPacket);
                    LOG.trace("Sent STUN Binding Request to %s:%d (attempt %d/%d)", server.host(), server.port(), i + 1, STUN_RETRIES);

                    byte[] responseBuffer = new byte[256];
                    DatagramPacket responsePacket = new DatagramPacket(responseBuffer, responseBuffer.length);
                    socket.receive(responsePacket);

                    long rtt = System.currentTimeMillis() - sendTime;
                    LOG.debug("Received STUN response from %s:%d (%d bytes, RTT=%dms)",
                            responsePacket.getAddress().getHostAddress(), responsePacket.getPort(), responsePacket.getLength(), rtt);

                    ExternalAddress address = parseStunBindingResponse(
                            responseBuffer, responsePacket.getLength());
                    if (address != null) {
                        socket.setSoTimeout(originalTimeout);
                        return address;
                    }

                    LOG.debug("STUN response from %s could not be parsed (no MAPPED-ADDRESS found)", server.host());
                } catch (SocketTimeoutException e) {
                    LOG.debug("STUN request to %s timed out (attempt %d/%d, timeout=%dms)", server.host(), i + 1, STUN_RETRIES, STUN_TIMEOUT_MS);
                }
            }

            socket.setSoTimeout(originalTimeout);
            LOG.warn("All %d STUN attempts to %s timed out", STUN_RETRIES, server.host());
        } catch (IOException e) {
            LOG.error("STUN binding to %s failed: %s", server.host(), e.getMessage());
        }
        return null;
    }

    private static byte[] createStunBindingRequest() {
        byte[] request = new byte[20];

        request[0] = 0x00;
        request[1] = 0x01;

        request[2] = 0x00;
        request[3] = 0x00;

        request[4] = 0x21;
        request[5] = 0x12;
        request[6] = (byte) 0xa4;
        request[7] = 0x42;

        SecureRandom random = new SecureRandom();
        byte[] txnId = new byte[12];
        random.nextBytes(txnId);
        System.arraycopy(txnId, 0, request, 8, 12);

        return request;
    }

    private static ExternalAddress parseStunBindingResponse(byte[] response, int length) {
        if (length < 20) {
            LOG.trace("STUN response too short: %d bytes (minimum 20)", length);
            return null;
        }

        int messageType = ((response[0] & 0xFF) << 8) | (response[1] & 0xFF);
        if (messageType != 0x0101) {
            LOG.debug("STUN response type 0x%04X is not Binding Success (expected 0x0101)", messageType);
            return null;
        }

        int messageLength = ((response[2] & 0xFF) << 8) | (response[3] & 0xFF);
        LOG.trace("Parsing STUN Binding Success Response (payload length=%d)", messageLength);

        ExternalAddress xorMappedAddress = null;
        ExternalAddress mappedAddress = null;

        int offset = 20;

        while (offset + 4 <= length && offset < 20 + messageLength) {
            int attrType = ((response[offset] & 0xFF) << 8) | (response[offset + 1] & 0xFF);
            int attrLength = ((response[offset + 2] & 0xFF) << 8) | (response[offset + 3] & 0xFF);
            offset += 4;

            LOG.trace("STUN attribute: type=0x%04X, length=%d", attrType, attrLength);

            if ((attrType == 0x0001 || attrType == 0x0020) && attrLength >= 8) {
                int family = response[offset + 1] & 0xFF;
                if (family == 0x01) {
                    int port;
                    String ip;

                    if (attrType == 0x0020) {
                        port = (((response[offset + 2] & 0xFF) ^ 0x21) << 8) |
                                ((response[offset + 3] & 0xFF) ^ 0x12);
                        ip = String.format("%d.%d.%d.%d",
                                (response[offset + 4] & 0xFF) ^ 0x21,
                                (response[offset + 5] & 0xFF) ^ 0x12,
                                (response[offset + 6] & 0xFF) ^ 0xa4,
                                (response[offset + 7] & 0xFF) ^ 0x42);
                        xorMappedAddress = new ExternalAddress(ip, port);
                        LOG.trace("Parsed XOR-MAPPED-ADDRESS: %s:%d", ip, port);
                    } else {
                        port = ((response[offset + 2] & 0xFF) << 8) | (response[offset + 3] & 0xFF);
                        ip = String.format("%d.%d.%d.%d",
                                response[offset + 4] & 0xFF,
                                response[offset + 5] & 0xFF,
                                response[offset + 6] & 0xFF,
                                response[offset + 7] & 0xFF);
                        mappedAddress = new ExternalAddress(ip, port);
                        LOG.trace("Parsed MAPPED-ADDRESS: %s:%d", ip, port);
                    }
                }
            }

            offset += attrLength;
            int padding = (4 - (attrLength % 4)) % 4;
            offset += padding;
        }

        if (xorMappedAddress != null) {
            return xorMappedAddress;
        }
        return mappedAddress;
    }

    public static List<Integer> discoverPortCandidates(int localPort) {
        List<Integer> candidates = new ArrayList<>();
        candidates.add(localPort);

        candidates.add(51821);
        candidates.add(51822);
        candidates.add(51823);

        if (localPort > 1024 && localPort < 65535) {
            candidates.add(localPort + 1);
            candidates.add(localPort - 1);
        }

        return candidates.stream().distinct().toList();
    }

    public static List<Integer> predictPorts(int lastKnownPort, int portDelta, int count) {
        List<Integer> predicted = new ArrayList<>();
        if (portDelta == 0) {
            portDelta = 1;
        }

        int direction = portDelta > 0 ? 1 : -1;
        int absDelta = Math.abs(portDelta);

        for (int i = 1; i <= count; i++) {
            int predictedPort = lastKnownPort + (i * portDelta);
            if (predictedPort > 0 && predictedPort < 65536) {
                predicted.add(predictedPort);
            }
        }

        for (int i = -absDelta * 2; i <= absDelta * 2; i++) {
            int port = lastKnownPort + (direction * absDelta) + i;
            if (port > 0 && port < 65536 && !predicted.contains(port)) {
                predicted.add(port);
            }
        }

        LOG.debug("Predicted %d ports from base=%d delta=%d (range: %d to %d)",
                predicted.size(), lastKnownPort, portDelta,
                predicted.stream().mapToInt(Integer::intValue).min().orElse(0),
                predicted.stream().mapToInt(Integer::intValue).max().orElse(0));

        return predicted;
    }
}