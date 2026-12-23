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

import com.anonet.anonetclient.identity.*;
import java.io.*;
import java.net.Socket;
import java.util.*;
import java.util.function.Consumer;

/** Optional transport fallback for the experimental datagram client.
 *  The desktop uses the relay explicitly selected for the transfer. */
public final class PublicRelayManager implements Closeable {
    public record RelayConnectionResult(Socket socket, String address, int relaysAttempted) {
        public boolean success() { return socket != null && !socket.isClosed(); }
    }
    private final LocalIdentity identity;
    private volatile List<String> addresses = List.of();
    private Consumer<String> status = ignored -> {};

    public PublicRelayManager(LocalIdentity identity) { this.identity = identity; }
    public void setStatusCallback(Consumer<String> value) { status = value; }
    public void setRelayNodes(List<String> nodes) {
        var next = nodes.stream().map(String::trim).filter(s -> !s.isEmpty()).distinct().toList();
        next.forEach(RelayDialer.Endpoint::parse);
        addresses = next;
    }
    public List<String> getRelayNodes() { return addresses; }
    public boolean hasRelays() { return !addresses.isEmpty(); }

    /** Caller owns the resulting socket and must still authenticate the recipient. */
    public RelayConnectionResult connectToPeerViaRelay(String fingerprint) {
        String target = AnonetId.normalize(fingerprint);
        int attempts = 0;
        for (String address : addresses) {
            status.accept("Trying relay " + ++attempts);
            try (var dialer = new RelayDialer(identity,Username.fromFingerprint("anon",identity.getFingerprint()).toString(),address)) {
                return new RelayConnectionResult(dialer.connect(target),address,attempts);
            } catch (IOException unavailable) {
                if (Thread.currentThread().isInterrupted()) break;
            }
        }
        return new RelayConnectionResult(null,null,attempts);
    }
    @Override public void close() { addresses = List.of(); }
}
