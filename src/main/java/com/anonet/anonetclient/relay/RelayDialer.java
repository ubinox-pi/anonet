/* ANONET • Copyright (c) 2026 Ramjee Prasad. See LICENSE. */
package com.anonet.anonetclient.relay;

import com.anonet.anonetclient.logging.AppEvent;
import com.anonet.anonetclient.transfer.TransferProblem;
import com.anonet.anonetclient.dht.PeerAnnouncement;
import com.anonet.anonetclient.identity.LocalIdentity;
import java.io.*;
import java.net.*;
import java.security.Signature;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;
import javax.net.ssl.*;
import static com.anonet.anonetclient.relay.RelayHub.*;

/** Outbound-only rendezvous works without inbound mappings on either client. */
public final class RelayDialer implements AutoCloseable {
    public record Endpoint(String host, int port, boolean tls) {
        public static Endpoint parse(String address) {
            String input = address.strip();
            URI uri;
            try {
                uri = URI.create(input.contains("://") ? input : "tls://" + input);
            } catch (IllegalArgumentException malformed) {
                throw new IllegalArgumentException("Enter a relay address such as relay.example.org:443.");
            }
            String host = uri.getHost();
            boolean local = "tcp".equalsIgnoreCase(uri.getScheme()) && ("127.0.0.1".equals(host) || "[::1]".equals(host));
            if (host == null || (!local && !"tls".equalsIgnoreCase(uri.getScheme())) || uri.getUserInfo() != null
                    || input.endsWith(":") || !uri.getPath().isEmpty() || uri.getQuery() != null || uri.getFragment() != null
                    || uri.getPort() > 65535 || uri.getPort() == 0)
                throw new IllegalArgumentException("Enter a relay hostname and port, for example relay.example.org:443");
            return new Endpoint(host.toLowerCase(Locale.ROOT), uri.getPort() < 0 ? 443 : uri.getPort(), !local);
        }

        public String address() { return (tls ? "" : "tcp://") + host + ":" + port; }
    }

    @FunctionalInterface interface Connector { Socket open(Endpoint endpoint) throws IOException; }
    private final Connector connector;
    private final LocalIdentity me;
    private final String handle;
    private final Endpoint endpoint;
    private volatile boolean closed;
    private volatile Socket pending;
    private Thread worker;

    public RelayDialer(LocalIdentity identity, String handle, String address) {
        this(identity, handle, address, RelayDialer::dial);
    }

    RelayDialer(LocalIdentity identity, String handle, String address, Connector connector) {
        this.connector = connector;
        this.me = identity;
        this.handle = handle;
        endpoint = Endpoint.parse(address);
    }

    static Socket dial(Endpoint endpoint) throws IOException {
        Socket socket = new Socket();
        try {
            socket.setSoTimeout(12000);
            socket.connect(new InetSocketAddress(endpoint.host, endpoint.port), 8000);
            socket.setTcpNoDelay(true);
            if (endpoint.tls) {
                var factory = (SSLSocketFactory) SSLSocketFactory.getDefault();
                var tls = (SSLSocket) factory.createSocket(socket,endpoint.host,endpoint.port,true);
                socket = tls;
                tls.setSoTimeout(12000);
                var parameters = tls.getSSLParameters();
                parameters.setEndpointIdentificationAlgorithm("HTTPS");
                tls.setSSLParameters(parameters);
                tls.startHandshake();
            }
            return socket;
        } catch (IOException e) {
            socket.close();
            throw e;
        }
    }

    private Socket open(int action) throws IOException {
        if (closed) throw new IOException("Relay stopped");
        Socket socket = connector.open(endpoint);
        try {
            if (closed) throw new IOException("Relay stopped");
            var output = new DataOutputStream(socket.getOutputStream());
            output.writeInt(VERSION);
            output.writeByte(action);
            output.flush();
            return socket;
        } catch (IOException e) {
            socket.close();
            throw e;
        }
    }

    public Optional<PeerAnnouncement> lookup(String query) throws IOException {
        try (Socket socket = open(LOOKUP)) {
            var output = new DataOutputStream(socket.getOutputStream());
            output.writeUTF(query);
            output.flush();
            var input = new DataInputStream(socket.getInputStream());
            int length = input.readUnsignedShort();
            if (length == 0) return Optional.empty();
            if (length > 2048) throw new IOException("Invalid directory reply");
            byte[] data = new byte[length];
            input.readFully(data);
            var peer = PeerAnnouncement.fromBytes(data);
            if (!peer.validIdentity() || !(query.equals(peer.getUsername()) || query.equals(peer.getFingerprint())))
                throw new IOException("Unverified relay response");
            return Optional.of(peer);
        }
    }

    public Socket connect(String peer) throws IOException {
        Socket socket = open(SEND);
        try {
            var output = new DataOutputStream(socket.getOutputStream());
            output.writeUTF(peer);
            output.flush();
            if (socket.getInputStream().read() != LINK) throw new TransferProblem(AppEvent.OFFLINE, "Recipient is offline or busy on this relay");
            return socket;
        } catch (IOException e) {
            socket.close();
            throw e;
        }
    }

    public void start(Consumer<Socket> accept, Consumer<String> status) {
        worker = Thread.startVirtualThread(() -> {
            int backoff = 1;
            while (!closed) {
                Socket socket = null;
                try {
                    socket = open(LISTEN);
                    pending = socket;
                    if (closed) break;
                    var input = new DataInputStream(socket.getInputStream());
                    var output = new DataOutputStream(socket.getOutputStream());
                    byte[] challenge = frame(input);
                    var card = PeerAnnouncement.create(handle, me.getFingerprint(), me.getPublicKey(), List.of(), me.getPrivateKey());
                    byte[] data = card.toBytes();
                    var signature = Signature.getInstance("SHA256withECDSA");
                    signature.initSign(me.getPrivateKey());
                    signature.update(challenge);
                    signature.update(data);
                    write(output, data);
                    write(output, signature.sign());
                    if (input.readUnsignedByte() != READY) throw new IOException("Relay refused registration");
                    socket.setSoTimeout(35000);
                    status.accept("Online");
                    backoff = 1;
                    int reply = input.readUnsignedByte();
                    if (reply == LINK && !closed) {
                        pending = null;
                        accept.accept(socket);
                        socket = null;
                    } else if (reply != RETRY) throw new IOException("Relay disconnected");
                } catch (Exception e) {
                    if (closed) break;
                    status.accept(e instanceof SSLHandshakeException ? "Check TLS certificate"
                            : e instanceof UnknownHostException ? "Relay name unavailable"
                            : "Reconnecting");
                    try { Thread.sleep(backoff * 1000L); } catch (InterruptedException stop) { break; }
                    backoff = Math.min(30, backoff * 2);
                } finally {
                    if (socket != null) try { socket.close(); } catch (IOException ignored) {}
                    pending = null;
                }
            }
        });
    }

    @Override public void close() {
        closed = true;
        if (worker != null) worker.interrupt();
        Socket socket = pending;
        if (socket != null) try { socket.close(); } catch (IOException ignored) {}
    }
}
