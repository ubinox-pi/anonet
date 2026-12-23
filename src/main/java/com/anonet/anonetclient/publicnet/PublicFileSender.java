/*
 * Copyright (c) 2026 Ramjee Prasad
 * Licensed under a custom Non-Commercial, Attribution, Share-Alike License.
 * See the LICENSE file in the project root for full license information.
 *
 * Project: anonet-client
 * Package: com.anonet.anonetclient.publicnet
 * Created by: Ashish Kushwaha on 03-02-2026 10:30
 * File: PublicFileSender.java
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
import java.nio.file.*;
import java.util.function.Consumer;

public final class PublicFileSender {
    private final LocalIdentity identity;
    private final UdpChannel channel;
    private String expected;
    private Consumer<TransferProgress> progress;
    private Consumer<String> status = ignored -> {};

    public PublicFileSender(LocalIdentity identity, UdpChannel channel) {
        this.identity = identity;
        this.channel = channel;
    }
    public void setExpectedFingerprint(String fingerprint) { expected = fingerprint; }
    public void setProgressCallback(Consumer<TransferProgress> value) { progress = value; }
    public void setStatusCallback(Consumer<String> value) { status = value; }

    public boolean sendFile(Path file) throws IOException {
        if (expected == null) throw new IOException("Set the expected recipient fingerprint first");
        long size = Files.size(file);
        try {
            status.accept("Verifying recipient");
            LanFileSender.send(new DatagramStream(channel),identity,expected,file,
                    bytes -> DatagramStream.progress(progress,bytes,size));
            status.accept("Delivery confirmed");
            return true;
        } catch (Exception e) {
            throw new IOException("Delivery failed",e);
        }
    }
}
