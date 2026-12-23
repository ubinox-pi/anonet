/*

Copyright (c) 2026 Ramjee Prasad
Licensed under a custom Non-Commercial, Attribution, Share-Alike Licenve se.
See the LICENSE file in the project root for full license information.

Project: anonet-client
Package: com.anonet.anonetclient.relay
Created by: Ashish Kushwaha on 23-03-2026 10:30
File: RelayServerMain.java

This source code is intended for educational and non-commercial purposes only.
Redistribution and use in source and binary forms, with or without modification,
are permitted provided that the following conditions are met:
  - Attribution must be given to the original author.
  - The code must be shared under the same license.
  - Commercial use is strictly prohibited.

*/

package com.anonet.anonetclient.relay;

import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.security.KeyStore;
import java.util.Arrays;
import java.util.concurrent.Semaphore;
import javax.net.ssl.*;

/** A headless forwarder. It has no user identity, download folder or file receiver. */
public final class RelayServerMain {
    private RelayServerMain() {}

    public static void main(String[] args) throws Exception {
        if (args.length == 1 && "--check".equals(args[0])) {
            tlsContext();
            System.out.println("TLS key material loaded. No listening socket opened.");
            return;
        }
        if (args.length > 2 || (args.length == 2 && !"--local".equals(args[1])))
            throw new IllegalArgumentException("Usage: [port [--local]] or --check");
        int port = args.length == 0 ? 51822 : Integer.parseInt(args[0]);
        boolean local = args.length == 2 && "--local".equals(args[1]);
        try (ServerSocket server = local ? new ServerSocket(port, 64, InetAddress.getByName("127.0.0.1"))
                : tlsContext().getServerSocketFactory().createServerSocket(port)) {
            System.out.println("Anonet relay listening on " + server.getLocalPort() + (local ? " (loopback)" : " (TLS)"));
            serve(server);
        }
    }

    static SSLContext tlsContext() throws Exception {
        String path = System.getenv("ANONET_KEYSTORE");
        String credential = System.getenv("ANONET_KEYSTORE_PASSWORD");
        String file = System.getenv("ANONET_KEYSTORE_PASSWORD_FILE");
        if (file != null) credential = Files.readString(Path.of(file)).stripTrailing();
        if (path == null || credential == null || credential.isBlank())
            throw new IllegalArgumentException("Set ANONET_KEYSTORE and ANONET_KEYSTORE_PASSWORD for public TLS");
        char[] password = credential.toCharArray();
        try (InputStream in = Files.newInputStream(Path.of(path))) {
            KeyStore keys = KeyStore.getInstance("PKCS12");
            keys.load(in, password);
            boolean available = false;
            for (String alias : java.util.Collections.list(keys.aliases())) {
                if (keys.isKeyEntry(alias) && keys.getCertificate(alias) instanceof java.security.cert.X509Certificate cert) {
                    cert.checkValidity();
                    available = true;
                }
            }
            if (!available) throw new java.security.KeyStoreException("No server key and certificate in keystore");
            var managers = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            managers.init(keys, password);
            SSLContext tls = SSLContext.getInstance("TLS");
            tls.init(managers.getKeyManagers(), null, null);
            return tls;
        } finally { Arrays.fill(password, ' '); }
    }

    public static void serve(ServerSocket server) throws IOException {
        var hub = new RelayHub();
        var capacity = new Semaphore(512);
        while (!server.isClosed()) {
            Socket socket = server.accept();
            if (!capacity.tryAcquire()) { socket.close(); continue; }
            Thread.startVirtualThread(() -> {
                try (socket) {
                    socket.setTcpNoDelay(true);
                    hub.handle(socket);
                } catch (Exception ignored) {
                    // Malformed, timed-out or disconnected clients affect only their own stream.
                } finally { capacity.release(); }
            });
        }
    }
}
