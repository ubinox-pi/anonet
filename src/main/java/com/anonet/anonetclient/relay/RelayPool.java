/* ANONET • Copyright (c) 2026 Ramjee Prasad. See LICENSE. */
package com.anonet.anonetclient.relay;

import com.anonet.anonetclient.dht.PeerAnnouncement;
import com.anonet.anonetclient.identity.LocalIdentity;
import com.anonet.anonetclient.logging.AppEvent;
import com.anonet.anonetclient.transfer.TransferProblem;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;

/** One independent registration per relay. A file offer uses exactly one matched socket. */
public final class RelayPool implements AutoCloseable {
    public record Status(String address, String state) {
        public boolean online() { return "Online".equals(state); }
    }
    public record Link(String address, Socket socket) {}

    private static final class Server {
        final String address;
        final RelayDialer dialer;
        volatile String state = "Connecting";

        Server(String address, RelayDialer dialer) {
            this.address = address;
            this.dialer = dialer;
            if (dialer == null) state = "Check address";
        }
    }

    private final Map<String,Server> servers = new LinkedHashMap<>();
    private final ExecutorService searches = Executors.newVirtualThreadPerTaskExecutor();
    private final Semaphore lookups = new Semaphore(32, true);
    private volatile boolean closed;

    public RelayPool(LocalIdentity me, String handle, List<String> addresses) {
        this(me,handle,addresses,RelayDialer::dial);
    }

    RelayPool(LocalIdentity me, String handle, List<String> addresses, RelayDialer.Connector connector) {
        for (String input : addresses) {
            try {
                String key = RelayDialer.Endpoint.parse(input).address();
                servers.computeIfAbsent(key, address -> new Server(address,new RelayDialer(me,handle,address,connector)));
            } catch (IllegalArgumentException malformed) {
                servers.put(input,new Server(input,null));
            }
        }
    }

    public List<Status> statuses() {
        return servers.values().stream().map(s -> new Status(s.address, s.state)).toList();
    }

    public void start(BiConsumer<String,Socket> incoming, Runnable changed) {
        if (servers.isEmpty()) AppEvent.RELAY_OFF.record();
        else AppEvent.RELAY_START.record();
        for (Server server : servers.values()) {
            if (server.dialer == null) {
                AppEvent.RELAY_ADDRESS.record();
                continue;
            }
            server.dialer.start(socket -> incoming.accept(server.address,socket), state -> {
                if (closed || state.equals(server.state)) return;
                server.state = state;
                AppEvent change = switch (state) {
                    case "Online" -> AppEvent.RELAY_READY;
                    case "Check TLS certificate" -> AppEvent.RELAY_TLS;
                    case "Relay name unavailable" -> AppEvent.RELAY_DNS;
                    default -> AppEvent.RELAY_RETRY;
                };
                change.record();
                changed.run();
            });
        }
    }

    /** Search in parallel. A fingerprint is exact, a short handle may have conflicting replies. */
    public Optional<PeerAnnouncement> lookup(String query) throws IOException {
        if (servers.isEmpty()) return Optional.empty();
        var replies = new ExecutorCompletionService<Optional<PeerAnnouncement>>(searches);
        var pending = new ArrayList<Future<Optional<PeerAnnouncement>>>();
        PeerAnnouncement match = null;
        boolean responded = false;
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(8);
        try {
            for (var server : servers.values()) {
                if (server.dialer == null) continue;
                pending.add(replies.submit(() -> {
                    lookups.acquire();
                    try { return server.dialer.lookup(query); }
                    finally { lookups.release(); }
                }));
            }
            for (int left = pending.size(); left > 0; left--) {
                var next = replies.poll(end - System.nanoTime(),TimeUnit.NANOSECONDS);
                if (next == null) break;
                Optional<PeerAnnouncement> reply;
                try { reply = next.get(); }
                catch (ExecutionException | CancellationException unavailable) { continue; }
                responded = true;
                if (reply.isEmpty()) continue;
                var found = reply.get();
                if (query.equals(found.getFingerprint())) return reply;
                if (match != null && !match.getFingerprint().equals(found.getFingerprint()))
                    throw new IllegalArgumentException("Multiple matches. Use the full contact card.");
                match = found;
            }
            if (!responded) throw new IOException("No relay responded. Check Diagnostics.");
            return Optional.ofNullable(match);
        } catch (InterruptedException canceled) {
            Thread.currentThread().interrupt();
            throw new InterruptedIOException("Relay lookup canceled");
        } catch (RejectedExecutionException stopped) {
            throw new IOException("Relay stopped",stopped);
        } finally {
            pending.forEach(task -> task.cancel(true));
        }
    }

    /** Try registered servers in preference order, then those still starting.
     * Never race SEND requests or retry once a connection has been handed to the file protocol. */
    public Link connect(String fingerprint, String pinned) throws IOException {
        if (pinned != null) {
            var server = servers.get(pinned);
            if (server == null || server.dialer == null)
                throw new IOException("This relay is no longer configured. Start a new transfer.");
            return connect(server,fingerprint);
        }
        var choices = new ArrayList<Server>();
        var starting = new ArrayList<Server>();
        for (Server server : servers.values()) {
            switch (server.state) {
                case "Online" -> choices.add(server);
                case "Connecting" -> starting.add(server);
            }
        }
        choices.addAll(starting);
        IOException failure = null;
        for (var server : choices) {
            if (failure != null) AppEvent.RELAY_NEXT.record();
            try { return connect(server,fingerprint); }
            catch (IOException unavailable) { failure = unavailable; }
        }
        if (failure == null) throw new IOException("No relay is connected. Check Diagnostics.");
        if (choices.size() == 1) throw failure;
        throw new TransferProblem(AppEvent.RELAY_NO_MATCH,
                "Could not reach the recipient. Check that both devices are online on a shared relay.");
    }

    private Link connect(Server server, String peer) throws IOException {
        if (closed || Thread.currentThread().isInterrupted()) throw new InterruptedIOException("Relay stopped");
        return new Link(server.address,server.dialer.connect(peer));
    }

    @Override public void close() {
        closed = true;
        searches.shutdownNow();
        for (var server : servers.values()) {
            if (server.dialer != null) server.dialer.close();
        }
    }
}
