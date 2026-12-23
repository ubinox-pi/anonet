/* ANONET • Copyright (c) 2026 Ramjee Prasad. See LICENSE. */
package com.anonet.anonetclient.logging;

import static com.anonet.anonetclient.logging.LogLevel.*;

/**
 * Messages allowed in the desktop viewer and its exports. Keep them static.
 * Never interpolate exception text, network endpoints, contacts or file details.
 */
public enum AppEvent {
    CHECKS_OK(INFO,"Anonet","Startup checks passed."),
    READY(INFO,"Anonet","Identity loaded. Starting network services."),
    PREFERENCES(INFO,"Settings","Preferences saved. Restarting network services."),
    SETTINGS_ERROR(ERROR,"Settings","Could not apply the selected preferences."),
    PROTECTED(INFO,"Identity","Device password enabled."),
    BACKUP_OK(INFO,"Identity","Encrypted backup saved."),
    BACKUP_FAILED(WARN,"Identity","Backup could not be saved."),
    CONTACT_ADDED(INFO,"Contacts","Contact saved."),
    CONTACT_DELETED(INFO,"Contacts","Contact removed."),
    CONTACT_ERROR(WARN,"Contacts","Could not verify or save a contact."),
    LISTENING(INFO,"Local network","Ready to receive direct transfers."),
    PORT_BUSY(WARN,"Local network","Listener port in use. Trying another port."),
    LISTEN_FAILED(ERROR,"Local network","Cannot receive files. Check listener permissions and ports."),
    DISCOVERY_ON(INFO,"Discovery","Nearby discovery started."),
    DISCOVERY_FAILED(ERROR,"Discovery","Nearby discovery could not start."),
    NEARBY_CHANGED(INFO,"Discovery","Nearby device list changed."),
    DIRECTORY_ON(INFO,"Directory","Peer directory started."),
    DIRECTORY_OFF(INFO,"Directory","Peer directory disabled in settings."),
    DIRECTORY_ERROR(WARN,"Directory","Could not start the peer directory."),
    RECORD_INVALID(WARN,"Directory","Rejected an invalid peer announcement."),
    PEER_ADDED(INFO,"Directory","Peer responded to the connection check."),
    PEER_UNAVAILABLE(WARN,"Directory","Peer check failed. Check the host and port."),
    RELAY_OFF(INFO,"Relay","No relay configured. Internet transfers are off."),
    RELAY_START(INFO,"Relay","Connecting to configured relays."),
    RELAY_NEXT(INFO,"Relay","Trying the next available relay."),
    RELAY_NO_MATCH(WARN,"Relay","Could not reach the recipient on a shared relay."),
    RELAY_READY(INFO,"Relay","Connected. Ready for internet transfers."),
    RELAY_RETRY(WARN,"Relay","Connection unavailable. Retrying automatically."),
    RELAY_TLS(ERROR,"Relay","Certificate check failed. Check the hostname and certificate."),
    RELAY_DNS(WARN,"Relay","Cannot resolve the relay hostname. Retrying automatically."),
    RELAY_ADDRESS(ERROR,"Relay","Invalid relay address. Check Settings."),
    SEND_LOCAL(INFO,"Transfer","Connecting to the recipient over the local network."),
    SEND_INTERNET(INFO,"Transfer","Connecting to the recipient through the relay."),
    REQUEST_LOCAL(INFO,"Transfer","Incoming local transfer awaiting approval."),
    REQUEST_RELAY(INFO,"Transfer","Incoming internet transfer awaiting approval."),
    ACCEPTED(INFO,"Transfer","Incoming transfer accepted."),
    SENT(INFO,"Transfer","Recipient verified the file and confirmed delivery."),
    RECEIVED(INFO,"Transfer","File verified and saved."),
    DECLINED(INFO,"Transfer","Incoming transfer declined."),
    OFFLINE(WARN,"Relay","Recipient is offline or busy on this relay."),
    UNAVAILABLE(WARN,"Transfer","Recipient declined or is unavailable."),
    CANCELLED(INFO,"Transfer","Transfer canceled."),
    BUSY(WARN,"Transfer","Transfer limit reached. Try again when a slot is free."),
    TIMEOUT(WARN,"Transfer","Timed out waiting for the other device."),
    NO_SPACE(ERROR,"Storage","Insufficient space in the download folder."),
    ACCESS_DENIED(ERROR,"Storage","Cannot access the file or download folder."),
    WRONG_PEER(ERROR,"Transfer","Recipient identity changed. Verify the fingerprint."),
    INVALID_FILE(ERROR,"Transfer","File verification failed. The download was discarded."),
    NO_RECEIPT(WARN,"Transfer","Recipient did not confirm delivery."),
    RECEIVE_FAILED(ERROR,"Transfer","Incoming transfer failed before delivery."),
    SEND_FAILED(ERROR,"Transfer","Send failed. Check the route and retry."),
    PEERS_UNSAVED(WARN,"Storage","Could not save the recent peer list."),
    PEERS_UNREADABLE(WARN,"Storage","Could not load the recent peer list.");

    final LogLevel level;
    final String source;
    final String message;

    AppEvent(LogLevel level, String source, String message) {
        this.level = level;
        this.source = source;
        this.message = message;
    }

    public void record() { AnonetLogger.getStorage().add(entry()); }
    LogEntry entry() { return new LogEntry(this); }
}
