/*
 * Copyright (c) 2026 Ramjee Prasad
 * Licensed under a custom Non-Commercial, Attribution, Share-Alike License.
 * See the LICENSE file in the project root for full license information.
 *
 * Project: anonet-client
 * Package: com.anonet.anonetclient.ui
 * Created by: Ashish Kushwaha on 10-02-2026 13:00
 * File: AppSettings.java
 *
 * This source code is intended for educational and non-commercial purposes only.
 * Redistribution and use in source and binary forms, with or without modification,
 * are permitted provided that the following conditions are met:
 *   - Attribution must be given to the original author.
 *   - The code must be shared under the same license.
 *   - Commercial use is strictly prohibited.
 */

package com.anonet.anonetclient.ui;

import com.anonet.anonetclient.storage.Filesafe;
import com.anonet.anonetclient.relay.RelayDialer;
import com.google.gson.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public final class AppSettings {
    private final Path path;
    private JsonObject values = new JsonObject();

    public AppSettings() { this(Path.of(System.getProperty("user.home"), ".anonet")); }
    public AppSettings(Path profile) { path = profile.resolve("settings.json"); }

    public void load() {
        if (!Files.exists(path)) return;
        try {
            values = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
        } catch (Exception e) {
            throw new IllegalStateException("Cannot read settings.json. The identity has been left unchanged.", e);
        }
    }

    public AppSettings copy() {
        AppSettings result = new AppSettings(path.getParent());
        result.values = values.deepCopy();
        return result;
    }

    public void save() {
        setRelays(getRelays());
        try {
            Filesafe.write(path, values.toString().getBytes(StandardCharsets.UTF_8), true);
        } catch (IOException e) { throw new IllegalStateException("Could not save preferences. Check folder permissions.", e); }
    }

    private String value(String key, String fallback) {
        var v = values.get(key);
        return v != null && v.isJsonPrimitive() ? v.getAsString() : fallback;
    }

    public boolean isAutoStartDht() { return Boolean.parseBoolean(value("autoStartDht", "true")); }
    public void setAutoStartDht(boolean value) { values.addProperty("autoStartDht", value); }
    public boolean isShowNotifications() { return Boolean.parseBoolean(value("showNotifications","true")); }
    public void setShowNotifications(boolean value) { values.addProperty("showNotifications",value); }
    public int getMaxConnections() {
        try { return Math.clamp(Integer.parseInt(value("maxConnections", "5")), 1, 16); }
        catch (NumberFormatException e) { return 5; }
    }
    public void setMaxConnections(int value) { values.addProperty("maxConnections",Math.clamp(value, 1, 16)); }
    public String getTheme() { return value("theme","Light").startsWith("Dark") ? "Dark" : "Light"; }
    public void setTheme(String value) { values.addProperty("theme",value); }
    public String getDownloadPath() { return value("downloadPath", path.getParent().resolve("downloads").toString()); }
    public void setDownloadPath(String value) { values.addProperty("downloadPath",value); }
    public String getDisplayName() {
        String displayName = value("displayName","anon");
        return displayName.matches("[a-zA-Z0-9_-]{1,32}") ? displayName : "anon";
    }
    public void setDisplayName(String value) { values.addProperty("displayName",value); }
    /** An explicit empty array overrides both the old setting and the environment. */
    public List<String> getRelays() {
        var entries = new LinkedHashSet<String>();
        var saved = values.get("internetRelays");
        if (saved != null && saved.isJsonArray()) {
            for (var item : saved.getAsJsonArray())
                if (item.isJsonPrimitive()) entries.add(item.getAsString().strip());
        } else if (values.has("internetRelay")) {
            entries.add(value("internetRelay","").strip());
        } else {
            Collections.addAll(entries, System.getenv().getOrDefault("ANONET_RELAY","").split("[,\\s]+"));
        }
        return entries.stream().filter(s -> !s.isBlank()).map(s -> {
            try { return RelayDialer.Endpoint.parse(s).address(); }
            catch (IllegalArgumentException invalid) { return s; } // Keep visible for repair.
        }).distinct().toList();
    }

    public void setRelays(Collection<String> addresses) {
        var list = new JsonArray();
        addresses.stream().map(s -> RelayDialer.Endpoint.parse(s).address()).distinct().forEach(list::add);
        values.add("internetRelays",list);
        values.remove("internetRelay");
    }

    public String getRelay() { return getRelays().stream().findFirst().orElse(""); }
    public void setRelay(String value) { setRelays(value.isBlank() ? List.of() : List.of(value)); }
}
