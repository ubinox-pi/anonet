/* ANONET • Copyright (c) 2026 Ramjee Prasad. See LICENSE. */
package com.anonet.anonetclient.ui;

import com.anonet.anonetclient.relay.RelayDialer;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.*;
import static com.anonet.anonetclient.ui.Ui.*;

/** Edits only the staged list. Live registrations change on Save. */
final class RelayEditor extends VBox {
    private final List<String> addresses;
    private final VBox rows = stack(0);
    private final TextField input = field("relay.example.org:443");
    private final Label error = style(note(""),"error");

    RelayEditor(List<String> current) {
        super(12);
        addresses = new ArrayList<>(current);
        style(this,"surface");
        input.setAccessibleText("Relay address");
        input.setMinWidth(60);
        input.textProperty().addListener((o,old,text) -> error.setText(""));
        error.managedProperty().bind(error.textProperty().isNotEmpty());
        var add = action("Add relay","plus","",() -> {
            try { append(); }
            catch (IllegalArgumentException invalid) { error.setText(invalid.getMessage()); }
            input.requestFocus();
        });
        add.disableProperty().bind(input.textProperty().isEmpty());
        input.setOnAction(event -> add.fire());
        rows.managedProperty().bind(rows.visibleProperty());
        getChildren().addAll(label("Internet relays","section"),
                note("Both devices need one relay in common. Automatic selection tries online relays in the order below."),
                row(10,grow(input),add),error,rows,
                note("Each relay sees your public ID and IP address. Files stay encrypted. Remove all relays to turn off internet transfers."));
        redraw();
    }

    private void append() {
        var additions = new LinkedHashSet<String>();
        for (String item : input.getText().strip().split("[,\\s]+")) {
            if (item.isBlank()) continue;
            String address = RelayDialer.Endpoint.parse(item).address();
            if (addresses.contains(address) || !additions.add(address))
                throw new IllegalArgumentException("That relay is already in the list.");
        }
        if (additions.isEmpty()) throw new IllegalArgumentException("Enter a relay address.");
        addresses.addAll(additions);
        input.clear();
        redraw();
    }

    List<String> values() {
        if (!input.getText().isBlank()) append();
        return List.copyOf(addresses);
    }

    private void redraw() {
        rows.getChildren().clear();
        rows.setVisible(!addresses.isEmpty());
        for (int i = 0; i < addresses.size(); i++) {
            int index = i;
            String address = addresses.get(i);
            Label order = label(String.valueOf(i + 1),"sub strong");
            order.setMinWidth(18);
            var up = button("Move up","plain compact",() -> {
                Collections.swap(addresses,index,index-1);
                redraw();
            });
            up.setAccessibleText("Move " + address + " up");
            up.setVisible(i > 0);
            var remove = button("Remove","plain compact danger",() -> {
                addresses.remove(index);
                error.setText("");
                redraw();
            });
            remove.setAccessibleText("Remove " + address);
            var name = grow(label(address,"mono"));
            name.setMinWidth(0);
            name.setTooltip(new Tooltip(address));
            rows.getChildren().add(style(row(6,order,name,up,remove),"relay-row"));
        }
    }
}
