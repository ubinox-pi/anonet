/*
 * Copyright (c) 2026 Ramjee Prasad
 * Licensed under a custom Non-Commercial, Attribution, Share-Alike License.
 * See the LICENSE file in the project root for full license information.
 *
 * Project: anonet-client
 * Package: com.anonet.anonetclient.transfer
 * Created by: Ashish Kushwaha on 19-01-2026 22:30
 * File: FileTransferService.java
 *
 * This source code is intended for educational and non-commercial purposes only.
 * Redistribution and use in source and binary forms, with or without modification,
 * are permitted provided that the following conditions are met:
 *   - Attribution must be given to the original author.
 *   - The code must be shared under the same license.
 *   - Commercial use is strictly prohibited.
 *
 */

package com.anonet.anonetclient.transfer;

import com.anonet.anonetclient.identity.LocalIdentity;
import com.anonet.anonetclient.logging.AppEvent;
import com.anonet.anonetclient.relay.RelayPool;
import com.anonet.anonetclient.security.RateLimiter;
import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.Set;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import static com.anonet.anonetclient.transfer.TransferProtocol.*;

/** Owns the listening socket, live streams and the per-transfer lifecycle. */
public final class FileTransferService implements AutoCloseable {
    public enum Route { LOCAL, INTERNET }
    public enum State { CONNECTING, OFFER, TRANSFERRING, COMPLETE, FAILED, CANCELED }
    @FunctionalInterface public interface Consent { Path ask(Job job) throws Exception; }

    public static final class Job {
        public final Route route;
        public final boolean received;
        public volatile String peer;
        public volatile String relay;
        public volatile String pinnedRelay;
        public volatile String filename;
        public volatile long size;
        public volatile long bytes;
        public volatile Path file;
        public volatile String error;
        public volatile State state = State.CONNECTING;
        public final long started = System.currentTimeMillis();
        private volatile Socket socket;
        private volatile Thread thread;
        private volatile boolean canceled;
        private volatile long lastUpdate;

        private Job(Route route, boolean received) { this.route = route; this.received = received; }

        public void cancel() {
            canceled = true;
            closeSocket(socket);
            if (thread != null) thread.interrupt();
        }
        public boolean active() { return state == State.CONNECTING || state == State.OFFER || state == State.TRANSFERRING; }
    }

    private final LocalIdentity me;
    private final Set<Job> active = ConcurrentHashMap.newKeySet();
    private final Consumer<Job> updates;
    private final Consent consent;
    private final Semaphore capacity;
    private final RateLimiter limit = new RateLimiter(10, 2);
    private final KnownPeersStore sightings;
    private final AtomicBoolean stopped = new AtomicBoolean();
    private ServerSocket listener;

    public FileTransferService(LocalIdentity me, int max, Path profile, Consumer<Job> updates, Consent consent) {
        this.me = me;
        this.capacity = new Semaphore(max);
        this.updates = updates;
        this.consent = consent;
        this.sightings = new KnownPeersStore(profile);
    }

    public int listen() throws IOException {
        for (int i = 0; i <= 5; i++) {
            try { listener = new ServerSocket(TRANSFER_PORT + i); break; }
            catch (BindException busy) { if (i == 5) throw busy; }
        }
        Thread.startVirtualThread(() -> {
            while (!stopped.get()) {
                try {
                    Socket socket = listener.accept();
                    if (limit.tryAcquire(socket.getInetAddress())) incoming(socket, Route.LOCAL);
                    else closeSocket(socket);
                } catch (IOException e) {
                    if (stopped.get() || listener.isClosed()) break;
                }
            }
        });
        return listener.getLocalPort();
    }

    public boolean active() { return !active.isEmpty(); }
    public boolean seen(String peer) { return sightings.isKnown(peer); }

    public void incoming(Socket socket, Route route) {
        incoming(socket,route,null);
    }

    public void incoming(Socket socket, Route route, String relay) {
        var job = new Job(route, true);
        job.relay = relay;
        job.socket = socket;
        submit(job, () -> socket);
    }

    public void send(Route route, Callable<Socket> connect, String fingerprint, Path path) {
        submit(outgoing(route,fingerprint,path),connect);
    }

    public void sendViaRelay(RelayPool relays, String pinned, String fingerprint, Path path) {
        var job = outgoing(Route.INTERNET,fingerprint,path);
        job.pinnedRelay = pinned;
        job.relay = pinned;
        submit(job, () -> {
            var link = relays.connect(fingerprint,pinned);
            job.relay = link.address();
            return link.socket();
        });
    }

    private Job outgoing(Route route, String fingerprint, Path path) {
        var job = new Job(route, false);
        job.peer = fingerprint;
        job.filename = path.getFileName().toString();
        job.size = path.toFile().length();
        job.file = path;
        return job;
    }

    public static Socket direct(InetSocketAddress address) throws IOException {
        Socket socket = new Socket();
        try {
            socket.connect(address, CONNECT_TIMEOUT_MS);
            return socket;
        } catch (IOException e) {
            closeSocket(socket);
            throw e;
        }
    }

    private void submit(Job job, Callable<Socket> connect) {
        if (stopped.get() || !capacity.tryAcquire()) {
            closeSocket(job.socket);
            if (!stopped.get()) AppEvent.BUSY.record();
            if (!job.received) {
                job.state = State.FAILED;
                job.error = "Transfer limit reached. Retry when another transfer finishes.";
                updates.accept(job);
            }
            return;
        }
        active.add(job);
        if (!job.received) {
            (job.route == Route.LOCAL ? AppEvent.SEND_LOCAL : AppEvent.SEND_INTERNET).record();
            updates.accept(job);
        }
        Thread.startVirtualThread(() -> {
            job.thread = Thread.currentThread();
            try {
                if (stopped.get() || job.canceled) throw new InterruptedException();
                job.socket = connect.call();
                if (stopped.get() || job.canceled) throw new InterruptedException();
                job.socket.setSoTimeout(SOCKET_TIMEOUT_MS);
                if (job.received) {
                    job.file = LanFileReceiver.receive(job.socket, me, (peer, metadata) -> {
                        job.peer = peer;
                        job.filename = metadata.getFileName();
                        job.size = metadata.getFileSize();
                        job.state = State.OFFER;
                        (job.route == Route.LOCAL ? AppEvent.REQUEST_LOCAL : AppEvent.REQUEST_RELAY).record();
                        updates.accept(job);
                        Path result = consent.ask(job);
                        if (stopped.get() || job.canceled) return null;
                        if (result != null) AppEvent.ACCEPTED.record();
                        return result;
                    }, bytes -> progress(job, bytes));
                    sightings.addPeer(job.peer);
                } else {
                    LanFileSender.send(job.socket, me, job.peer, job.file, bytes -> progress(job, bytes));
                }
                job.state = State.COMPLETE;
                (job.received ? AppEvent.RECEIVED : AppEvent.SENT).record();
            } catch (Exception error) {
                (job.canceled ? AppEvent.CANCELLED : failureEvent(job.received,error)).record();
                job.state = job.canceled ? State.CANCELED : State.FAILED;
                job.error = error instanceof SocketTimeoutException ? "Peer timed out"
                        : error instanceof IOException && error.getMessage() != null ? error.getMessage()
                        : "Unable to verify or complete this transfer";
            } finally {
                closeSocket(job.socket);
                active.remove(job);
                capacity.release();
                job.thread = null;
                if (!stopped.get() && job.filename != null) updates.accept(job);
            }
        });
    }

    static AppEvent failureEvent(boolean received, Exception error) {
        if (error instanceof SocketTimeoutException || error instanceof TimeoutException) return AppEvent.TIMEOUT;
        if (error instanceof AccessDeniedException) return AppEvent.ACCESS_DENIED;
        if (error instanceof TransferProblem problem) return problem.event();
        return received ? AppEvent.RECEIVE_FAILED : AppEvent.SEND_FAILED;
    }

    private void progress(Job job, long bytes) {
        job.bytes = bytes;
        job.state = State.TRANSFERRING;
        long now = System.nanoTime();
        if (now - job.lastUpdate > 125_000_000L) {
            job.lastUpdate = now;
            updates.accept(job);
        }
    }

    private static void closeSocket(Socket socket) {
        if (socket != null) try { socket.close(); } catch (IOException ignored) {}
    }

    @Override public void close() {
        stopped.set(true);
        if (listener != null) try { listener.close(); } catch (IOException ignored) {}
        active.forEach(Job::cancel);
        limit.shutdown();
    }
}
