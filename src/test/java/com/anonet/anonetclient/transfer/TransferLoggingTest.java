/* ANONET • Copyright (c) 2026 Ramjee Prasad. See LICENSE. */
package com.anonet.anonetclient.transfer;

import com.anonet.anonetclient.logging.*;
import com.anonet.anonetclient.identity.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class TransferLoggingTest {
    @Test void sensitiveErrorsAreMappedWithoutIncludingText() {
        assertEquals(AppEvent.SEND_FAILED,FileTransferService.failureEvent(false,new IOException("/home/test/private.txt")));
        assertEquals(AppEvent.RECEIVE_FAILED,FileTransferService.failureEvent(true,new IOException()));
        assertEquals(AppEvent.TIMEOUT,FileTransferService.failureEvent(true,new TimeoutException()));
        assertEquals(AppEvent.WRONG_PEER,FileTransferService.failureEvent(false,
                new TransferProblem(AppEvent.WRONG_PEER,"contact ID")));
    }

    @Test @Timeout(6) void failedSendEmitsRealSessionEvents(@TempDir Path work) throws Exception {
        var me = DeterministicIdentity.deriveFromSeedPhrase(SeedPhrase.generate());
        var complete = new CountDownLatch(1);
        var store = AnonetLogger.getStorage();
        store.clear();
        try (var service = new FileTransferService(me,2,work,job -> {
            if (!job.active()) complete.countDown();
        },job -> null)) {
            service.send(FileTransferService.Route.INTERNET,() -> {
                throw new java.net.SocketTimeoutException("private.example.org");
            }, "a".repeat(64),Files.writeString(work.resolve("private.pdf"),"demo"));
            assertTrue(complete.await(3,TimeUnit.SECONDS));
            var entries = store.sessionEvents();
            assertEquals(2,entries.size());
            assertEquals(LogLevel.WARN,entries.getFirst().getLevel());
            assertEquals(LogLevel.INFO,entries.getLast().getLevel());
            assertFalse(new LogExporter().exportToString(entries).contains("private"));
        } finally { store.clear(); }
    }
}
