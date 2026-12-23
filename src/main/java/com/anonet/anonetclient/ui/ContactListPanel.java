/*
 * Copyright (c) 2026 Ramjee Prasad
 * Licensed under a custom Non-Commercial, Attribution, Share-Alike License.
 * See the LICENSE file in the project root for full license information.
 *
 * Project: anonet-client
 * Package: com.anonet.anonetclient.ui
 * Created by: Ashish Kushwaha on 10-02-2026 13:00
 * File: ContactListPanel.java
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
import com.anonet.anonetclient.dht.PeerAnnouncement;
import com.anonet.anonetclient.identity.*;
import javafx.geometry.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.*;
import static com.anonet.anonetclient.ui.Ui.*;

final class ContactListPanel extends VBox {
    record Person(String name, String handle, String fingerprint, java.security.PublicKey key) {
        static Person of(Contact c) { return new Person(c.getDisplayName(), c.getUsername(), c.getFingerprint(), c.getPublicKey()); }
        static Person of(PeerAnnouncement card) {
            return new Person(Username.parse(card.getUsername()).displayName(),card.getUsername(),card.getFingerprint(),card.getPublicKey());
        }
    }

    private final AnonetApplication app;
    private final boolean contactsOnly;
    private final VBox list = style(stack(0),"listing");
    private final TextField filter = field("Search by name or ID");
    private final Map<String,String> presence = new HashMap<>();
    private int check;
    private Connections checkedWith;
    private long checkedAt;

    ContactListPanel(AnonetApplication app, boolean contactsOnly) {
        super(14);
        this.app = app;
        this.contactsOnly = contactsOnly;
        var add = action("Add contact","plus","plain compact", () -> new AddContactDialog(app).show());
        var refresh = action("Refresh","refresh","compact",this::refresh);
        if (contactsOnly) {
            getChildren().addAll(row(10,grow(filter),refresh,add));
        } else {
            getChildren().add(row(10,label("Recipients","section"),spring(),add));
        }
        getChildren().add(list);
        filter.textProperty().addListener((o,v,t) -> populate());
        populate();
    }

    private void refresh() {
        if (app.connections == null) return;
        int version = ++check;
        checkedWith = app.connections;
        checkedAt = System.nanoTime();
        presence.clear();
        for (Contact c : app.contacts.getAllContacts()) {
            var fp = c.getFingerprint();
            var connection = app.connections;
            async(() -> connection.presence(fp), found -> {
                if (connection != app.connections || version != check) return;
                presence.put(fp,found);
                populate();
            }, error -> { if (version == check) { presence.remove(fp); populate(); } });
        }
        populate();
    }

    void populate() {
        if (checkedWith != app.connections || (System.nanoTime() - checkedAt) > 30_000_000_000L) presence.clear();
        String term = filter.getText().strip().toLowerCase(Locale.ROOT);
        Map<String,Person> people = new LinkedHashMap<>();
        Set<String> local = new HashSet<>();
        if (app.connections != null) {
            for (var peer : app.connections.nearby()) {
                local.add(peer.getFingerprint());
                if (!contactsOnly) people.put(peer.getFingerprint(), Person.of(peer.getAnnouncement()));
            }
        }
        for (var c : app.contacts.getSortedContacts()) people.put(c.getFingerprint(),Person.of(c));
        list.getChildren().clear();
        for (Person p : people.values()) {
            if (!(p.name+" "+p.handle).toLowerCase(Locale.ROOT).contains(term)) continue;
            if (!list.getChildren().isEmpty()) {
                var rule = style(new Region(),"rule");
                rule.setPrefHeight(1); list.getChildren().add(rule);
            }
            var saved = app.contacts.findByFingerprint(p.fingerprint);
            var name = label((saved.map(Contact::isFavorite).orElse(false) ? "★  " : "") + p.name, "strong");
            String connection = local.contains(p.fingerprint) ? "Nearby" :
                    presence.getOrDefault(p.fingerprint,"Saved");
            var detail = label(p.handle + "   ·   " + connection,"sub");
            detail.setTooltip(new Tooltip(p.handle + "\n" + p.fingerprint));
            var info = grow(stack(3,name,detail));
            info.setMinWidth(40);
            var avatar = label(p.name.substring(0,1).toUpperCase(Locale.ROOT),"avatar");
            avatar.setMinSize(39,39);
            var details = button("Details","plain compact", () -> showDetails(p));
            var send = button("Send","compact",() -> app.chooseRecipient(p));
            send.setAccessibleText("Send file to " + p.name);
            list.getChildren().add(style(row(12,avatar,info,details,send),"list-row"));
        }
        if (list.getChildren().isEmpty()) {
            var empty = stack(6,label(!term.isBlank() ? "No results" : contactsOnly ? "No saved contacts" : "No nearby devices yet","strong"),
                    note(!term.isEmpty() ? "Try another name or ID." : contactsOnly ?
                    "Copy your ID to invite someone, or add their contact card." :
                    "Open Anonet on the same Wi-Fi, or add a contact to send over the internet."));
            empty.setPadding(new Insets(24,6,24,6));
            if (term.isEmpty() && !contactsOnly) empty.getChildren().add(button("Connection settings","plain compact",() -> app.navigate(3)));
            list.getChildren().add(empty);
        }
    }

    void showDetails(Person person) {
        var content = stack(12);
        var dialog = popup(app.stage,"Contact details",535,478,content);
        var saved = app.contacts.findByFingerprint(person.fingerprint);
        var key = note(person.fingerprint);
        key.getStyleClass().add("mono");
        var error = style(note(""),"error");
        var copy = button("Copy card","", () -> {});
        copy.setOnAction(e -> copy(new ContactExporter().exportToShareableFormat(
                new Contact(person.name,person.handle,person.fingerprint,person.key)),copy));
        var toggle = button(saved.isPresent() ? (saved.get().isFavorite() ? "Unstar" : "Star") : "Save contact","primary",() -> {
            try {
                if (saved.isPresent()) app.contacts.setFavorite(saved.get(),!saved.get().isFavorite());
                else app.contacts.addContact(person.name,person.handle,person.fingerprint,person.key);
                dialog.close();
                app.refresh();
            } catch (Exception e) { error.setText(e.getMessage()); }
        });
        var controls = row(8,toggle,copy);
        saved.ifPresent(c -> controls.getChildren().add(button("Delete","plain danger",() -> {
            if (!confirm(dialog,"Delete contact?","Remove " + c.getUsername() + " from this device?","Delete")) return;
            try { app.contacts.removeContact(c); dialog.close(); app.refresh(); }
            catch (ContactException e) { error.setText(e.getMessage()); }
        })));
        var reference = field("Paste their full fingerprint to compare");
        var comparison = note("");
        reference.textProperty().addListener((o,old,value) -> {
            comparison.getStyleClass().removeAll("error","good");
            if (value.isBlank()) { comparison.setText(""); return; }
            String candidate = value.replaceAll("\\s+","").replace(":","");
            boolean matches = candidate.length() == 64 && new ContactVerification().verifyFingerprint(person.key,candidate);
            comparison.setText(matches ? "The full fingerprints match." : "Fingerprints differ. Do not send until you verify this contact.");
            comparison.getStyleClass().add(matches ? "good" : "error");
        });
        content.getChildren().addAll(label(person.handle,"section"),
                note("Get this person’s fingerprint over a separate channel."),key,reference,comparison,controls,error);
        dialog.show();
    }
}
