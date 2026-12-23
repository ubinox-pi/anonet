/*
 * Copyright (c) 2026 Ramjee Prasad
 * Licensed under a custom Non-Commercial, Attribution, Share-Alike License.
 * See the LICENSE file in the project root for full license information.
 *
 * Project: anonet-client
 * Package: com.anonet.anonetclient.ui
 * Created by: Ashish Kushwaha on 10-02-2026 13:00
 * File: AddContactDialog.java
 *
 * This source code is intended for educational and non-commercial purposes only.
 * Redistribution and use in source and binary forms, with or without modification,
 * are permitted provided that the following conditions are met:
 *   - Attribution must be given to the original author.
 *   - The code must be shared under the same license.
 *   - Commercial use is strictly prohibited.
 */

package com.anonet.anonetclient.ui;

import com.anonet.anonetclient.contacts.*;
import com.anonet.anonetclient.identity.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.*;
import static com.anonet.anonetclient.ui.Ui.*;
import static com.anonet.anonetclient.ui.ContactListPanel.Person;

final class AddContactDialog {
    private final AnonetApplication app;
    private final VBox form = stack(14);
    private final TextField input = field("Name#1234ABCD or contact card");
    private final VBox result = stack(10);
    private final Label status = note("");
    private final Stage stage;
    private int request;

    AddContactDialog(AnonetApplication app) {
        this.app = app;
        stage = popup(app.stage,"Add contact",530,439,form);
        var find = button("Find","primary", this::find);
        input.setOnAction(e -> find());
        input.textProperty().addListener((o,v,t) -> {
            request++;
            status.setText("");
            result.getChildren().clear();
        });
        form.getChildren().addAll(note("Paste an Anonet ID or contact card. A card includes the full public key and works offline."),
                row(10,grow(input),find),status,result);
        stage.setOnHidden(e -> request++);
    }
    void show() { stage.show(); input.requestFocus(); }

    private void find() {
        int id = ++request;
        var value = input.getText().trim();
        result.getChildren().clear();
        status.setText("Looking for this person…");
        var connection = app.connections;
        async(() -> {
            if (value.startsWith("anonet:contact:"))
                return Person.of(new ContactExporter().importFromShareableFormat(value));
            var handle = AnonetId.parse(value).getFullUsername();
            if (connection == null) throw new IllegalStateException("Discovery is starting.");
            return Person.of(connection.lookup(handle).orElseThrow(() ->
                    new IllegalArgumentException("No match. Try a full contact card or check that both devices share a relay.")));
        }, person -> {
            if (id != request) return;
            if (app.me.getFingerprint().equals(person.fingerprint())) { status.setText("This is your own ID."); return; }
            status.setText("Check this fingerprint with your contact before saving.");
            var key = style(note(person.fingerprint()),"mono");
            var save = button("Save contact","primary",() -> {
                try {
                    app.contacts.addContact(person.name(),person.handle(),person.fingerprint(),person.key());
                    stage.close();
                    app.refresh();
                } catch (Exception e) {
                    com.anonet.anonetclient.logging.AppEvent.CONTACT_ERROR.record();
                    status.setText(e.getMessage());
                }
            });
            result.getChildren().setAll(label(person.handle(),"section"),key,save);
            save.requestFocus();
        }, error -> { if (id == request) status.setText(error); });
    }
}
