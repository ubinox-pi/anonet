/* ANONET • Copyright (c) 2026 Ramjee Prasad. See LICENSE. */
package com.anonet.anonetclient.transfer;

import com.anonet.anonetclient.logging.AppEvent;
import java.io.*;
import java.nio.file.*;

/** A partial download never uses the final name. */
public final class Downloads implements AutoCloseable {
    private final Path partial;
    private final Path directory;
    private final FileMetadata metadata;
    private final OutputStream out;
    private long written;

    public Downloads(Path dir, FileMetadata metadata) throws IOException {
        directory = Files.createDirectories(dir).toRealPath();
        this.metadata = metadata;
        if (Files.getFileStore(directory).getUsableSpace() < metadata.getFileSize())
            throw new TransferProblem(AppEvent.NO_SPACE, "Insufficient free space in download folder");
        partial = Files.createTempFile(directory, ".anonet-", ".part");
        try {
            out = new BufferedOutputStream(Files.newOutputStream(partial));
        } catch (IOException e) {
            Files.deleteIfExists(partial);
            throw e;
        }
    }

    public void append(byte[] data) throws IOException {
        if (written + data.length > metadata.getFileSize()) throw new IOException("File exceeds offer");
        out.write(data);
        written += data.length;
    }

    public Path finish() throws IOException {
        if (written != metadata.getFileSize()) throw new IOException("Incomplete file");
        out.close();
        String name = metadata.getFileName();
        int dot = name.lastIndexOf('.');
        if (dot <= 0) dot = name.length();
        for (int i = 0; i < 10000; i++) {
            String candidate = i == 0 ? name : name.substring(0, dot) + " (" + i + ")" + name.substring(dot);
            Path path = directory.resolve(candidate);
            try {
                // An atomic hard-link creation cannot clobber a concurrent receive.
                Files.createLink(path, partial);
                return path;
            } catch (FileAlreadyExistsException collision) {
                continue;
            } catch (UnsupportedOperationException | IOException noLinks) {
                try (var in = Files.newInputStream(partial)) {
                    // CREATE_NEW also protects other processes on filesystems without hard links.
                    var sink = Files.newOutputStream(path, StandardOpenOption.CREATE_NEW);
                    try (sink) {
                        in.transferTo(sink);
                    } catch (IOException ex) {
                        Files.deleteIfExists(path);
                        throw ex;
                    }
                    return path;
                } catch (FileAlreadyExistsException collision) {
                    continue;
                }
            }
        }
        throw new IOException("Too many downloads with that name");
    }

    @Override public void close() throws IOException {
        try { out.close(); } finally { Files.deleteIfExists(partial); }
    }
}
