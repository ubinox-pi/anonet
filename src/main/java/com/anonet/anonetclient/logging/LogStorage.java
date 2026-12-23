/*
 * Copyright (c) 2026 Ramjee Prasad
 * Licensed under a custom Non-Commercial, Attribution, Share-Alike License.
 * See the LICENSE file in the project root for full license information.
 *
 * Project: anonet-client
 * Package: com.anonet.anonetclient.logging
 * Created by: Ashish Kushwaha on 10-02-2026 15:00
 * File: LogStorage.java
 *
 * This source code is intended for educational and non-commercial purposes only.
 * Redistribution and use in source and binary forms, with or without modification,
 * are permitted provided that the following conditions are met:
 *   - Attribution must be given to the original author.
 *   - The code must be shared under the same license.
 *   - Commercial use is strictly prohibited.
 */

package com.anonet.anonetclient.logging;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public final class LogStorage {

    private static final int DEFAULT_MAX_ENTRIES = 10000;

    private final java.util.ArrayDeque<LogEntry> entries;
    private final List<Consumer<LogEntry>> listeners;
    private final int maxEntries;
    private volatile long revision;

    public long revision() { return revision; }

    /** Newest first. Detailed developer messages never enter the UI or its filters. */
    public synchronized List<LogEntry> sessionEvents() {
        var result = new ArrayList<LogEntry>();
        var iterator = entries.descendingIterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            if (entry.isAppEvent()) result.add(entry);
        }
        return List.copyOf(result);
    }


    public static List<LogEntry> matchEvents(List<LogEntry> snapshot, LogLevel exactLevel, String query) {
        var term = query.strip().toLowerCase(java.util.Locale.ROOT);
        return snapshot.stream()
                .filter(LogEntry::isAppEvent)
                .filter(e -> exactLevel == null || e.getLevel() == exactLevel)
                .filter(e -> term.isEmpty() || e.getSource().toLowerCase(java.util.Locale.ROOT).contains(term)
                        || e.getMessage().toLowerCase(java.util.Locale.ROOT).contains(term)
                        || e.getLevel().getLabel().toLowerCase(java.util.Locale.ROOT).contains(term))
                .toList();
    }

    public LogStorage() {
        this(DEFAULT_MAX_ENTRIES);
    }

    public LogStorage(int maxEntries) {
        this.maxEntries = maxEntries;
        this.entries = new java.util.ArrayDeque<>();
        this.listeners = new CopyOnWriteArrayList<>();
    }

    public void add(LogEntry entry) {
        synchronized (this) {
            entries.addLast(entry);
            revision++;
            if (entries.size() > maxEntries) entries.removeFirst();
        }
        notifyListeners(entry);
    }

    public synchronized List<LogEntry> getAll() {
        return Collections.unmodifiableList(new ArrayList<>(entries));
    }

    public List<LogEntry> filter(Predicate<LogEntry> predicate) {
        return getAll().stream()
                .filter(predicate)
                .collect(Collectors.toList());
    }

    public List<LogEntry> filterByLevel(LogLevel minLevel) {
        return filter(e -> e.getLevel().isEnabled(minLevel));
    }

    public List<LogEntry> filterBySource(String source) {
        return filter(e -> e.getSource().equalsIgnoreCase(source));
    }

    public List<LogEntry> filterBySourceContains(String sourcePattern) {
        String pattern = sourcePattern.toLowerCase();
        return filter(e -> e.getSource().toLowerCase().contains(pattern));
    }

    public List<LogEntry> filterByMessage(String messagePattern) {
        String pattern = messagePattern.toLowerCase();
        return filter(e -> e.getMessage().toLowerCase().contains(pattern));
    }

    public List<LogEntry> search(String query, LogLevel minLevel, String sourceFilter) {
        String lowerQuery = query != null ? query.toLowerCase(java.util.Locale.ROOT) : "";
        String lowerSource = sourceFilter != null ? sourceFilter.toLowerCase() : "";

        return getAll().stream()
                .filter(e -> e.getLevel().isEnabled(minLevel))
                .filter(e -> lowerSource.isEmpty() || e.getSource().toLowerCase().contains(lowerSource))
                .filter(e -> lowerQuery.isEmpty() ||
                        e.getMessage().toLowerCase(java.util.Locale.ROOT).contains(lowerQuery) ||
                        e.getSource().toLowerCase(java.util.Locale.ROOT).contains(lowerQuery))
                .collect(Collectors.toList());
    }

    public synchronized void clear() {
        entries.clear();
        revision++;
    }

    public synchronized int size() {
        return entries.size();
    }

    public void addListener(Consumer<LogEntry> listener) {
        listeners.add(listener);
    }

    public void removeListener(Consumer<LogEntry> listener) {
        listeners.remove(listener);
    }

    private void notifyListeners(LogEntry entry) {
        for (Consumer<LogEntry> listener : listeners) {
            try {
                listener.accept(entry);
            } catch (Exception ignored) {
            }
        }
    }

    public List<String> getUniqueSources() {
        return getAll().stream()
                .map(LogEntry::getSource)
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }
}
