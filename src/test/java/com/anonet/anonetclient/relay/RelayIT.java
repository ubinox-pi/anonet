/* ANONET • Copyright (c) 2026 Ramjee Prasad. See LICENSE. */
package com.anonet.anonetclient.relay;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import java.net.*;
import java.nio.file.Path;
import java.util.List;

/** Run with -Dtest=RelayIT on hosts that permit loopback sockets. */
class RelayIT {
    @Test @Timeout(25) void realSocketTransfer(@TempDir Path work) throws Exception {
        transfer(work,new ServerSocket(0,32,InetAddress.getByName("127.0.0.1")),"tcp");
    }

    @Test @Timeout(30)
    @org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable(named="ANONET_TEST_TLS",matches="yes")
    void realTlsTransfer(@TempDir Path work) throws Exception {
        var server = RelayServerMain.tlsContext().getServerSocketFactory()
                .createServerSocket(0,32,InetAddress.getByName("127.0.0.1"));
        transfer(work,server,"tls");
    }

    @Test @Timeout(35)
    @org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable(named="ANONET_TEST_TLS",matches="yes")
    void twoIndependentTlsServers(@TempDir Path work) throws Exception {
        var tls = RelayServerMain.tlsContext().getServerSocketFactory();
        var local = InetAddress.getByName("127.0.0.1");
        try (var first = tls.createServerSocket(0,32,local);
             var second = tls.createServerSocket(0,32,local)) {
            serve(first);
            serve(second);
            String a = "127.0.0.1:" + first.getLocalPort();
            String b = "127.0.0.1:" + second.getLocalPort();
            RelayFlowTest.multiDelivery(work,RelayDialer::dial,List.of(a,b),List.of(b),null,b);
        }
    }

    private void serve(ServerSocket server) {
        Thread.startVirtualThread(() -> {
            try { RelayServerMain.serve(server); }
            catch (Exception e) { if (!server.isClosed()) throw new AssertionError(e); }
        });
    }

    private void transfer(Path work,ServerSocket server,String scheme) throws Exception {
        try (server) {
            serve(server);
            RelayFlowTest.deliver(work,RelayFlowTest.identity(),RelayFlowTest.identity(),
                    scheme + "://127.0.0.1:" + server.getLocalPort(),null,1_048_577);
        }
    }
}
