/* ANONET • Copyright (c) 2026 Ramjee Prasad. See LICENSE. */
package com.anonet.anonetclient.relay;

import com.anonet.anonetclient.identity.*;
import com.anonet.anonetclient.transfer.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

@Timeout(20)
class RelayFlowTest {
    @TempDir Path work;
    private final Map<RelayDialer.Endpoint,RelayHub> hubs = new ConcurrentHashMap<>();
    private final LocalIdentity user = identity();
    private final LocalIdentity friend = identity();

    static LocalIdentity identity() {
        return DeterministicIdentity.deriveFromSeedPhrase(SeedPhrase.generate());
    }

    // Byte streams with deliberately fragmented reads. The production dialer,
    // directory, bridge and file protocols all run unchanged above the socket.
    private static final class Pipe extends Socket {
        final BlockingQueue<byte[]> inbox = new LinkedBlockingQueue<>();
        final Pipe other;
        volatile boolean closed;
        Pipe() { other = new Pipe(this); }
        Pipe(Pipe other) { this.other = other; }
        final InputStream input = new InputStream() {
            byte[] current;
            int offset;
            public int read() throws IOException {
                byte[] one = new byte[1];
                return read(one) < 0 ? -1 : one[0] & 255;
            }
            public int read(byte[] data, int start, int len) throws IOException {
                if (len == 0) return 0;
                if (current != null && current.length == 0) return -1;
                if (current == null || offset == current.length) {
                    try { current = inbox.poll(5, TimeUnit.SECONDS); }
                    catch (InterruptedException e) { throw new InterruptedIOException(); }
                    if (current == null) throw new SocketTimeoutException("Stalled test stream");
                    if (current.length == 0) return -1;
                    offset = 0;
                }
                int n = Math.min(4093, Math.min(len,current.length-offset));
                System.arraycopy(current,offset,data,start,n);
                offset += n;
                return n;
            }
        };
        final OutputStream output = new OutputStream() {
            public void write(int b) throws IOException { write(new byte[]{(byte)b}); }
            public void write(byte[] data, int start, int len) throws IOException {
                if (closed || other.closed) throw new EOFException();
                if (len != 0) other.inbox.add(Arrays.copyOfRange(data,start,start+len));
            }
        };
        public InputStream getInputStream() { return input; }
        public OutputStream getOutputStream() { return output; }
        public void setSoTimeout(int timeout) {}
        public void setTcpNoDelay(boolean on) {}
        public boolean isClosed() { return closed; }
        public void close() {
            closed = true;
            inbox.add(new byte[0]);
            other.inbox.add(new byte[0]);
        }
    }

    private Socket open(RelayDialer.Endpoint endpoint) {
        var hub = hubs.computeIfAbsent(endpoint, ignored -> new RelayHub());
        var pipe = new Pipe();
        Thread.startVirtualThread(() -> {
            try (var server = pipe.other) { hub.handle(server); }
            catch (Exception e) { if (!pipe.isClosed()) throw new AssertionError(e); }
        });
        return pipe;
    }

    static void deliver(Path work, LocalIdentity user, LocalIdentity friend, String address,
                        RelayDialer.Connector factory, int size) throws Exception {
        var dest = Files.createDirectories(work.resolve("received"));
        byte[] payload = new byte[size];
        new Random(size).nextBytes(payload);
        Path file = Files.write(work.resolve("résumé.pdf"),payload);
        Path original = Files.writeString(dest.resolve("résumé.pdf"),"original");
        String handle = AnonetId.fromLocalIdentity(friend, "Friend").getFullUsername();
        String source = AnonetId.fromLocalIdentity(user, "Sender").getFullUsername();
        try (var listener = factory == null ? new RelayDialer(friend,handle,address) : new RelayDialer(friend,handle,address,factory);
             var sender = factory == null ? new RelayDialer(user,source,address) : new RelayDialer(user,source,address,factory)) {
            var online = new CountDownLatch(1);
            var saved = new CompletableFuture<Path>();
            listener.start(socket -> Thread.startVirtualThread(() -> {
                try (socket) {
                    saved.complete(LanFileReceiver.receive(socket,friend,(id, metadata) -> {
                        assertEquals(user.getFingerprint(), id);
                        assertEquals(size,metadata.getFileSize());
                        return dest;
                    }, n -> {}));
                } catch (Throwable error) { saved.completeExceptionally(error); }
            }), state -> { if ("Online".equals(state)) online.countDown(); });
            assertTrue(online.await(5,TimeUnit.SECONDS),"Listener failed to register");
            assertEquals(friend.getFingerprint(),sender.lookup(handle).orElseThrow().getFingerprint());
            assertTrue(sender.lookup("nobody#12345678").isEmpty());
            try (var socket = sender.connect(friend.getFingerprint())) {
                LanFileSender.send(socket,user,friend.getFingerprint(),file,n -> {});
            }
            assertEquals("original",Files.readString(original));
            assertArrayEquals(payload,Files.readAllBytes(saved.get(5,TimeUnit.SECONDS)));
            try (var files = Files.list(dest)) { assertEquals(2,files.count()); }
        }
    }

    @Test void pairedTransfersCannotCrossStreams() throws Exception {
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var first = pool.submit(() -> {
                deliver(work.resolve("one"),user,friend,"relay.test",this::open,131073);
                return null;
            });
            deliver(work.resolve("two"),user,identity(),"relay.test",this::open,1025);
            first.get();
        }
    }

    private static String handle(LocalIdentity id) {
        return AnonetId.fromLocalIdentity(id,"Peer").getFullUsername();
    }

    static void multiDelivery(Path work, RelayDialer.Connector open, List<String> sending, List<String> receiving,
                              String pinned, String expected) throws Exception {
        var user = identity();
        var friend = identity();
        var done = new CompletableFuture<FileTransferService.Job>();
        var received = new CompletableFuture<FileTransferService.Job>();
        Path destination = Files.createDirectories(work.resolve("incoming"));
        byte[] content = new byte[131073];
        new Random(9).nextBytes(content);
        Path file = Files.write(work.resolve("upload.bin"),content);
        try (var sender = new RelayPool(user,handle(user),sending,open);
             var receiver = new RelayPool(friend,handle(friend),receiving,open);
             var outgoing = new FileTransferService(user,2,work.resolve("from"),job -> {
                 if (!job.active()) done.complete(job);
             }, job -> null);
             var incoming = new FileTransferService(friend,2,work.resolve("to"),job -> {
                 if (!job.active()) received.complete(job);
             }, job -> destination)) {
            var ready = new CountDownLatch(sending.size()+receiving.size());
            sender.start((address,socket) -> outgoing.incoming(socket,FileTransferService.Route.INTERNET,address),ready::countDown);
            receiver.start((address,socket) -> incoming.incoming(socket,FileTransferService.Route.INTERNET,address),ready::countDown);
            assertTrue(ready.await(8,TimeUnit.SECONDS));
            assertTrue(receiver.statuses().stream().allMatch(RelayPool.Status::online));
            assertEquals(friend.getFingerprint(),sender.lookup(handle(friend)).orElseThrow().getFingerprint());
            assertEquals(user.getFingerprint(),receiver.lookup(user.getFingerprint()).orElseThrow().getFingerprint());
            outgoing.sendViaRelay(sender,pinned,friend.getFingerprint(),file);
            var sent = done.get(8,TimeUnit.SECONDS);
            assertEquals(FileTransferService.State.COMPLETE,sent.state,sent.error);
            assertEquals(expected,sent.relay);
            assertEquals(pinned,sent.pinnedRelay);
            var saved = received.get(5,TimeUnit.SECONDS);
            assertEquals(FileTransferService.State.COMPLETE,saved.state,saved.error);
            assertEquals(expected,saved.relay);
            assertArrayEquals(content,Files.readAllBytes(saved.file));
            try (var files = Files.list(destination)) { assertEquals(1,files.count()); }
        }
    }

    @Test void onlySecondRelayShared() throws Exception {
        multiDelivery(work,this::open,List.of("a.test","b.test"),List.of("c.test","b.test"),null,"b.test:443");
    }

    @Test void automaticRespectsOrderWhenBothServersMatch() throws Exception {
        multiDelivery(work,this::open,List.of("b.test","a.test"),List.of("a.test","b.test"),null,"b.test:443");
    }

    @Test void manualOverridesOrder() throws Exception {
        multiDelivery(work,this::open,List.of("a.test","b.test"),List.of("a.test","b.test"),"b.test:443","b.test:443");
    }

    @Test void brokenRelayDoesNotBlockHealthyServer() throws Exception {
        multiDelivery(work,endpoint -> {
            if (endpoint.host().equals("down.test")) throw new UnknownHostException();
            return open(endpoint);
        },List.of("down.test","b.test"),List.of("b.test"),null,"b.test:443");
    }

    @Test void pinnedRelayNeverFallsBackAndDisjointListsFail() throws Exception {
        try (var sender = new RelayPool(user,handle(user),List.of("a.test","b.test"),this::open);
             var other = new RelayPool(user,handle(user),List.of("c.test"),this::open);
             var receiver = new RelayPool(friend,handle(friend),List.of("b.test"),this::open)) {
            var ready = new CountDownLatch(1);
            var matched = new CompletableFuture<Socket>();
            receiver.start((address,socket) -> matched.complete(socket),ready::countDown);
            assertTrue(ready.await(5,TimeUnit.SECONDS));
            assertThrows(IOException.class,() -> sender.connect(friend.getFingerprint(),"a.test:443"));
            assertThrows(IOException.class,() -> sender.connect(friend.getFingerprint(),"removed.test:443"));
            assertTrue(other.lookup(handle(friend)).isEmpty());
            assertThrows(IOException.class,() -> other.connect(friend.getFingerprint(),null));
            assertFalse(matched.isDone());
        }
    }

    @Test void emptyConfigurationOpensNothing() throws Exception {
        try (var pool = new RelayPool(user,handle(user),List.of(),ep -> { throw new AssertionError(); })) {
            pool.start((address,socket) -> fail(),() -> fail());
            assertTrue(pool.lookup(handle(friend)).isEmpty());
            assertTrue(pool.statuses().isEmpty());
            assertThrows(IOException.class,() -> pool.connect(friend.getFingerprint(),null));
        }
    }

    @Test void closeDisconnectsAllDistinctListeners() throws Exception {
        var active = new ConcurrentLinkedQueue<Socket>();
        var changed = new CountDownLatch(2);
        var pool = new RelayPool(user,handle(user),List.of("a.test","tls://A.test:443","b.test"),endpoint -> {
            var socket = open(endpoint);
            active.add(socket);
            return socket;
        });
        try (pool) {
            pool.start((address,socket) -> fail(),changed::countDown);
            assertTrue(changed.await(5,TimeUnit.SECONDS));
            assertEquals(2,pool.statuses().size());
            assertEquals(2,active.size());
        }
        assertTrue(active.stream().allMatch(Socket::isClosed));
        assertThrows(IOException.class,() -> pool.connect(friend.getFingerprint(),null));
    }

    @Test void emptyFile() throws Exception { deliver(work,user,friend,"relay.test",this::open,0); }

    @Test void tlsRequiredOutsideLoopback() {
        assertThrows(IllegalArgumentException.class,() -> RelayDialer.Endpoint.parse("tcp://relay.example.org:80"));
        assertThrows(IllegalArgumentException.class,() -> RelayDialer.Endpoint.parse("tls://name@example.org"));
        assertTrue(RelayDialer.Endpoint.parse("relay.example.org").tls());
        assertEquals(443,RelayDialer.Endpoint.parse("relay.example.org").port());
    }

    @Test void offlineRecipientFailsBeforeOffer() {
        try (var sender = new RelayDialer(user,"sender","relay.test",this::open)) {
            assertThrows(IOException.class,() -> sender.connect(friend.getFingerprint()));
        }
    }

    @Test void brokenCompletionDoesNotPublishAFile() throws Exception {
        var pipe = new Pipe();
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var job = pool.submit(() -> {
                try (var socket = pipe.other) {
                    assertThrows(IOException.class, () ->
                            LanFileReceiver.receive(socket,friend,(id,file) -> work,ignored -> {}));
                }
            });
            try (var channel = HandshakeHelper.performSenderHandshake(pipe,user).channel()) {
                channel.sendMessage(TransferProtocol.MSG_FILE_METADATA,new FileMetadata("bad",4).toBytes());
                assertEquals(TransferProtocol.MSG_ACCEPT,channel.receiveMessage().getMessageType());
                channel.sendMessage(TransferProtocol.MSG_FILE_CHUNK,new FileChunk(0,new byte[4]).toBytes());
                channel.sendMessage(TransferProtocol.MSG_TRANSFER_COMPLETE,new byte[32]);
                assertThrows(EOFException.class,channel::receiveMessage);
            }
            job.get();
        }
        try (var files = Files.list(work)) { assertEquals(0,files.count()); }
    }

    @Test void declineCreatesNothing() throws Exception { rejected(false); }
    @Test void wrongRecipientNeverSeesMetadata() throws Exception { rejected(true); }

    private void rejected(boolean wrongPeer) throws Exception {
        var file = Files.writeString(work.resolve("private.txt"),"payload");
        var pipe = new Pipe();
        var offered = new CompletableFuture<Boolean>();
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var receiving = pool.submit(() -> {
                try (var client = pipe.other) {
                    assertThrows(IOException.class, () -> LanFileReceiver.receive(client,friend,(id,offer) -> {
                        offered.complete(true);
                        return null;
                    }, n -> fail("Unexpected download")));
                }
            });
            try (pipe) {
                assertThrows(IOException.class, () -> LanFileSender.send(pipe,user,
                        (wrongPeer ? user : friend).getFingerprint(),file,n -> fail("Unexpected upload")));
            }
            receiving.get();
        }
        assertEquals(!wrongPeer,offered.isDone());
        try (var paths = Files.list(work)) { assertEquals(List.of(file),paths.toList()); }
    }
}
