/* ANONET • Copyright (c) 2026 Ramjee Prasad. See LICENSE. */
package com.anonet.anonetclient.transfer;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import java.io.IOException;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;

class DownloadTest {
    @Test void stagedTruncationLeavesNoFiles(@TempDir Path work) throws Exception {
        try (var saved = new Downloads(work,new FileMetadata("paper.pdf",10))) {
            saved.append(new byte[]{0,1});
            assertThrows(IOException.class,saved::finish);
        }
        try (var files = Files.list(work)) { assertEquals(0,files.count()); }
    }

    @Test void rejectUnsafePathsAndLengths() {
        for (var name : new String[]{"../escape","..\\escape","C:\\file","/etc/hosts",".","..","a\nb","AUX.txt","COM1","name.","fake\u202ecod.exe"})
            assertThrows(IllegalArgumentException.class,() -> new FileMetadata(name,0));
        var encoded = new FileMetadata("photo",10).toBytes();
        encoded[encoded.length-1] = 2;
        assertThrows(IllegalArgumentException.class,() -> FileMetadata.fromBytes(encoded));
    }

    @Test void rememberedPeerSurvivesRestart(@TempDir Path work) {
        var first = new KnownPeersStore(work);
        first.addPeer("1".repeat(64));
        assertTrue(new KnownPeersStore(work).isKnown("1".repeat(64)));
    }
}
