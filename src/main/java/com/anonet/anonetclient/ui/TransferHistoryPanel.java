/*
 * Copyright (c) 2026 Ramjee Prasad
 * Licensed under a custom Non-Commercial, Attribution, Share-Alike License.
 * See the LICENSE file in the project root for full license information.
 *
 * Project: anonet-client
 * Package: com.anonet.anonetclient.ui
 * Created by: Ashish Kushwaha on 10-02-2026 13:00
 * File: TransferHistoryPanel.java
 *
 * This source code is intended for educational and non-commercial purposes only.
 * Redistribution and use in source and binary forms, with or without modification,
 * are permitted provided that the following conditions are met:
 *   - Attribution must be given to the original author.
 *   - The code must be shared under the same license.
 *   - Commercial use is strictly prohibited.
 */

package com.anonet.anonetclient.ui;

import com.anonet.anonetclient.transfer.FileTransferService.*;
import javafx.geometry.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import static com.anonet.anonetclient.ui.Ui.*;

final class TransferHistoryPanel extends VBox {
    private final VBox entries = stack(10);
    private final AnonetApplication app;
    private final Map<Job,VBox> cards = new LinkedHashMap<>();

    TransferHistoryPanel(AnonetApplication app) {
        super(14);
        this.app = app;
        getChildren().addAll(row(8,label("This session","section"),spring(),button("Clear finished","compact",() -> {
            if (confirm(app.stage,"Clear finished transfers?","This removes completed and failed rows. Files are kept.","Clear")) {
                cards.entrySet().removeIf(entry -> !entry.getKey().active());
                populate();
            }
        })),entries);
        populate();
    }

    void update(Job job) {
        if (!cards.containsKey(job)) {
            var card = style(stack(10),"surface");
            cards.put(job,card);
            if (cards.size() > 100) cards.keySet().stream().filter(j -> !j.active()).findFirst().ifPresent(cards::remove);
            populate();
        }
        var card = cards.get(job);
        if (card == null) return;
        var name = grow(label(job.filename,"strong"));
        name.setMinWidth(40);
        name.setTooltip(new Tooltip(job.filename));
        String state = switch(job.state) {
            case CONNECTING -> "Connecting";
            case OFFER -> "Awaiting approval";
            case TRANSFERRING -> job.size == job.bytes ? "Verifying" : (job.bytes * 100 / job.size) + "%";
            case FAILED -> "Failed";
            case CANCELED -> "Canceled";
            case COMPLETE -> job.received ? "Received" : "Sent";
        };
        var outcome = label(state,job.state == State.FAILED ? "error strong" : "good strong");
        outcome.setMinWidth(USE_PREF_SIZE);
        var peer = app.peerName(job.peer);
        String time = DateTimeFormatter.ofPattern("HH:mm").format(Instant.ofEpochMilli(job.started).atZone(ZoneId.systemDefault()));
        var details = note((job.received ? "From " : "To ") + peer + "   ·   " + size(job.size) + "   ·   " +
                (job.route == Route.LOCAL ? "Local network" : job.relay == null ? "Automatic relay" : job.relay) + "   ·   " + time);
        card.getChildren().setAll(row(10,icon(job.received ? "down":"send"),name,outcome),details);
        if (job.active()) {
            var progress = new ProgressBar(job.size == 0 || job.bytes == 0 ? -1 : (double) job.bytes / job.size);
            progress.setAccessibleText(job.filename);
            card.getChildren().add(row(10,grow(progress),button("Cancel","compact",job::cancel)));
        } else if (job.state == State.FAILED) {
            var issue = row(8,grow(style(note(job.error),"error")));
            if (!job.received) issue.getChildren().add(button("Retry","compact",() -> app.retry(job)));
            card.getChildren().add(issue);
        } else if (job.state == State.COMPLETE && job.file != null) {
            card.getChildren().add(button("Open folder","plain compact",() ->
                    app.getHostServices().showDocument(job.file.toAbsolutePath().getParent().toUri().toString())));
        }
    }

    private void populate() {
        entries.getChildren().clear();
        var items = new ArrayList<>(cards.values());
        Collections.reverse(items);
        entries.getChildren().addAll(items);
        if (items.isEmpty()) entries.getChildren().add(style(stack(10,label("No transfers yet","section"),
                note("Sent and received files will appear here until you close Anonet."),
                button("Send a file","primary",() -> app.navigate(0))),"surface"));
    }
}
