/*
 * Copyright (c) 2026 Ramjee Prasad
 * Licensed under the Anonet Community Source License. See LICENSE.
 */
package com.anonet.anonetclient.ui;

import com.anonet.anonetclient.logging.*;
import javafx.animation.*;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.util.Duration;
import java.util.*;
import static com.anonet.anonetclient.ui.Ui.*;

/** Session events stay available while the view is closed. Only poll while attached. */
final class LogViewerPanel extends VBox {
    private final AnonetApplication app;
    private final LogStorage storage = AnonetLogger.getStorage();
    private final ListView<LogEntry> events = style(new ListView<>(),"events");
    private final TextField search = field("Search logs");
    private final ComboBox<String> level = new ComboBox<>();
    private final Label count = label("","sub");
    private final Label indicator = label("●  Live","good strong");
    private final Label empty = note("");
    private final Button export = button("Export","compact",this::export);
    private final Button copyRows = button("Copy","compact",this::copyRows);
    private final Button clear = button("Clear","plain compact danger",this::clear);
    private final Button pause = button("Pause","compact",this::toggle);
    private final Timeline pulse = new Timeline(new KeyFrame(Duration.millis(350),event -> refresh()));
    private List<LogEntry> snapshot = List.of();
    private long revision = -1;
    private boolean paused;

    LogViewerPanel(AnonetApplication app) {
        super(14);
        this.app = app;
        level.getItems().setAll("All levels","Info","Warnings","Errors");
        level.getSelectionModel().selectFirst();
        level.setAccessibleText("Filter by severity");
        level.setOnAction(e -> filter());
        search.textProperty().addListener((o,old,value) -> filter());
        events.setMinHeight(96);
        VBox.setVgrow(events, Priority.ALWAYS);
        setMaxWidth(994);
        events.setAccessibleText("Session logs, newest first");
        events.setCellFactory(view -> new EventCell());
        events.setPlaceholder(empty);
        events.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        events.setOnKeyPressed(e -> {
            if (e.isShortcutDown() && e.getCode() == javafx.scene.input.KeyCode.C) {
                copyRows();
                e.consume();
            }
        });
        copyRows.setTooltip(new Tooltip("Copy selected events, or all visible results if none are selected"));
        export.setTooltip(new Tooltip("Save all filtered results as plain text"));
        getChildren().addAll(row(10,indicator,count,spring(),pause),
                row(10,grow(search),level),events,row(8,clear,spring(),copyRows,export));
        pulse.setCycleCount(Animation.INDEFINITE);
        sceneProperty().addListener((o,old,scene) -> {
            pulse.stop();
            if (scene != null && !paused) {
                refresh();
                pulse.play();
            }
        });
        refresh();
    }

    void refresh() {
        long current = storage.revision();
        if (paused || revision == current) return;
        snapshot = storage.sessionEvents();
        revision = current;
        filter();
    }

    private void filter() {
        LogLevel selected = switch (level.getSelectionModel().getSelectedIndex()) {
            case 1 -> LogLevel.INFO;
            case 2 -> LogLevel.WARN;
            case 3 -> LogLevel.ERROR;
            default -> null;
        };
        var results = LogStorage.matchEvents(snapshot,selected,search.getText());
        if (!results.equals(events.getItems())) {
            events.getSelectionModel().clearSelection();
            events.getItems().setAll(results);
            if (!results.isEmpty()) events.scrollTo(0);
        }
        empty.setText(snapshot.isEmpty() ? "New events will appear here." : "No matches. Try another search or level.");
        count.setText(results.size() == snapshot.size() ? results.size() + (results.size() == 1 ? " event" : " events")
                : results.size() + " of " + snapshot.size() + " events");
        clear.setDisable(snapshot.isEmpty());
        copyRows.setDisable(results.isEmpty());
        export.setDisable(results.isEmpty());
    }

    private void toggle() {
        paused = !paused;
        pause.setText(paused ? "Resume" : "Pause");
        pause.setAccessibleText(pause.getText());
        indicator.setText(paused ? "Ⅱ  Paused" : "●  Live");
        indicator.getStyleClass().removeAll("good","log-warn");
        style(indicator,paused ? "log-warn" : "good");
        if (paused) pulse.stop();
        else { refresh(); pulse.play(); }
    }

    private void clear() {
        if (confirm(app.stage,"Clear session logs?",
                "This removes all current events, including hidden and paused entries. Exported files are kept.","Clear")) {
            storage.clear();
            snapshot = List.of();
            revision = -1;
            filter();
        }
    }

    private void copyRows() {
        var selected = events.getSelectionModel().getSelectedItems();
        var rows = selected.isEmpty() ? events.getItems() : selected;
        if (!rows.isEmpty()) copy(new LogExporter().exportToString(rows),copyRows);
    }

    private void export() {
        var rows = List.copyOf(events.getItems());
        var chooser = new FileChooser();
        chooser.setTitle("Export filtered logs");
        chooser.setInitialFileName("anonet-events.txt");
        var file = chooser.showSaveDialog(app.stage);
        if (file == null) return;
        async(() -> {
            new LogExporter().exportToFile(rows,file.toPath());
            return rows.size();
        },n -> message(app.stage,"Logs exported",n + (n == 1 ? " event saved." : " events saved.")),
                error -> message(app.stage,"Export failed","Check that you can write to the selected folder."));
    }

    private static final class EventCell extends ListCell<LogEntry> {
        private static final java.time.format.DateTimeFormatter TIME =
                java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss");
        private final Label time = label("","mono sub");
        private final Label severity = label("","log-level");
        private final Label source = label("","strong");
        private final Label description = note("");
        private final HBox line = row(14,time,severity,grow(stack(4,source,description)));

        EventCell() {
            time.setMinWidth(65);
            severity.setMinWidth(52);
            line.setAlignment(Pos.TOP_LEFT);
            line.prefWidthProperty().bind(widthProperty().subtract(32));
            line.setMinWidth(0);
            setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        }

        @Override protected void updateItem(LogEntry item,boolean blank) {
            super.updateItem(item,blank);
            if (blank || item == null) { setGraphic(null); setAccessibleText(null); return; }
            time.setText(item.getTimestamp().format(TIME));
            source.setText(item.getSource());
            description.setText(item.getMessage());
            severity.setText(item.getLevel().getLabel());
            severity.getStyleClass().setAll("label","log-level","log-" + item.getLevel().name().toLowerCase(Locale.ROOT));
            setAccessibleText(item.format());
            setGraphic(line);
        }
    }
}
