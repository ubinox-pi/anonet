/*
 * Copyright (c) 2026 Ramjee Prasad
 * Licensed under a custom Non-Commercial, Attribution, Share-Alike License.
 * See the LICENSE file in the project root for full license information.
 *
 * Project: anonet-client
 * Package: com.anonet.anonetclient.ui
 * Created by: Ashish Kushwaha on 10-02-2026 13:00
 * File: SettingsDialog.java
 *
 * This source code is intended for educational and non-commercial purposes only.
 * Redistribution and use in source and binary forms, with or without modification,
 * are permitted provided that the following conditions are met:
 *   - Attribution must be given to the original author.
 *   - The code must be shared under the same license.
 *   - Commercial use is strictly prohibited.
 */

package com.anonet.anonetclient.ui;

import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.*;
import java.nio.file.*;
import static com.anonet.anonetclient.ui.Ui.*;

final class SettingsDialog extends VBox {
    final HBox actions;
    SettingsDialog(AnonetApplication app) {
        super(18);
        AppSettings next = app.settings.copy();
        var theme = new ComboBox<String>();
        theme.getItems().setAll("Light","Dark");
        theme.setValue(next.getTheme());
        theme.setAccessibleText("Color theme");
        var max = new ComboBox<Integer>();
        for (int count=1;count<=16;count++) max.getItems().add(count);
        max.setValue(next.getMaxConnections());
        max.setAccessibleText("Concurrent transfers");
        var notify = new CheckBox("Show an in-app notice when a transfer finishes");
        notify.setSelected(next.isShowNotifications());
        var directory = field("Download folder");
        directory.setText(next.getDownloadPath());
        var browse = button("Browse","",() -> {
            var picker = new DirectoryChooser();
            picker.setTitle("Choose a download folder");
            try {
                Path p = Path.of(directory.getText());
                if (Files.isDirectory(p)) picker.setInitialDirectory(p.toFile());
            } catch (InvalidPathException ignored) {}
            var chosen = picker.showDialog(app.stage);
            if (chosen != null) directory.setText(chosen.getAbsolutePath());
        });
        var relays = new RelayEditor(next.getRelays());
        var dht = new CheckBox("Publish my ID to the separate peer directory");
        dht.setSelected(next.isAutoStartDht());
        var status = style(note(""),"error");
        var apply = button("Save changes","primary",() -> {
            try {
                next.setRelays(relays.values());
                if (directory.getText().isBlank()) throw new IllegalArgumentException("Choose a folder first.");
                Path folder = Path.of(directory.getText()).toAbsolutePath().normalize();
                Files.createDirectories(folder);
                if (!Files.isDirectory(folder) || !Files.isWritable(folder))
                    throw new IllegalArgumentException("Choose a writable folder.");
                next.setDownloadPath(folder.toString());
                next.setTheme(theme.getValue());
                next.setMaxConnections(max.getValue());
                next.setShowNotifications(notify.isSelected());
                next.setAutoStartDht(dht.isSelected());
                app.apply(next);
                status.setText("");
            } catch (Exception e) {
                com.anonet.anonetclient.logging.AppEvent.SETTINGS_ERROR.record();
                status.setText(e.getMessage());
            }
        });
        getChildren().addAll(relays,
                style(stack(12,label("Transfers","section"),label("Save received files to","strong"),
                        row(8,grow(directory),browse),row(12,label("Simultaneous transfers",""),spring(),max),notify),"surface"),
                style(stack(12,label("Peer discovery","section"),dht,
                        note("Nearby discovery stays on even when the directory is off.")),"surface"),
                style(row(10,label("Appearance","section"),spring(),theme),"surface"));
        var cancel = button("Discard changes","plain",() -> app.navigate(3));
        actions = row(10,grow(status),cancel,apply);
        actions.setMaxWidth(994);
    }
}
