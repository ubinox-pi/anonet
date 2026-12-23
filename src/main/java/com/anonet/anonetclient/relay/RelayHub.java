/* ANONET • Copyright (c) 2026 Ramjee Prasad. See LICENSE. */
package com.anonet.anonetclient.relay;

import com.anonet.anonetclient.dht.PeerAnnouncement;
import java.io.*;
import java.net.Socket;
import java.security.*;
import java.util.concurrent.*;

/** One outbound wait socket per online peer. Each match owns two exclusive streams. */
public final class RelayHub {
    static final int VERSION = 0x414e3201;
    static final int LISTEN = 1, LOOKUP = 2, SEND = 3, READY = 4, LINK = 5, RETRY = 6, ABSENT = 7;
    private final SecureRandom random = new SecureRandom();
    private final ConcurrentMap<String, Slot> waiting = new ConcurrentHashMap<>();

    private static final class Slot {
        final PeerAnnouncement card;
        final SynchronousQueue<Match> offers = new SynchronousQueue<>();
        Slot(PeerAnnouncement card) { this.card = card; }
    }
    private record Match(Socket sender, CompletableFuture<Void> done) {}

    static byte[] frame(DataInputStream input) throws IOException {
        int length = input.readUnsignedShort();
        if (length < 1 || length > 2048) throw new IOException("Invalid relay message");
        byte[] value = new byte[length];
        input.readFully(value);
        return value;
    }

    static void write(DataOutputStream output, byte[] data) throws IOException {
        output.writeShort(data.length);
        output.write(data);
        output.flush();
    }

    public void handle(Socket socket) throws Exception {
        socket.setSoTimeout(15000);
        var in = new DataInputStream(socket.getInputStream());
        var out = new DataOutputStream(socket.getOutputStream());
        if (in.readInt() != VERSION) throw new IOException("Unsupported relay version");
        switch (in.readUnsignedByte()) {
            case LISTEN -> listen(socket, in, out);
            case LOOKUP -> {
                String id = in.readUTF();
                var matches = waiting.values().stream().map(slot -> slot.card)
                        .filter(c -> c.getUsername().equals(id) || c.getFingerprint().equals(id)).limit(2).toList();
                if (matches.size() == 1) write(out, matches.getFirst().toBytes());
                else { out.writeShort(0); out.flush(); }
            }
            case SEND -> {
                Slot slot = waiting.get(in.readUTF());
                var match = new Match(socket, new CompletableFuture<>());
                if (slot == null || !slot.offers.offer(match, 2, TimeUnit.SECONDS)) {
                    out.writeByte(ABSENT);
                    out.flush();
                    return;
                }
                match.done.get();
            }
            default -> throw new IOException("Unsupported operation");
        }
    }

    private void listen(Socket target, DataInputStream input, DataOutputStream output) throws Exception {
        byte[] challenge = new byte[32];
        random.nextBytes(challenge);
        write(output, challenge);
        byte[] bytes = frame(input);
        var card = PeerAnnouncement.fromBytes(bytes);
        if (!card.validIdentity()) throw new IOException("Invalid registration");
        var signature = Signature.getInstance("SHA256withECDSA");
        signature.initVerify(card.getPublicKey());
        signature.update(challenge);
        signature.update(bytes);
        if (!signature.verify(frame(input))) throw new IOException("Registration failed");
        var slot = new Slot(card);
        waiting.put(card.getFingerprint(), slot);
        Match match;
        try {
            output.writeByte(READY);
            output.flush();
            match = slot.offers.poll(24, TimeUnit.SECONDS);
        } finally {
            waiting.remove(card.getFingerprint(), slot);
        }
        if (match == null) {
            output.writeByte(RETRY);
            output.flush();
            return;
        }
        try {
            Socket sender = match.sender;
            target.setSoTimeout(0);
            sender.setSoTimeout(0);
            output.writeByte(LINK);
            output.flush();
            sender.getOutputStream().write(LINK);
            sender.getOutputStream().flush();
            bridge(target, sender);
        } finally {
            match.done.complete(null);
        }
    }

    private static void bridge(Socket a, Socket b) throws InterruptedException {
        var lastActivity = new java.util.concurrent.atomic.AtomicLong(System.nanoTime());
        var stopped = new CountDownLatch(1);
        Runnable finish = () -> {
            try { a.close(); } catch (IOException ignored) {}
            try { b.close(); } catch (IOException ignored) {}
            stopped.countDown();
        };
        Thread.startVirtualThread(() -> copy(a, b, lastActivity, finish));
        Thread.startVirtualThread(() -> copy(b, a, lastActivity, finish));
        try {
            while (!stopped.await(10, TimeUnit.SECONDS)) {
                if (System.nanoTime() - lastActivity.get() > TimeUnit.SECONDS.toNanos(150)) break;
            }
        } finally {
            finish.run();
        }
    }

    private static void copy(Socket from, Socket to, java.util.concurrent.atomic.AtomicLong activity, Runnable finish) {
        try {
            InputStream in = from.getInputStream();
            OutputStream out = to.getOutputStream();
            byte[] block = new byte[65536];
            int n;
            while ((n = in.read(block)) != -1) {
                out.write(block, 0, n);
                out.flush();
                activity.set(System.nanoTime());
            }
        } catch (IOException ignored) {
            // A canceled transfer closes both directions of this pair only.
        } finally {
            finish.run();
        }
    }
}
