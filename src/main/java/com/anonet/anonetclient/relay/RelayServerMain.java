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

import com.anonet.anonetclient.logging.AnonetLogger;

import java.io.IOException;

public final class RelayServerMain {

    private static final AnonetLogger LOG = AnonetLogger.get(RelayServerMain.class);

    public static void main(String[] args) {
        int port = RelayProtocol.RELAY_PORT;

        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.err.println("Invalid port: " + args[0]);
                System.err.println("Usage: java -cp anonet-client.jar com.anonet.anonetclient.relay.RelayServerMain [port]");
                System.exit(1);
            }
        }

        LOG.info("========================================");
        LOG.info("ANONET PUBLIC RELAY SERVER");
        LOG.info("  Port: %d", port);
        LOG.info("  Protocol: ANONET Relay v%s", RelayProtocol.PROTOCOL_VERSION);
        LOG.info("========================================");

        try (RelayNode relayNode = new RelayNode(port)) {
            relayNode.setStatusCallback(status -> LOG.info("[Relay] %s", status));

            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                LOG.info("Shutdown signal received");
                try {
                    relayNode.close();
                } catch (Exception e) {
                    LOG.error("Error during shutdown: %s", e.getMessage());
                }
                LOG.info("Relay server stopped");
            }));

            try {
                relayNode.start();
                LOG.info("Relay server listening on port %d", relayNode.getActualPort());
                LOG.info("Press Ctrl+C to stop");

                Thread.currentThread().join();
            } catch (Exception e) {
                LOG.error("Relay server failed: %s", e.getMessage());
                System.exit(1);
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
