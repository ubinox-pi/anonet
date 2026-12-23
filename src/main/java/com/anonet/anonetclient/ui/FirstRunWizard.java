/*
 * Copyright (c) 2026 Ramjee Prasad
 * Licensed under a custom Non-Commercial, Attribution, Share-Alike License.
 * See the LICENSE file in the project root for full license information.
 *
 * Project: anonet-client
 * Package: com.anonet.anonetclient.ui
 * Created by: Ashish Kushwaha on 10-02-2026 13:00
 * File: FirstRunWizard.java
 *
 * This source code is intended for educational and non-commercial purposes only.
 * Redistribution and use in source and binary forms, with or without modification,
 * are permitted provided that the following conditions are met:
 *   - Attribution must be given to the original author.
 *   - The code must be shared under the same license.
 *   - Commercial use is strictly prohibited.
 */

package com.anonet.anonetclient.ui;

import com.anonet.anonetclient.identity.*;
import javafx.geometry.*;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.*;
import java.nio.file.Path;
import java.util.*;
import java.util.function.BiConsumer;
import static com.anonet.anonetclient.ui.Ui.*;

/** Creation and recovery share the final verified commit. Nothing writes on Back. */
final class FirstRunWizard {
    private final Stage stage;
    private final IdentityManager manager;
    private final BiConsumer<LocalIdentity,String> success;
    private final BorderPane root = new BorderPane();
    private final VBox form = stack(15);
    private final Label problem = style(note(""), "error");
    private final boolean existing;
    private final TextField name = field("Display name");
    private final String previousName;

    FirstRunWizard(Stage stage, IdentityManager manager, String previousName, BiConsumer<LocalIdentity,String> success) {
        this.stage = stage;
        stage.addEventFilter(WindowEvent.WINDOW_CLOSE_REQUEST,event -> {
            if (form.isDisabled()) event.consume();
        });
        this.manager = manager;
        this.success = success;
        this.previousName = previousName;
        existing = manager.identityExists();
        var gap = new Region();
        VBox.setVgrow(gap, Priority.ALWAYS);
        var aside = style(stack(20, row(10,brand(),label("Anonet","wordmark")),gap,
                label("Your files.\nYour identity.","side-title"),
                style(note("Encrypted transfers between people you choose."),"side-note")), "sidebar");
        style(aside, "welcome-aside");
        aside.setPrefWidth(256);
        form.setMaxWidth(540);
        form.setMaxHeight(Region.USE_PREF_SIZE);
        var center = new StackPane(form);
        center.setPadding(new Insets(36));
        var scroll = scroll(center);
        scroll.setFitToHeight(true);
        root.widthProperty().addListener((obs,before,after) -> root.setLeft(after.doubleValue() >= 765 ? aside : null));
        root.setLeft(aside);
        root.setCenter(scroll);
        theme(root);
        if (existing) restore(); else welcome();
    }

    BorderPane view() { return root; }

    private void step(String kicker, String title, String text, Node... controls) {
        problem.setText("");
        form.getChildren().setAll(label(kicker,"eyebrow"), label(title,"title"), note(text));
        form.getChildren().addAll(controls);
        form.getChildren().add(problem);
    }

    private void welcome() {
        var next = button("Create identity","primary",() -> {
            try {
                new Username(name.getText().trim(),"00000000");
                words(SeedPhrase.generate());
            } catch (Exception e) { problem.setText(e.getMessage()); }
        });
        next.setMaxWidth(Double.MAX_VALUE);
        name.setOnAction(e -> next.fire());
        var recovery = button("Restore existing identity","",this::restore);
        recovery.setMaxWidth(Double.MAX_VALUE);
        step("GET STARTED     /     1 OF 3","Choose a name",
                "People can find you by this name and a short code. Use 1–32 letters, digits, underscores or hyphens.",
                name, next, recovery);
    }

    private void words(SeedPhrase words) {
        var grid = style(new GridPane(),"surface");
        grid.setHgap(12); grid.setVgap(15);
        for (int i = 0; i < 12; i++) {
            var cell = row(6,label(String.format("%02d",i+1),"small"),label(words.getWords().get(i),"strong"));
            GridPane.setHgrow(cell,Priority.ALWAYS);
            grid.add(cell, i%3, i/3);
        }
        var saved = new CheckBox("I saved all 12 words in order");
        var next = button("Continue","primary",() -> verify(words));
        next.disableProperty().bind(saved.selectedProperty().not());
        step("RECOVERY     /     2 OF 3","Save your words",
                "Write these down privately. Anyone with these words can restore your identity. Returning to the name step discards this phrase.",
                grid,saved,row(8,button("Back","",this::welcome),spring(),next));
    }

    private void verify(SeedPhrase phrase) {
        int[] indexes = {0,3,7};
        TextField[] verify = new TextField[3];
        var input = stack(12);
        for (int i = 0; i < 3; i++) {
            verify[i] = password("Recovery word " + (indexes[i]+1));
            input.getChildren().add(row(12,label("Word " + (indexes[i]+1),"strong"),grow(verify[i])));
        }
        var device = new ProfileLock();
        var finish = button("Create identity","primary",() -> {
            for (int i=0;i<3;i++) {
                if (!verify[i].getText().trim().equalsIgnoreCase(phrase.getWords().get(indexes[i]))) {
                    problem.setText("Check word " + (indexes[i]+1) + " and try again.");
                    return;
                }
            }
            String chosen = name.getText().trim();
            char[] key = device.read(true);
            if (key == null) return;
            busy(() -> {
                try { return manager.createFromSeedPhrase(phrase,key); }
                finally { Arrays.fill(key,' '); }
            },identity -> success.accept(identity,chosen));
        });
        step("CONFIRM     /     3 OF 3","Check your words","Confirm three words before creating your identity.",
                input,label("Lock this device (optional)","strong"),
                note("Leave both fields empty to open automatically under this OS account."),device,
                row(10,button("Back","",() -> words(phrase)),spring(),finish));
    }

    private void restore() {
        name.setText(previousName);
        var words = password("All 12 words, separated by spaces");
        var pass = password("Backup password");
        var fromWords = button("Restore from words","primary",() -> {
            String text = words.getText();
            String who = name.getText().trim();
            busy(() -> {
                var phrase = SeedPhrase.fromWords(text);
                var identity = DeterministicIdentity.deriveFromSeedPhrase(phrase);
                Username.fromFingerprint(who,identity.getFingerprint());
                return new IdentityBackup.Restored(who,phrase,identity);
            },this::preview);
        });
        var fromFile = button("Open backup file","",() -> {
            var chooser = new FileChooser();
            chooser.setTitle("Open identity backup");
            var file = chooser.showOpenDialog(stage);
            if (file == null) return;
            char[] key = pass.getText().toCharArray();
            pass.clear();
            busy(() -> {
                try { return IdentityBackup.read(file.toPath(), key); }
                finally { Arrays.fill(key, ' '); }
            },this::preview);
        });
        step("RECOVERY","Restore identity","Use a recovery phrase with your display name, or open a backup file.",
                name,words,fromWords,label("From a saved backup","section"),
                note("Enter the password first. Leave it empty only for a legacy unprotected backup."),pass,fromFile,
                button(existing ? "Cancel" : "Back","plain",() -> { if (existing) stage.close(); else welcome(); }));
    }

    private void preview(IdentityBackup.Restored backup) {
        String handle = Username.fromFingerprint(backup.name(),backup.identity().getFingerprint()).toString();
        var device = new ProfileLock();
        var form = stack(12,note(
                handle + "\n" + backup.identity().getFormattedFingerprint() +
                (existing ? "\n\nKeep your current recovery words before replacing this identity." : "")),
                note("Set a new password on this device. Leaving both fields blank enables automatic unlock."),device);
        var dialog = popup(stage,existing ? "Replace active identity?" : "Restore this identity?",498,500,form);
        form.getChildren().add(row(8,spring(),button("Cancel","",dialog::close),button("Restore","primary",() -> {
            char[] key = device.read(true);
            if (key == null) return;
            dialog.close();
            busy(() -> {
                try { return manager.restoreFromSeedPhrase(backup.phrase(),key); }
                finally { Arrays.fill(key,' '); }
            }, identity -> success.accept(identity,backup.name()));
        })));
        dialog.show();
    }

    private <T> void busy(java.util.concurrent.Callable<T> work, java.util.function.Consumer<T> done) {
        form.setDisable(true);
        problem.setText("Working…");
        async(work,result -> {
            form.setDisable(false);
            problem.setText("");
            if (stage.isShowing()) done.accept(result);
        },error -> { form.setDisable(false); problem.setText(error); });
    }
}
