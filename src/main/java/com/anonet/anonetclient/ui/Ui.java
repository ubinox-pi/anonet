/* ANONET • Copyright (c) 2026 Ramjee Prasad. See LICENSE. */
package com.anonet.anonetclient.ui;

import javafx.application.Platform;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.scene.layout.*;
import javafx.scene.shape.*;
import javafx.stage.*;

import java.util.*;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

final class Ui {
    private Ui() {}
    static boolean dark;
    static final String CSS = Objects.requireNonNull(Ui.class.getResource("/desktop.css")).toExternalForm();

    static <T extends Node> T style(T node, String css) {
        if (!css.isBlank()) node.getStyleClass().addAll(css.split(" "));
        return node;
    }
    static void theme(Parent root) {
        root.getStyleClass().remove("dark");
        if (dark) root.getStyleClass().add("dark");
        if (!root.getStylesheets().contains(CSS)) root.getStylesheets().add(CSS);
    }
    static Label label(String text, String css) { return style(new Label(text), css); }
    static Label note(String text) {
        Label label = label(text, "sub");
        label.setWrapText(true);
        label.setMaxWidth(Double.MAX_VALUE);
        label.setMinHeight(Region.USE_PREF_SIZE);
        return label;
    }
    static <T extends Region> T grow(T item) {
        HBox.setHgrow(item, Priority.ALWAYS);
        item.setMaxWidth(Double.MAX_VALUE);
        return item;
    }
    static Region spring() { return grow(new Region()); }
    static HBox row(double gap, Node... nodes) {
        var line = new HBox(gap, nodes);
        line.setAlignment(Pos.CENTER_LEFT);
        return line;
    }
    static VBox stack(double gap, Node... nodes) { return new VBox(gap, nodes); }
    static Button button(String text, String css, Runnable run) {
        Button b = style(new Button(text), css);
        b.setAccessibleText(text);
        b.setMinWidth(Region.USE_PREF_SIZE);
        b.setOnAction(e -> run.run());
        return b;
    }
    static Button action(String text, String icon, String css, Runnable run) {
        Button b = button(text, css, run);
        b.setGraphic(icon(icon));
        b.setGraphicTextGap(9);
        return b;
    }
    static TextField field(String prompt) {
        var field = new TextField();
        field.setAccessibleText(prompt);
        field.setPromptText(prompt);
        return field;
    }
    static PasswordField password(String prompt) {
        var field = new PasswordField();
        field.setPromptText(prompt);
        field.setAccessibleText(prompt);
        return field;
    }
    static ScrollPane scroll(Node content) {
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        return scroll;
    }

    static SVGPath line(String path, String css) {
        var glyph = style(new SVGPath(), css);
        glyph.setContent(path);
        glyph.setStrokeLineCap(StrokeLineCap.ROUND);
        glyph.setStrokeLineJoin(StrokeLineJoin.ROUND);
        return glyph;
    }

    static StackPane icon(String name) {
        String path = switch (name) {
            case "send" -> "M2 9L19 2L13 19L9 12Z M9 12L19 2";
            case "contacts" -> "M3 18C3 12 13 12 13 18 M5 7a3 3 0 1 0 6 0a3 3 0 1 0 -6 0 M14 4C18 5 18 10 14 11 M15 14Q19 15 19 18";
            case "history" -> "M3 9A8 8 0 1 1 5 16 M2 4L3 9L8 8 M11 6V11L14 13";
            case "settings" -> "M2 6H6 M11 6H19 M2 15H12 M17 15H19 M6 6a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0 M12 15a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0";
            case "logs" -> "M3 2H17V19H3Z M6 6H14 M6 10H14 M6 14H11";
            case "network" -> "M2 16V10 M7 16V4 M12 16V8 M17 16V1";
            case "copy" -> "M6 6H18V18H6Z M3 14H2V2H14V3";
            case "file" -> "M4 1H12L18 7V20H4Z M12 1V7H18 M8 11H14 M8 15H13";
            case "folder" -> "M2 4H9L11 6H19V17H2Z M2 9H19";
            case "plus" -> "M10 3V17 M3 10H17";
            case "lock" -> "M4 9H16V19H4Z M6 9V6A4 4 0 0 1 14 6V9 M10 13V15";
            case "refresh" -> "M18 8A8 8 0 1 0 17 15 M18 3V8H13";
            case "down" -> "M10 2V15 M4 9L10 15L16 9 M3 19H17";
            default -> "M8 4L14 10L8 16";
        };
        var wrapper = new StackPane(line(path, "glyph"));
        wrapper.setPrefSize(20,20);
        wrapper.setMinSize(20,20);
        return wrapper;
    }

    static Node brand() {
        return new Group(line("M0 10 L32 0 L20 31 L15 18 L26 6 L12 16 Z", "mark"),
                line("M12 16 L12 26 L16 20 L15 18 L26 6 Z", "fold"));
    }

    static StackPane illustration() {
        var page = line("M66 4H94L111 21V64Q111 70 105 70H66Q60 70 60 64V10Q60 4 66 4Z","paper");
        var details = line("M94 4V21H111 M85 57V30 M75 40L85 30L95 40","paper-line");
        var trail = line("M0 49Q23 49 31 37C48 12 10 16 24 39Q29 46 48 46 M123 46Q147 48 166 24","trail");
        trail.getStrokeDashArray().setAll(3d,5d);
        var dot = line("M162 24a4 4 0 1 0 8 0a4 4 0 1 0 -8 0","mark");
        return new StackPane(new Group(trail, page, details, dot));
    }

    static Stage popup(Window owner, String title, int width, int height, Node content) {
        Stage stage = new Stage();
        stage.initOwner(owner);
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setTitle(title);
        var root = stack(20, label(title,"heading"), content);
        root.setPadding(new Insets(28));
        var wrapper = scroll(root);
        theme(wrapper);
        var scene = new Scene(wrapper, width, height);
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.ESCAPE), stage::close);
        stage.setMinWidth(Math.min(width, 460));
        stage.setMinHeight(290);
        stage.setScene(scene);
        return stage;
    }

    static boolean confirm(Window owner, String title, String body, String accept) {
        var content = stack(22, note(body));
        Stage stage = popup(owner, title, 474, 300, content);
        boolean[] yes = {false};
        content.getChildren().add(row(10, spring(), button("Cancel","",stage::close),
                button(accept,"primary", () -> { yes[0] = true; stage.close(); })));
        stage.showAndWait();
        return yes[0];
    }

    static void message(Window owner, String title, String description) {
        var content = stack(22, note(description));
        Stage stage = popup(owner,title,460,256,content);
        content.getChildren().add(row(0, spring(), button("Close","primary", stage::close)));
        stage.show();
    }

    static void copy(String text, Button feedback) {
        ClipboardContent value = new ClipboardContent();
        value.putString(text);
        if (Clipboard.getSystemClipboard().setContent(value)) {
            String original = feedback.getText();
            feedback.setText("Copied");
            feedback.setDisable(true);
            var pause = new javafx.animation.PauseTransition(javafx.util.Duration.seconds(1.4));
            pause.setOnFinished(e -> { feedback.setText(original); feedback.setDisable(false); });
            pause.play();
        }
    }

    static String size(long bytes) {
        double value = bytes;
        String[] units = {"B","KB","MB","GB","TB"};
        int unit = 0;
        while (value >= 1024 && unit < 4) { value /= 1024; unit++; }
        return String.format(Locale.ROOT, unit == 0 ? "%.0f %s" : "%.1f %s", value, units[unit]);
    }

    static <T> void async(Callable<T> work, Consumer<T> success, Consumer<String> failure) {
        Thread.startVirtualThread(() -> {
            try {
                T result = work.call();
                Platform.runLater(() -> success.accept(result));
            } catch (Exception e) {
                Platform.runLater(() -> failure.accept(Objects.toString(e.getMessage(), "Could not complete this action.")));
            }
        });
    }
}
