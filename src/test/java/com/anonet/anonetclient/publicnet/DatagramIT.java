/* ANONET • Copyright (c) 2026 Ramjee Prasad. See LICENSE. */
package com.anonet.anonetclient.publicnet;

import com.anonet.anonetclient.identity.*;
import java.net.*;
import java.nio.file.*;
import java.util.Random;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class DatagramIT {
    @Test @Timeout(35) void multiFragmentReceive(@TempDir Path work) throws Exception {
        var host = InetAddress.getByName("127.0.0.1");
        try (var left = new DatagramSocket(0,host);
             var right = new DatagramSocket(0,host);
             var sender = new UdpChannel(left,new InetSocketAddress(host,right.getLocalPort()));
             var receiver = new UdpChannel(right,new InetSocketAddress(host,left.getLocalPort()))) {
            exchange(work,sender,receiver);
        }
    }

    static void exchange(Path work,UdpChannel sender,UdpChannel receiver) throws Exception {
        var one = DeterministicIdentity.deriveFromSeedPhrase(SeedPhrase.generate());
        var two = DeterministicIdentity.deriveFromSeedPhrase(SeedPhrase.generate());
        try (var tasks = Executors.newVirtualThreadPerTaskExecutor()) {
            var accepted = tasks.submit(receiver::accept);
            assertTrue(sender.connect());
            assertTrue(accepted.get());
            var outgoing = new PublicFileSender(one,sender);
            outgoing.setExpectedFingerprint(two.getFingerprint());
            var incoming = new PublicFileReceiver(two,receiver,work.resolve("download"));
            incoming.setApproval((peer,offer) -> peer.equals(one.getFingerprint()));
            for (int size : new int[]{0,1024,1025,65536,65537}) {
                var data = new byte[size];
                new Random(size).nextBytes(data);
                var path = Files.write(work.resolve(size + ".dat"),data);
                var result = tasks.submit(incoming::receiveFile);
                assertTrue(outgoing.sendFile(path));
                assertArrayEquals(data,Files.readAllBytes(result.get(5,TimeUnit.SECONDS)));
            }
        }
    }
}
