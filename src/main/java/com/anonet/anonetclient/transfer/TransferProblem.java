/* ANONET • Copyright (c) 2026 Ramjee Prasad. See LICENSE. */
package com.anonet.anonetclient.transfer;

import com.anonet.anonetclient.logging.AppEvent;
import java.io.IOException;

/** Keep the user-visible reason separate from the immutable log event. */
public final class TransferProblem extends IOException {
    private final AppEvent event;

    public TransferProblem(AppEvent event, String message) {
        super(message);
        this.event = event;
    }

    public AppEvent event() { return event; }
}
