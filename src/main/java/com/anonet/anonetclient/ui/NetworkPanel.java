/* ANONET • Copyright (c) 2026 Ramjee Prasad. See LICENSE. */
package com.anonet.anonetclient.ui;

import com.anonet.anonetclient.logging.AppEvent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import static com.anonet.anonetclient.ui.Ui.*;

final class NetworkPanel extends VBox {
    private final Label network = note("");
    private final AnonetApplication app;
    private final VBox relays = stack(0);

    NetworkPanel(AnonetApplication app) {
        super(18);
        this.app = app;
        var endpoint = field("Host and DHT port");
        var connect = button("Add peer","",() -> {});
        var status = note("");
        status.managedProperty().bind(status.textProperty().isNotEmpty());
        connect.setOnAction(e -> {
            String address = endpoint.getText().trim();
            Connections current = app.connections;
            connect.setDisable(true);
            status.setText("Waiting for a reply…");
            async(() -> current.addNode(address),success -> {
                (success ? AppEvent.PEER_ADDED : AppEvent.PEER_UNAVAILABLE).record();
                status.setText(success ? "Peer responded." : "No reply from that address.");
                connect.setDisable(false);
                redraw();
            },err -> {
                AppEvent.PEER_UNAVAILABLE.record();
                status.setText(err);
                connect.setDisable(false);
            });
        });
        getChildren().addAll(
                style(stack(16,row(10,label("Connections","section"),spring(),
                        action("View logs","logs","compact",() -> app.navigate(5))),network,
                        action("Refresh","refresh","compact",this::redraw)),"surface"),
                style(stack(12,row(10,label("Internet relays","section"),spring(),
                        button("Manage relays","compact",() -> app.navigate(3))),relays),"surface"),
                style(stack(12,label("Peer directory","section"),
                        note("Connect to a known directory peer using its host and DHT port."),
                        row(8,grow(endpoint),connect),status),"surface"));
        redraw();
    }

    void redraw() {
        var link = app.connections;
        network.setText(link == null ? "Starting network services…" :
                "Local network    " + link.localStatus() + "\nPeer directory    " + link.directoryStatus());
        relays.getChildren().clear();
        if (link == null) relays.getChildren().add(note("Starting…"));
        else if (link.relayStatuses().isEmpty()) relays.getChildren().add(note("No relays configured. Internet transfers are off."));
        else for (var relay : link.relayStatuses()) {
            var address = grow(label(relay.address(),"mono"));
            address.setTooltip(new Tooltip(relay.address()));
            address.setMinWidth(0);
            var status = label(relay.state(),relay.online() ? "good strong" : "sub");
            status.setMinWidth(USE_PREF_SIZE);
            relays.getChildren().add(style(row(12,address,status),"relay-row"));
        }
    }
}
