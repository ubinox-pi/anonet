/* ANONET • Copyright (c) 2026 Ramjee Prasad. See LICENSE. */
package com.anonet.anonetclient.storage;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import static java.nio.file.StandardOpenOption.*;

/** Publish only completely written files. Never replace a chosen export silently. */
public final class Filesafe {
    private Filesafe() {}

    public static void write(Path file, byte[] bytes, boolean replace) throws IOException {
        Path target = file.toAbsolutePath();
        Path dir = Files.createDirectories(target.getParent());
        Path staging = Files.createTempFile(dir, ".anonet-", ".tmp");
        try {
            try {
                Files.setPosixFilePermissions(staging, PosixFilePermissions.fromString("rw-------"));
            } catch (UnsupportedOperationException ignored) {
                // On Windows the profile inherits the account's access controls.
            }
            try (FileChannel channel = FileChannel.open(staging, WRITE)) {
                ByteBuffer buffer = ByteBuffer.wrap(bytes);
                while (buffer.hasRemaining()) channel.write(buffer);
                channel.force(true);
            }
            if (replace) {
                Files.move(staging, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } else {
                Files.move(staging, target);
            }
        } finally {
            Files.deleteIfExists(staging);
        }
    }
}
