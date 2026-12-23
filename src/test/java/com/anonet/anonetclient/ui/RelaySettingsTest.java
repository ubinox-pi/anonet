/* ANONET • Copyright (c) 2026 Ramjee Prasad. See LICENSE. */
package com.anonet.anonetclient.ui;

import java.nio.file.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class RelaySettingsTest {
    @TempDir Path work;

    private AppSettings open() {
        var prefs = new AppSettings(work);
        prefs.load();
        return prefs;
    }

    @Test void migrationPreservesOrderAndClearingStaysOff() throws Exception {
        Path file = work.resolve("settings.json");
        Files.writeString(file,"{\"internetRelay\":\"tls://ONE.test\",\"theme\":\"Dark\"}");
        var prefs = open();
        assertEquals(List.of("one.test:443"),prefs.getRelays());
        var staged = prefs.copy();
        staged.setRelays(List.of("two.test:51822","one.test","tls://oNe.test:443","tcp://[::1]:51822"));
        assertEquals(List.of("one.test:443"),prefs.getRelays());
        staged.save();
        assertEquals("Dark",open().getTheme());
        assertEquals(List.of("two.test:51822","one.test:443","tcp://[::1]:51822"),open().getRelays());
        assertFalse(Files.readString(file).contains("\"internetRelay\""));
        staged.setRelays(List.of());
        staged.save();
        assertTrue(open().getRelays().isEmpty());
    }

    @Test void invalidBatchCannotReplaceWorkingPreferences() {
        var prefs = open();
        prefs.setRelays(List.of("working.test"));
        for (var bad : List.of("broken:","https://wrong.test","tcp://remote.test:80","tls://user@host.test",
                "wrong.test/path","bad address","bad:65536","bad:0","")) {
            assertThrows(IllegalArgumentException.class,() -> prefs.setRelays(List.of("new.test",bad)),bad);
            assertEquals(List.of("working.test:443"),prefs.getRelays());
        }
    }
}
