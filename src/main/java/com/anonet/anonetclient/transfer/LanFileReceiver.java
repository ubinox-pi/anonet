/*
 * Copyright (c) 2026 Ramjee Prasad
 * Licensed under a custom Non-Commercial, Attribution, Share-Alike License.
 * See the LICENSE file in the project root for full license information.
 *
 * Project: anonet-client
 * Package: com.anonet.anonetclient.transfer
 * Created by: Ashish Kushwaha on 19-01-2026 22:30
 * File: LanFileReceiver.java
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
import com.anonet.anonetclient.identity.LocalIdentity;
import java.io.*;
import java.net.Socket;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.function.LongConsumer;
import static com.anonet.anonetclient.transfer.TransferProtocol.*;

public final class LanFileReceiver {
    private LanFileReceiver() {}

    @FunctionalInterface public interface Decision {
        Path destination(String sender, FileMetadata offer) throws Exception;
    }

    public static Path receive(Socket socket, LocalIdentity me, Decision approval, LongConsumer progress)
            throws Exception {
        var auth = HandshakeHelper.performReceiverHandshake(socket, me);
        try (var channel = auth.channel()) {
            var first = channel.receiveMessage();
            if (first.getMessageType() != MSG_FILE_METADATA) throw new IOException("Expected an offer");
            var metadata = FileMetadata.fromBytes(first.getPayload());
            Path dir = approval.destination(auth.peerFingerprint(), metadata);
            if (dir == null) {
                channel.sendMessage(MSG_ERROR, new byte[0]);
                throw new TransferProblem(AppEvent.DECLINED, "Declined");
            }
            try (var save = new Downloads(dir, metadata)) {
                channel.sendMessage(MSG_ACCEPT, new byte[0]);
                var hash = MessageDigest.getInstance("SHA-256");
                long received = 0;
                for (int i = 0; i < metadata.getTotalChunks(); i++) {
                    var packet = channel.receiveMessage();
                    if (packet.getMessageType() != MSG_FILE_CHUNK) throw new TransferProblem(AppEvent.INVALID_FILE, "Missing chunk");
                    var chunk = FileChunk.fromBytes(packet.getPayload());
                    if (chunk.getChunkIndex() != i ||
                            chunk.getDataLength() != Math.min(CHUNK_SIZE, metadata.getFileSize() - received))
                        throw new TransferProblem(AppEvent.INVALID_FILE, "Invalid chunk");
                    byte[] data = chunk.getData();
                    save.append(data);
                    hash.update(data);
                    received += data.length;
                    progress.accept(received);
                }
                var last = channel.receiveMessage();
                byte[] digest = hash.digest();
                if (last.getMessageType() != MSG_TRANSFER_COMPLETE || !MessageDigest.isEqual(last.getPayload(), digest))
                    throw new TransferProblem(AppEvent.INVALID_FILE, "Could not verify the complete file");
                Path saved = save.finish();
                channel.sendMessage(MSG_TRANSFER_ACK, digest);
                return saved;
            }
        }
    }
}
