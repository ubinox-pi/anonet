/*
 * Copyright (c) 2026 Ramjee Prasad
 * Licensed under a custom Non-Commercial, Attribution, Share-Alike License.
 * See the LICENSE file in the project root for full license information.
 *
 * Project: anonet-client
 * Package: com.anonet.anonetclient.publicnet
 * Created by: Ashish Kushwaha on 03-02-2026 10:45
 * File: PublicFileReceiver.java
 *
 * This source code is intended for educational and non-commercial purposes only.
 * Redistribution and use in source and binary forms, with or without modification,
 * are permitted provided that the following conditions are met:
 *   - Attribution must be given to the original author.
 *   - The code must be shared under the same license.
 *   - Commercial use is strictly prohibited.
 *
 */

package com.anonet.anonetclient.publicnet;

import com.anonet.anonetclient.identity.LocalIdentity;
import com.anonet.anonetclient.transfer.*;
import java.io.*;
import java.nio.file.Path;
import java.util.function.*;

public final class PublicFileReceiver {
    private final LocalIdentity identity;
    private final UdpChannel channel;
    private final Path directory;
    private Consumer<TransferProgress> progress;
    private Consumer<String> status = ignored -> {};
    private Consumer<Path> completion = ignored -> {};
    private BiPredicate<String,FileMetadata> consent = (sender, offer) -> false;

    public PublicFileReceiver(LocalIdentity identity, UdpChannel channel, Path directory) {
        this.identity = identity;
        this.channel = channel;
        this.directory = directory;
    }
    public void setApproval(BiPredicate<String,FileMetadata> value) { consent = value; }
    public void setProgressCallback(Consumer<TransferProgress> value) { progress = value; }
    public void setStatusCallback(Consumer<String> value) { status = value; }
    public void setCompletionCallback(Consumer<Path> value) { completion = value; }

    public Path receiveFile() throws IOException, InterruptedException {
        long[] size = new long[1];
        try {
            Path file = LanFileReceiver.receive(new DatagramStream(channel),identity,(sender,offer) -> {
                size[0] = offer.getFileSize();
                return consent.test(sender,offer) ? directory : null;
            },bytes -> DatagramStream.progress(progress,bytes,size[0]));
            completion.accept(file);
            return file;
        } catch (InterruptedException e) { throw e; }
        catch (Exception e) { throw new IOException("Receive failed",e); }
    }

    public void startListening() {
        Thread.startVirtualThread(() -> {
            try { while (channel.isConnected()) receiveFile(); }
            catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            catch (IOException e) { status.accept("Receive stopped"); }
        });
    }
}
