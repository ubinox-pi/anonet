/* ANONET • Copyright (c) 2026 Ramjee Prasad. See LICENSE. */
package com.anonet.anonetclient.publicnet;

import com.anonet.anonetclient.transfer.*;
import java.io.*;
import java.net.*;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/** Adapts one authenticated file exchange to a message-oriented channel. */
final class DatagramStream extends Socket {
    private final UdpChannel channel;
    private final InputStream input = new InputStream() {
        private ByteArrayInputStream current = new ByteArrayInputStream(new byte[0]);
        @Override public int read() throws IOException {
            byte[] one = new byte[1];
            return read(one) < 0 ? -1 : one[0] & 255;
        }
        @Override public int read(byte[] bytes,int offset,int length) throws IOException {
            if (length == 0) return 0;
            if (current.available() == 0) {
                try {
                    var packet = channel.receive(TransferProtocol.SOCKET_TIMEOUT_MS,TimeUnit.MILLISECONDS);
                    if (packet == null) throw new SocketTimeoutException("UDP peer did not reply");
                    current = new ByteArrayInputStream(packet);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new InterruptedIOException();
                }
            }
            return current.read(bytes,offset,length);
        }
    };
    private final OutputStream output = new ByteArrayOutputStream() {
        @Override public void flush() throws IOException {
            if (size() > 0) {
                channel.sendAndWait(toByteArray());
                reset();
            }
        }
    };
    DatagramStream(UdpChannel channel) { this.channel = channel; }
    @Override public InputStream getInputStream() { return input; }
    @Override public OutputStream getOutputStream() { return output; }
    // Caller owns the UDP session and may send another file through it.
    @Override public void close() throws IOException { super.close(); }

    static void progress(Consumer<TransferProgress> callback,long count,long size) {
        if (callback != null) {
            int block = TransferProtocol.CHUNK_SIZE;
            callback.accept(new TransferProgress(count,size,(int)Math.ceilDiv(count,block),
                    (int)Math.ceilDiv(size,block),TransferProgress.TransferState.TRANSFERRING));
        }
    }
}
