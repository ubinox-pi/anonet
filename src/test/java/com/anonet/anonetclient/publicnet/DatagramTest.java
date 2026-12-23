/* ANONET • Copyright (c) 2026 Ramjee Prasad. See LICENSE. */
package com.anonet.anonetclient.publicnet;

import java.net.*;
import java.nio.file.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class DatagramTest {
    private static final class Link implements ReliableUdp.Port {
        final BlockingQueue<byte[]> queue = new LinkedBlockingQueue<>();
        final InetSocketAddress address;
        volatile boolean closed;
        volatile int drop;
        Link remote;
        int timeout;
        Link(int port) { address = new InetSocketAddress("127.0.0.1",port); }
        public int getLocalPort() { return address.getPort(); }
        public boolean isClosed() { return closed; }
        public void setSoTimeout(int ms) { timeout = ms; }
        public void close() { closed = true; }
        public void send(DatagramPacket packet) {
            assertEquals(remote.address,packet.getSocketAddress());
            if (--drop != 0) remote.queue.add(packet.getData().clone());
        }
        public void receive(DatagramPacket packet) throws SocketTimeoutException {
            try {
                var data = queue.poll(timeout,TimeUnit.MILLISECONDS);
                if (data == null) throw new SocketTimeoutException();
                System.arraycopy(data,0,packet.getData(),0,data.length);
                packet.setLength(data.length);
                packet.setSocketAddress(remote.address);
            } catch (InterruptedException e) { throw new SocketTimeoutException(); }
        }
    }

    @Test @Timeout(20) void lostAcknowledgementDoesNotDuplicateAFragment(@TempDir Path work) throws Exception {
        var left = new Link(4000);
        var right = new Link(4100);
        left.remote = right;
        right.remote = left;
        right.drop = 2;
        try (var sender = new UdpChannel(left,right.address);
             var receiver = new UdpChannel(right,left.address)) {
            DatagramIT.exchange(work,sender,receiver);
        }
        assertTrue(right.drop < 0);
    }
}
