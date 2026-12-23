/*
 * Copyright (c) 2026 Ramjee Prasad
 * Licensed under a custom Non-Commercial, Attribution, Share-Alike License.
 * See the LICENSE file in the project root for full license information.
 *
 * Project: anonet-client
 * Package: com.anonet.anonetclient.publicnet
 * Created by: Ashish Kushwaha on 03-02-2026 10:00
 * File: ReliableUdp.java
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

import java.io.*;
import java.net.*;
import java.nio.ByteBuffer;
import java.util.concurrent.*;
import java.util.function.Consumer;

/**
 * Experimental datagram transport. One receive loop owns the socket after
 * setup. An ACK is only for a single ordered fragment, never for the file.
 */
public final class ReliableUdp implements Closeable {
    private static final int MAGIC = 0x414e5502, HEADER = 17, PART = 1100, MAX = 262144;
    private static final byte OPEN = 1, ACK = 2, DATA = 3, FIN = 4;
    interface Port {
        void send(DatagramPacket packet) throws IOException;
        void receive(DatagramPacket packet) throws IOException;
        void setSoTimeout(int millis) throws SocketException;
        boolean isClosed();
        int getLocalPort();
        void close();
    }
    record SocketPort(DatagramSocket socket) implements Port {
        public void send(DatagramPacket p) throws IOException { socket.send(p); }
        public void receive(DatagramPacket p) throws IOException { socket.receive(p); }
        public void setSoTimeout(int millis) throws SocketException { socket.setSoTimeout(millis); }
        public boolean isClosed() { return socket.isClosed(); }
        public int getLocalPort() { return socket.getLocalPort(); }
        public void close() { socket.close(); }
    }
    private final Port socket;
    private final InetSocketAddress remote;
    private final Object writer = new Object();
    private volatile Consumer<byte[]> consumer = ignored -> {};
    private volatile Consumer<String> status = ignored -> {};
    private volatile boolean connected;
    private volatile CompletableFuture<Void> pending;
    private volatile long sent;
    private long expected = 1;
    private ByteBuffer message;

    public ReliableUdp(DatagramSocket socket, InetSocketAddress remote) {
        this(new SocketPort(socket),remote);
    }
    ReliableUdp(Port socket, InetSocketAddress remote) {
        this.socket = socket;
        this.remote = remote;
    }
    public void setDataCallback(Consumer<byte[]> value) { consumer = value; }
    public void setStatusCallback(Consumer<String> value) { status = value; }
    public boolean isConnected() { return connected && !socket.isClosed(); }

    private void write(byte kind, long seq, int total, byte[] buffer, int offset, int count) throws IOException {
        byte[] packet = ByteBuffer.allocate(HEADER + count).putInt(MAGIC).put(kind).putLong(seq)
                .putInt(total).put(buffer,offset,count).array();
        socket.send(new DatagramPacket(packet,packet.length,remote));
    }
    private void control(byte kind,long seq) throws IOException {
        write(kind,seq,0,new byte[0],0,0);
    }
    private ByteBuffer read() throws IOException {
        byte[] data = new byte[HEADER + PART + 1];
        var packet = new DatagramPacket(data,data.length);
        socket.receive(packet);
        if (!remote.equals(packet.getSocketAddress()) || packet.getLength() < HEADER
                || packet.getLength() > HEADER + PART) return null;
        var buffer = ByteBuffer.wrap(data,0,packet.getLength());
        return buffer.getInt() == MAGIC ? buffer : null;
    }
    public boolean connect() throws IOException { return establish(true); }
    public boolean accept() throws IOException { return establish(false); }
    private synchronized boolean establish(boolean initiate) throws IOException {
        if (connected) throw new IOException("UDP channel already connected");
        socket.setSoTimeout(500);
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
        while (System.nanoTime() < deadline) {
            if (initiate) control(OPEN,0);
            try {
                var b = read();
                if (b == null) continue;
                byte kind = b.get();
                if (b.getLong() != 0) continue;
                if (kind == OPEN) control(ACK,0);
                if (kind == OPEN || (initiate && kind == ACK)) {
                    connected = true;
                    return true;
                }
            } catch (SocketTimeoutException retry) { /* wait for the next OPEN */ }
        }
        return false;
    }
    public void send(byte[] data) throws IOException { sendAndWait(data); }
    public void sendAndWait(byte[] data) throws IOException {
        if (data.length == 0 || data.length > MAX) throw new IOException("Invalid UDP message length");
        synchronized (writer) {
            for (int start = 0; start < data.length; start += PART) {
                if (!isConnected()) throw new IOException("UDP channel closed");
                int count = Math.min(PART,data.length-start);
                long seq = ++sent;
                var receipt = new CompletableFuture<Void>();
                pending = receipt;
                try {
                    for (int attempt = 0; attempt < 8; attempt++) {
                        write(DATA,seq,data.length,data,start,count);
                        try {
                            receipt.get(750,TimeUnit.MILLISECONDS);
                            break;
                        } catch (TimeoutException e) {
                            if (attempt == 7) throw new SocketTimeoutException("Missing UDP acknowledgment");
                        }
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    close();
                    throw new InterruptedIOException();
                } catch (ExecutionException | IOException e) {
                    close();
                    throw new IOException("UDP send failed",e);
                } finally { pending = null; }
            }
        }
    }

    public synchronized void processIncoming() throws IOException {
        ByteBuffer packet;
        try { packet = read(); } catch (SocketTimeoutException e) { return; }
        if (packet == null) return;
        byte kind = packet.get();
        long seq = packet.getLong();
        int total = packet.getInt();
        if (kind == OPEN && seq == 0) { control(ACK,0); return; }
        if (kind == FIN) { close(); return; }
        if (kind == ACK) {
            var ack = pending;
            if (seq == sent && ack != null) ack.complete(null);
            return;
        }
        if (kind != DATA || total < 1 || total > MAX) return;
        if (seq < expected) { control(ACK,seq); return; }
        if (seq != expected) return;
        if (message == null) message = ByteBuffer.allocate(total);
        if (message.capacity() != total || packet.remaining() != Math.min(PART,message.remaining()))
            throw new IOException("Inconsistent UDP fragments");
        message.put(packet);
        if (!message.hasRemaining()) {
            consumer.accept(message.array());
            message = null;
        }
        expected++;
        control(ACK,seq);
    }

    @Override public void close() {
        boolean notify = connected;
        connected = false;
        var ack = pending;
        if (ack != null) ack.completeExceptionally(new EOFException());
        if (notify) try { control(FIN,0); } catch (IOException ignored) {}
        socket.close();
        if (notify) status.accept("UDP connection closed");
    }
}
