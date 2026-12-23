/*
 * Copyright (c) 2026 Ramjee Prasad
 * Licensed under a custom Non-Commercial, Attribution, Share-Alike License.
 * See the LICENSE file in the project root for full license information.
 *
 * Project: anonet-client
 * Package: com.anonet.anonetclient.ui
 * Created by: Ashish Kushwaha on 19-01-2026 14:30
 * File: AnonetApplication.java
 *
 * This source code is intended for educational and non-commercial purposes only.
 * Redistribution and use in source and binary forms, with or without modification,
 * are permitted provided that the following conditions are met:
 *   - Attribution must be given to the original author.
 *   - The code must be shared under the same license.
 *   - Commercial use is strictly prohibited.
 *
 */

package com.anonet.anonetclient.ui;

import com.anonet.anonetclient.contacts.*;
import com.anonet.anonetclient.logging.AppEvent;
import com.anonet.anonetclient.crypto.session.SessionCryptoVerification;
import com.anonet.anonetclient.identity.*;
import com.anonet.anonetclient.transfer.FileTransferService.*;
import javafx.animation.PauseTransition;
import javafx.application.*;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.input.*;
import javafx.scene.layout.*;
import javafx.stage.*;
import javafx.util.Duration;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import static com.anonet.anonetclient.ui.ContactListPanel.Person;
import static com.anonet.anonetclient.ui.Ui.*;

public final class AnonetApplication extends Application {
    private static final String[] TITLES = {"Send a file","Contacts","Transfers","Settings","Diagnostics","Logs","My identity"};
    private final IdentityManager manager = new IdentityManager();
    Stage stage;
    AppSettings settings = new AppSettings();
    LocalIdentity me;
    ContactManager contacts = new ContactManager();
    Connections connections;
    private BorderPane root;
    private StatusBar header;
    private TransferHistoryPanel history;
    private NetworkPanel diagnostics;
    private LogViewerPanel logs;
    private ContactListPanel recipients;
    private ContactListPanel directory;
    private VBox content;
    private BorderPane main;
    private ScrollPane viewport;
    private StackPane logArea;
    private VBox drop;
    private Button[] navigation;
    private String handle;
    private Path selected;
    private int page;
    private int session;
    private boolean restoring;
    private Label notice;
    private final PauseTransition dismiss = new PauseTransition(Duration.seconds(4));

    @Override public void start(Stage primary) {
        stage = primary;
        stage.focusedProperty().addListener((o, before, focused) -> { if (focused) stage.setTitle("Anonet"); });
        stage.setTitle("Anonet");
        stage.setMinWidth(600);
        stage.setMinHeight(520);
        stage.getIcons().add(new Image(Objects.requireNonNull(getClass().getResourceAsStream("/anonet-128.png"))));
        var starting = new StackPane(label("Starting Anonet…","section"));
        theme(starting);
        stage.setScene(new Scene(starting, 1024, 740));
        stage.show();
        async(() -> {
            if (!SessionCryptoVerification.runAllTests().isAllPassed())
                throw new IllegalStateException("The encryption self-check failed. Transfers are disabled.");
            AppEvent.CHECKS_OK.record();
            settings.load();
            contacts.load();
            return manager.requiresPassword();
        }, locked -> {
            dark = settings.getTheme().equals("Dark");
            if (!manager.identityExists()) { setup(stage); return; }
            if (locked) { unlock(); return; }
            async(manager::loadIdentity, this::open, failure -> {
                setup(stage);
                message(stage,"Profile requires recovery",failure);
            });
        }, this::blocked);
    }

    private void unlock() {
        var pass = password("Device password");
        var error = style(note(""),"error");
        var view = style(stack(14,brand(),label("Unlock Anonet","heading"),pass,error),"surface");
        view.setMaxSize(430,USE_PREF);
        var submit = button("Unlock","primary",() -> {
            char[] value = pass.getText().toCharArray();
            pass.clear();
            view.setDisable(true);
            async(() -> {
                try { return manager.loadIdentity(value); }
                finally { Arrays.fill(value,' '); }
            },this::open,problem -> { view.setDisable(false); error.setText(problem); pass.requestFocus(); });
        });
        pass.setOnAction(e -> submit.fire());
        view.getChildren().addAll(submit,button("Restore from backup or words","plain",() -> setup(stage)));
        var area = new StackPane(view);
        theme(area);
        stage.getScene().setRoot(area);
        pass.requestFocus();
    }

    private void blocked(String why) {
        var view = style(stack(16,label("Anonet could not start","heading"),note(why),
                button("Close","",stage::close)),"surface");
        view.setMaxSize(460,USE_PREF);
        var area = new StackPane(view);
        theme(area);
        stage.getScene().setRoot(area);
    }
    private static final double USE_PREF = Region.USE_PREF_SIZE;

    private void setup(Stage window) {
        var wizard = new FirstRunWizard(window,manager,settings.getDisplayName(),(identity,name) -> {
            if (window != stage) window.close();
            settings.setDisplayName(name);
            String warning = null;
            try { settings.save(); } catch (Exception e) { warning = e.getMessage(); }
            open(identity);
            if (warning != null) message(stage,"Name could not be saved",warning);
        });
        if (window == stage) window.getScene().setRoot(wizard.view());
        else {
            restoring = true;
            window.setOnHidden(event -> restoring = false);
            window.initOwner(stage);
            window.initModality(Modality.WINDOW_MODAL);
            window.setTitle("Restore identity");
            window.setMinWidth(490);
            window.setMinHeight(420);
            window.setScene(new Scene(wizard.view(),820,630));
            window.show();
        }
    }

    private void open(LocalIdentity id) {
        if (!stage.isShowing()) return;
        if (connections != null) { connections.close(); connections = null; }
        selected = null;
        me = id;
        AppEvent.READY.record();
        stage.getScene().setRoot(workspace());
        connect();
    }

    private void connect() {
        int version = ++session;
        connections = new Connections(me,settings,job -> Platform.runLater(() -> {
            if (version != session) return;
            history.update(job);
            if (!job.received && job.active() && page == 0) navigate(2);
            if (!job.active() && settings.isShowNotifications()) {
                String text = switch (job.state) {
                    case COMPLETE -> job.received ? "Received " : "Sent ";
                    case CANCELED -> "Canceled  ·  ";
                    default -> "Transfer failed  ·  ";
                };
                notifyUser(text + job.filename);
            }
        }),job -> approve(job,version), () -> Platform.runLater(() -> { if (version == session) refresh(); }));
        connections.start();
        refresh();
    }

    private Path approve(Job job, int version) throws Exception {
        var answer = new CompletableFuture<Path>();
        Platform.runLater(() -> {
            if (version != session || restoring || !job.active()) { answer.complete(null); return; }
            String sender = peerName(job.peer);
            Path dir = Path.of(settings.getDownloadPath());
            String info = (connections.transfers.seen(job.peer) ? "Previously received from " : "From ") +
                    sender + "\n" + job.peer + "\n\n" + job.filename + "  ·  " + size(job.size) + "\n" +
                    routeName(job.route,job.relay) + "\nSave to " + dir + "\n\nExisting files will be kept.";
            VBox body = stack(18,note(info));
            Stage dialog = popup(stage,"Receive this file?",515,410,body);
            Runnable decline = () -> { answer.complete(null); dialog.close(); };
            body.getChildren().add(row(8,spring(),button("Decline","",decline),button("Accept","primary",() -> {
                answer.complete(dir);
                dialog.close();
            })));
            dialog.setOnHidden(e -> answer.complete(null));
            answer.whenComplete((v,e) -> Platform.runLater(dialog::close));
            if (!answer.isDone()) dialog.show();
        });
        try { return answer.get(90,TimeUnit.SECONDS); }
        finally { answer.complete(null); }
    }

    private void notifyUser(String text) {
        notice.setText(text);
        notice.setManaged(true);
        notice.setVisible(true);
        dismiss.setOnFinished(e -> { notice.setManaged(false); notice.setVisible(false); });
        dismiss.playFromStart();
        if (!stage.isFocused()) {
            stage.setTitle(text + " — Anonet");

        }
    }

    String peerName(String fingerprint) {
        return contacts.findByFingerprint(fingerprint).map(Contact::getUsername)
                .orElse(fingerprint.substring(0,12).toUpperCase(Locale.ROOT));
    }

    void apply(AppSettings next) {
        if (connections != null && connections.transfers.active())
            throw new IllegalStateException("Finish or cancel current transfers before changing settings.");
        next.save();
        AppEvent.PREFERENCES.record();
        settings = next;
        dark = next.getTheme().equals("Dark");
        theme(root);
        if (connections != null) connections.close();
        connect();
        notifyUser("Preferences saved");
    }

    BorderPane workspace() {
        handle = Username.fromFingerprint(settings.getDisplayName(),me.getFingerprint()).toString();
        root = new BorderPane();
        theme(root);
        header = new StatusBar("anonet:" + handle);
        history = new TransferHistoryPanel(this);
        logs = new LogViewerPanel(this);
        logArea = new StackPane(logs);
        recipients = new ContactListPanel(this,false);
        directory = new ContactListPanel(this,true);
        content = stack(23);
        content.setMaxWidth(994);
        root.setLeft(sidebar());
        notice = style(note(""),"good strong");
        notice.setVisible(false);
        notice.setManaged(false);
        var column = stack(16,header,notice);
        var top = new StackPane(column);
        top.setPadding(new Insets(29,34,22,34));
        column.setMaxWidth(994);
        var area = new StackPane(content);
        area.setAlignment(Pos.TOP_CENTER);
        area.setPadding(new Insets(0,34,34,34));
        viewport = scroll(area);
        main = new BorderPane(viewport);
        main.setTop(top);
        root.setCenter(main);
        root.widthProperty().addListener((o,old,width) -> {
            int padding = width.doubleValue() < 810 ? 20 : 34;
            top.setPadding(new Insets(25,padding,20,padding));
            area.setPadding(new Insets(0,padding,28,padding));
            logArea.setPadding(new Insets(0,padding,28,padding));
        });
        navigate(0);
        return root;
    }

    private Node sidebar() {
        var brandText = label("Anonet","wordmark");
        var logo = row(11,brand(),brandText);
        logo.setPadding(new Insets(2,9,28,11));
        var aside = style(stack(5,logo),"sidebar");
        var space = new Region();
        VBox.setVgrow(space,Priority.ALWAYS);
        String[] icons = {"send","contacts","history","settings","network","logs",""};
        String[] names = {"Send","Contacts","Transfers","Settings","Diagnostics","Logs",settings.getDisplayName()};
        navigation = new Button[names.length];
        for (int i=0;i<names.length;i++) {
            final int target = i;
            var nav = action(names[i],icons[i],"nav",() -> navigate(target));
            nav.setTooltip(new Tooltip(TITLES[i]));
            nav.setMinWidth(42);
            nav.setMaxWidth(Double.MAX_VALUE);
            nav.setGraphicTextGap(14);
            if (i == 3) aside.getChildren().add(space);
            if (i == 6) {
                var rule = style(new Region(),"side-rule"); rule.setPrefHeight(1);
                VBox.setMargin(rule,new Insets(13,5,10,5));
                aside.getChildren().add(rule);
                var avatar = label(names[i].substring(0,1).toUpperCase(Locale.ROOT),"avatar");
                avatar.setMinSize(32,32);
                nav.setGraphic(avatar);
                style(nav,"profile");
            }
            navigation[i] = nav;
            aside.getChildren().add(nav);
        }
        aside.setPrefWidth(211);
        root.heightProperty().addListener((o,previous,h) -> {
            boolean shortView = h.doubleValue() < 550;
            aside.getStyleClass().remove("short-view");
            if (shortView) style(aside,"short-view");
            logo.setPadding(new Insets(2,9,shortView ? 12 : 28,11));
        });
        root.widthProperty().addListener((o,v,w) -> {
            boolean compact = w.doubleValue() < 810;
            aside.setPrefWidth(compact ? 88 : 211);
            aside.setMinWidth(aside.getPrefWidth()); aside.setMaxWidth(aside.getPrefWidth());
            brandText.setVisible(!compact); brandText.setManaged(!compact);
            for (int i=0;i<names.length;i++) {
                navigation[i].setContentDisplay(compact ? ContentDisplay.GRAPHIC_ONLY : ContentDisplay.LEFT);
                navigation[i].setAlignment(compact ? Pos.CENTER : Pos.CENTER_LEFT);
            }
        });
        return aside;
    }

    void navigate(int tab) {
        page = tab;
        for (int i=0;i<navigation.length;i++) {
            navigation[i].getStyleClass().remove("current");
            if (i==tab) navigation[i].getStyleClass().add("current");
        }
        content.getChildren().clear();
        viewport.setVvalue(0);
        main.setBottom(null);
        main.setCenter(page == 5 ? logArea : viewport);
        switch (page) {
            case 0 -> {
                drop = style(stack(12),"drop");
                drop.setOnDragOver(e -> {
                    if (e.getDragboard().hasFiles() && e.getDragboard().getFiles().size()==1) {
                        e.acceptTransferModes(TransferMode.COPY);
                        if (!drop.getStyleClass().contains("hot")) style(drop,"hot");
                    }
                    e.consume();
                });
                drop.setOnDragExited(e -> drop.getStyleClass().remove("hot"));
                drop.setOnDragDropped(e -> {
                    boolean ok = e.getDragboard().hasFiles() && select(e.getDragboard().getFiles().getFirst().toPath());
                    e.setDropCompleted(ok);
                    e.consume();
                });
                drawSelection();
                content.getChildren().addAll(drop,recipients);
            }
            case 1 -> content.getChildren().add(directory);
            case 2 -> content.getChildren().add(history);
            case 3 -> {
                var editor = new SettingsDialog(this);
                content.getChildren().add(editor);
                var bar = new StackPane(editor.actions);
                bar.setPadding(new Insets(12,24,18,24));
                main.setBottom(bar);
            }
            case 4 -> { diagnostics = new NetworkPanel(this); content.getChildren().add(diagnostics); }
            case 6 -> content.getChildren().add(identityPanel());
        }
        refresh();
    }

    void refresh() {
        int local = connections == null ? 0 : connections.nearby().size();
        String internet = connections == null ? "" : connections.internetStatus();
        header.update(TITLES[page],local + " nearby" + (internet.isEmpty() ? "" : "   /   " + internet));
        if (page == 0) recipients.populate();
        if (page == 1) directory.populate();
        if (page == 4 && diagnostics != null) diagnostics.redraw();
    }
    private void drawSelection() {
        drop.getChildren().clear();
        if (selected == null) {
            drop.getChildren().addAll(illustration(),label("Drop a file here","section"),
                    button("Browse files","primary",this::pick));
        } else {
            var file = label(selected.getFileName().toString(),"section");
            file.setTooltip(new Tooltip(selected.toString()));
            drop.getChildren().addAll(icon("file"),file,label(size(selected.toFile().length()) + "   ·   Choose a recipient below","sub"),
                    button("Remove file","", () -> { selected = null; drawSelection(); }));
        }
    }

    private boolean select(Path path) {
        try {
            if (!Files.isRegularFile(path) || !Files.isReadable(path)) throw new IllegalArgumentException("Choose a readable file.");
            new com.anonet.anonetclient.transfer.FileMetadata(path.getFileName().toString(), Files.size(path));
            selected = path;
            if (page == 0) drawSelection();
            return true;
        } catch (Exception e) {
            message(stage,"Cannot select file",e.getMessage());
            return false;
        }
    }

    private boolean pick() {
        var picker = new FileChooser();
        picker.setTitle("Choose a file to send");
        var file = picker.showOpenDialog(stage);
        return file != null && select(file.toPath());
    }

    private static String routeName(Route route, String relay) {
        if (route == Route.LOCAL) return "Local network  ·  Direct";
        return "Internet  ·  " + (relay == null ? "Automatic relay selection" : relay);
    }

    private record RouteChoice(Route route, String relay) {
        @Override public String toString() { return routeName(route,relay); }
    }

    void chooseRecipient(Person person) {
        if (selected == null && !pick()) return;
        boolean local = connections != null && connections.direct(person.fingerprint()).isPresent();
        var addresses = settings.getRelays();
        if (!local && addresses.isEmpty()) {
            if (confirm(stage,"Internet relay needed","This contact is outside the local network. Add a shared TLS relay on both devices to use mobile data or another network.","Settings"))
                navigate(3);
            return;
        }
        transferDialog(person,local,addresses).showAndWait();
    }

    private Stage transferDialog(Person person, boolean local, List<String> addresses) {
        var options = new ComboBox<RouteChoice>();
        if (local) options.getItems().add(new RouteChoice(Route.LOCAL,null));
        if (addresses.size() > 1) options.getItems().add(new RouteChoice(Route.INTERNET,null));
        for (var address : addresses) options.getItems().add(new RouteChoice(Route.INTERNET,address));
        options.setMinWidth(0);
        options.setPrefWidth(360);
        options.setOnAction(event -> {
            if (options.getValue() != null) options.setTooltip(new Tooltip(options.getValue().toString()));
        });
        options.getSelectionModel().selectFirst();
        options.setAccessibleText("Transfer route");
        options.setMaxWidth(Double.MAX_VALUE);
        var filename = label(selected.getFileName().toString(),"section");
        filename.setWrapText(true);
        var box = stack(12,filename,note(size(selected.toFile().length()) + "   ·   " + person.handle()),
                label("Recipient fingerprint","strong"),style(note(person.fingerprint()),"mono"),
                note("Compare this fingerprint with your contact before sending."),
                label("Transfer route","strong"),options);
        var dialog = popup(stage,"Confirm transfer",515,470,box);
        box.getChildren().add(row(9,spring(),button("Cancel","",dialog::close),button("Send file","primary",() -> {
            RouteChoice choice = options.getValue();
            dialog.close();
            try {
                connections.send(choice.route(),person.fingerprint(),selected,choice.relay());
                selected = null;
                navigate(2);
            } catch (Exception e) { message(stage,"Unavailable",e.getMessage()); }
        })));
        return dialog;
    }

    void retry(Job job) {
        if (confirm(stage,"Retry transfer?",job.filename + "\n" + peerName(job.peer) + "\n" + routeName(job.route,job.pinnedRelay),"Retry")) {
            try { connections.send(job.route,job.peer,job.file,job.pinnedRelay); }
            catch (Exception e) { message(stage,"Unavailable",e.getMessage()); }
        }
    }

    private VBox identityPanel() {
        var card = new ContactExporter().exportToShareableFormat(new Contact(settings.getDisplayName(),handle,
                me.getFingerprint(),me.getPublicKey()));
        var copyCard = button("Copy contact card","",() -> {});
        copyCard.setOnAction(e -> copy(card,copyCard));
        var copyKey = button("Copy fingerprint","",() -> {});
        copyKey.setOnAction(e -> copy(me.getFormattedFingerprint(),copyKey));
        var identity = style(stack(12,label(handle,"section"),style(note(me.getFormattedFingerprint()),"mono"),
                note("A contact card shares your public key and ID. It works even when the directory is offline."),row(8,copyCard,copyKey)),"surface");
        var backup = button("Create backup","primary",this::backup);
        var restore = button("Restore identity","", () -> {
            if (connections.transfers.active()) { message(stage,"Transfer in progress","Finish your transfers before restoring."); return; }
            setup(new Stage());
        });
        boolean locked = manager.requiresPassword();
        var security = style(stack(12,label("Device access","section"),
                note(locked ? "Your active identity requires a device password at startup."
                        : "This device opens automatically. Anyone with a copy of the profile can use this identity.")),"surface");
        if (!locked) security.getChildren().add(button("Set device password","",this::protect));
        return stack(18,identity,security,style(stack(12,label("Recovery","section"),
                note("Keep your 12 words private. A backup uses a separate password."),row(10,backup,restore)),"surface"));
    }

    private void protect() {
        var fields = new ProfileLock();
        var form = stack(12,note("Keep your recovery words safe. This protects the active profile only. Earlier profiles, legacy key files and backups stay unchanged."),fields);
        var dialog = popup(stage,"Set device password",490,420,form);
        form.getChildren().add(button("Protect identity","primary",() -> {
            char[] value = fields.read(false);
            if (value == null) return;
            form.setDisable(true);
            async(() -> {
                try { manager.protectProfile(me,value); return true; }
                finally { Arrays.fill(value,' '); }
            },ok -> { AppEvent.PROTECTED.record(); dialog.close(); navigate(6); },error -> {
                form.setDisable(false);
                message(dialog,"Cannot protect profile",error);
            });
        }));
        dialog.show();
    }

    private void backup() {
        var phrase = password("12 recovery words");
        var pass = password("Backup password, 12+ characters");
        var repeat = password("Repeat password");
        var feedback = style(note(""),"error");
        var form = stack(13,note("Keep this password separate from the backup file. You need it to reopen the file."),
                phrase,pass,repeat,feedback);
        var dialog = popup(stage,"Create protected backup",480,412,form);
        var save = button("Choose destination","primary",() -> {
            if (pass.getText().length()<12 || !pass.getText().equals(repeat.getText())) {
                feedback.setText("Use a matching password with at least 12 characters.");
                return;
            }
            var chooser = new FileChooser();
            chooser.setInitialFileName(settings.getDisplayName() + ".anonet-identity");
            var file = chooser.showSaveDialog(dialog);
            if (file == null) return;
            String words = phrase.getText();
            char[] key = pass.getText().toCharArray();
            form.setDisable(true);
            var identity = me;
            var name = settings.getDisplayName();
            async(() -> {
                try { return IdentityBackup.exportIdentity(identity, SeedPhrase.fromWords(words),name,file.toPath(),key); }
                finally { Arrays.fill(key,' '); }
            },path -> {
                dialog.close();
                AppEvent.BACKUP_OK.record();
                message(stage,"Backup saved",path.toString());
            },error -> {
                form.setDisable(false);
                AppEvent.BACKUP_FAILED.record();
                feedback.setText(error);
            });
        });
        form.getChildren().add(save);
        dialog.show();
    }

    @Override public void stop() {
        session++;
        if (connections != null) connections.close();
    }
}
