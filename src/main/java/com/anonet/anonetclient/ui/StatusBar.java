/*
 * Copyright (c) 2026 Ramjee Prasad
 * Licensed under a custom Non-Commercial, Attribution, Share-Alike License.
 * See the LICENSE file in the project root for full license information.
 *
 * Project: anonet-client
 * Package: com.anonet.anonetclient.ui
 * Created by: Ashish Kushwaha on 10-02-2026 13:00
 * File: StatusBar.java
 *
 * This source code is intended for educational and non-commercial purposes only.
 * Redistribution and use in source and binary forms, with or without modification,
 * are permitted provided that the following conditions are met:
 *   - Attribution must be given to the original author.
 *   - The code must be shared under the same license.
 *   - Commercial use is strictly prohibited.
 */

package com.anonet.anonetclient.ui;

import javafx.geometry.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import static com.anonet.anonetclient.ui.Ui.*;

/** Stable header actions shared by the desktop workspaces. */
final class StatusBar extends HBox {
    private final Label heading = label("", "title");
    private final Label network = label("","sub");
    private final Button copy;
    StatusBar(String id) {
        setSpacing(14);
        setAlignment(Pos.CENTER_LEFT);
        copy = action("Copy ID","copy","compact",this::copyId);
        copy.setUserData(id);
        copy.setTooltip(new Tooltip(id));
        getChildren().addAll(heading,spring(),network,copy);
        widthProperty().addListener((obs,old,w) -> {
            boolean show = w.doubleValue() > 565;
            network.setVisible(show); network.setManaged(show);
        });
    }
    void update(String title, String state) {
        heading.setText(title);
        network.setText(state);
    }
    private void copyId() { copy(copy.getUserData().toString(),copy); }
}
