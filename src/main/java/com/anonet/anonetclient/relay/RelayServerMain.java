/*

Copyright (c) 2026 Ramjee Prasad
Licensed under a custom Non-Commercial, Attribution, Share-Alike License.
See the LICENSE file in the project root for full license information.

Project: anonet-client
Package: com.anonet.anonetclient.relay
Created by: Ashish Kushwaha on 23-03-2026 10:30
File: RelayServerMain.java

This source code is intended for educational and non-commercial purposes only.
Redistribution and use in source and binary forms, with or without modification,
are permitted provided that the following conditions are met:
  - Attribution must be given to the original author.
  - The code must be shared under the same license.
  - Commercial use is strictly prohibited.

*/

package com.anonet.anonetclient.relay;

import com.anonet.anonetclient.identity.IdentityManager;
import com.anonet.anonetclient.identity.LocalIdentity;
import com.anonet.anonetclient.logging.AnonetLogger;
import com.anonet.anonetclient.onion.OnionRelay;
import com.anonet.anonetclient.security.RateLimiter;
import com.anonet.anonetclient.transfer.FileTransferService;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class RelayServerMain {

    private static final AnonetLogger LOG = AnonetLogger.get(RelayServerMain.class);

    public static void main(String[] args) {
        int relayPort = RelayProtocol.RELAY_PORT;

        if (args.length > 0) {
            try {
                relayPort = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.err.println("Invalid port: " + args[0]);
                System.err.println("Usage: java -cp anonet-client.jar com.anonet.anonetclient.relay.RelayServerMain [relay-port]");
                System.exit(1);
            }
        }

        LOG.info("========================================");
        LOG.info("ANONET NODE SERVER (Headless)");
        LOG.info("========================================");

        IdentityManager identityManager = new IdentityManager();
        LocalIdentity identity = identityManager.loadOrCreateIdentity();
        LOG.info("Identity loaded: %s", identity.getFingerprint());

        RelayNode relayNode = new RelayNode(relayPort);
        relayNode.setStatusCallback(status -> LOG.info("[Relay] %s", status));

        OnionRelay onionRelay = new OnionRelay(identity);
        onionRelay.setStatusCallback(status -> LOG.info("[Onion] %s", status));

        Path downloadDir = Paths.get(System.getProperty("user.home"), ".anonet", "downloads");
        downloadDir.toFile().mkdirs();
        FileTransferService transferService = new FileTransferService(identity, downloadDir);
        transferService.setTrustChecker(fingerprint -> true);
        transferService.setReceiverRateLimiter(new RateLimiter(10, 1));

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            LOG.info("Shutdown signal received");
            try { relayNode.close(); } catch (Exception ignored) {}
            try { onionRelay.close(); } catch (Exception ignored) {}
            transferService.shutdown();
            LOG.info("All services stopped");
        }));

        try {
            relayNode.start();
            LOG.info("Relay server started on port %d", relayNode.getActualPort());

            onionRelay.start();
            LOG.info("Onion relay started on port %d", OnionRelay.DEFAULT_PORT);

            transferService.startReceiver(
                    progress -> LOG.debug("[Transfer] %.0f%% (%d/%d bytes)",
                            progress.getPercentage(), progress.getBytesTransferred(), progress.getTotalBytes()),
                    file -> LOG.info("[Transfer] File received: %s", file.getName())
            );
            LOG.info("File transfer receiver started");

            LOG.info("========================================");
            LOG.info("ANONET NODE SERVER RUNNING");
            LOG.info("  Identity:  %s", identity.getFingerprint());
            LOG.info("  Relay:     port %d (TCP)", relayNode.getActualPort());
            LOG.info("  Onion:     port %d (TCP)", OnionRelay.DEFAULT_PORT);
            LOG.info("  Transfer:  port %d (TCP)", transferService.getReceiverPort());
            LOG.info("  Downloads: %s", downloadDir);
            LOG.info("  Protocol:  ANONET Relay v%s", RelayProtocol.PROTOCOL_VERSION);
            LOG.info("========================================");
            LOG.info("Press Ctrl+C to stop");

            Thread.currentThread().join();
        } catch (Exception e) {
            LOG.error("Server failed: %s", e.getMessage());
            System.exit(1);
        }
    }
}