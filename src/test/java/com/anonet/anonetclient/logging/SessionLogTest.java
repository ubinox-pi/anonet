/* ANONET • Copyright (c) 2026 Ramjee Prasad. See LICENSE. */
package com.anonet.anonetclient.logging;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.List;
import java.util.concurrent.Executors;
import static org.junit.jupiter.api.Assertions.*;

class SessionLogTest {
    @Test void onlyReviewedMessagesReachSearchCopyAndExport(@TempDir Path work) throws Exception {
        var store = new LogStorage();
        var internal = new LogEntry(LogLevel.ERROR,"Private","/home/alice/budget.pdf 192.0.2.1 Alice#12345678");
        var approved = AppEvent.REQUEST_LOCAL.entry();
        store.add(internal);
        store.add(approved);
        assertEquals(List.of(approved),store.sessionEvents());
        assertTrue(LogStorage.matchEvents(store.getAll(),null,"alice").isEmpty());
        var output = work.resolve("events.txt");
        var exporter = new LogExporter();
        exporter.exportToFile(store.getAll(),output);
        assertEquals(approved.format(),Files.readString(output));
        assertEquals(approved.format(),exporter.exportToString(store.getAll()));
    }

    @Test void newestFirstWithExactLevelAndSearch() {
        var store = new LogStorage();
        var success = AppEvent.RELAY_READY.entry();
        var warning = AppEvent.RELAY_RETRY.entry();
        var failure = AppEvent.RELAY_TLS.entry();
        store.add(success);
        store.add(warning);
        store.add(failure);
        var rows = store.sessionEvents();
        assertEquals(List.of(failure,warning,success),rows);
        assertEquals(List.of(warning),LogStorage.matchEvents(rows,LogLevel.WARN," ReLaY "));
        assertEquals(List.of(failure),LogStorage.matchEvents(rows,null,"CERTIFICATE"));
        assertEquals(List.of(success),LogStorage.matchEvents(rows,LogLevel.INFO,""));
    }

    @Test void pausedViewIsStableAcrossWrapAndClear() {
        var store = new LogStorage(2);
        store.add(AppEvent.LISTENING.entry());
        var frozen = store.sessionEvents();
        store.add(AppEvent.RELAY_RETRY.entry());
        store.add(AppEvent.RELAY_READY.entry());
        assertEquals(2,store.sessionEvents().size());
        assertFalse(store.sessionEvents().contains(frozen.getFirst()));
        long version = store.revision();
        store.clear();
        assertTrue(store.sessionEvents().isEmpty());
        assertTrue(store.revision() > version);
        assertEquals(1,frozen.size());
    }

    @Test void concurrentWritersStayWithinBound() {
        var store = new LogStorage(100);
        try (var writers = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i=0; i<8; i++) writers.submit(() -> {
                for (int j=0; j<500; j++) store.add(AppEvent.NEARBY_CHANGED.entry());
            });
        }
        assertEquals(4000,store.revision());
        assertEquals(100,store.sessionEvents().size());
    }
}
