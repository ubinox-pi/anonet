/*
 * Copyright (c) 2026 Ramjee Prasad
 * Licensed under a custom Non-Commercial, Attribution, Share-Alike License.
 * See the LICENSE file in the project root for full license information.
 *
 * Project: anonet-client
 * Package: com.anonet.anonetclient.transfer
 * Created by: Ashish Kushwaha on 19-01-2026 22:30
 * File: LanFileSender.java
 *
 * This source code is intended for educational and non-commercial purposes only.
 * Redistribution and use in source and binary forms, with or without modification,
 * are permitted provided that the following conditions are met:
 *   - Attribution must be given to the original author.
 *   - The code must be shared under the same license.
 *   - Commercial use is strictly prohibited.
 *
 */

package com.anonet.anonetclient.transfer;

import com.anonet.anonetclient.logging.AppEvent;
import com.anonet.anonetclient.identity.*;
import java.io.*;
import java.net.Socket;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.function.LongConsumer;
import static com.anonet.anonetclient.transfer.TransferProtocol.*;

/** The direct and relayed transports both supply a connected byte stream. */
public final class LanFileSender {
    private LanFileSender() {}

    public static void send(Socket socket, LocalIdentity me, String expectedPeer, Path file, LongConsumer progress)
            throws Exception {
        if (!Files.isRegularFile(file)) throw new IOException("Select a regular file");
        String pinned = AnonetId.normalize(expectedPeer);
        var metadata = new FileMetadata(file.getFileName().toString(), Files.size(file));
        var auth = HandshakeHelper.performSenderHandshake(socket, me);
        try (var channel = auth.channel()) {
            if (!pinned.equals(auth.peerFingerprint())) throw new TransferProblem(AppEvent.WRONG_PEER, "Recipient identity changed. Verify their ID.");
            channel.sendMessage(MSG_FILE_METADATA, metadata.toBytes());
            if (channel.receiveMessage().getMessageType() != MSG_ACCEPT)
                throw new TransferProblem(AppEvent.UNAVAILABLE, "The recipient declined or is unavailable");
            var hash = MessageDigest.getInstance("SHA-256");
            long sent = 0;
            try (var input = new BufferedInputStream(Files.newInputStream(file))) {
                for (int i = 0; i < metadata.getTotalChunks(); i++) {
                    int count = (int) Math.min(CHUNK_SIZE, metadata.getFileSize() - sent);
                    byte[] bytes = input.readNBytes(count);
                    if (bytes.length != count) throw new IOException("Source file changed");
                    hash.update(bytes);
                    channel.sendMessage(MSG_FILE_CHUNK, new FileChunk(i, bytes).toBytes());
                    sent += count;
                    progress.accept(sent);
                }
                if (input.read() != -1) throw new IOException("Source file changed");
            }
            byte[] digest = hash.digest();
            channel.sendMessage(MSG_TRANSFER_COMPLETE, digest);
            var receipt = channel.receiveMessage();
            if (receipt.getMessageType() != MSG_TRANSFER_ACK || !MessageDigest.isEqual(receipt.getPayload(), digest))
                throw new TransferProblem(AppEvent.NO_RECEIPT, "The recipient did not confirm delivery");
        }
    }
}
