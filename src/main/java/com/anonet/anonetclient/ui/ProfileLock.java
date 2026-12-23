/* ANONET • Copyright (c) 2026 Ramjee Prasad. See LICENSE. */
package com.anonet.anonetclient.ui;

import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import static com.anonet.anonetclient.ui.Ui.*;

final class ProfileLock extends VBox {
    private final PasswordField first = password("Device password, 12+ characters");
    private final PasswordField repeat = password("Repeat device password");
    private final Label error = style(note(""),"error");

    ProfileLock() {
        super(10);
        error.managedProperty().bind(error.textProperty().isNotEmpty());
        getChildren().addAll(first,repeat,error);
    }

    char[] read(boolean optional) {
        String pass = first.getText();
        if (!pass.equals(repeat.getText()) || (pass.length() < 12 && (!optional || !pass.isEmpty()))) {
            error.setText("Use matching passwords of at least 12 characters.");
            return null;
        }
        error.setText("");
        return pass.toCharArray();
    }
}
