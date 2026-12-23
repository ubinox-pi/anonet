/*
 * Copyright (c) 2026 Ramjee Prasad
 * Licensed under a custom Non-Commercial, Attribution, Share-Alike License.
 * See the LICENSE file in the project root for full license information.
 *
 * Project: anonet-client
 * Package: com.anonet.anonetclient.contacts
 * Created by: Ashish Kushwaha on 10-02-2026 12:00
 * File: ContactStorage.java
 *
 * This source code is intended for educational and non-commercial purposes only.
 * Redistribution and use in source and binary forms, with or without modification,
 * are permitted provided that the following conditions are met:
 *   - Attribution must be given to the original author.
 *   - The code must be shared under the same license.
 *   - Commercial use is strictly prohibited.
 */

package com.anonet.anonetclient.contacts;

import com.anonet.anonetclient.storage.Filesafe;
import com.google.gson.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.security.KeyFactory;
import java.security.spec.X509EncodedKeySpec;

public final class ContactStorage {
    private final Path file;

    public ContactStorage(Path dir) { file = dir.resolve("contacts.json"); }

    public void save(List<Contact> contacts) throws ContactException {
        var list = new JsonArray();
        for (Contact c : contacts) {
            JsonObject entry = new JsonObject();
            entry.addProperty("username", c.getUsername());
            entry.addProperty("displayName", c.getDisplayName());
            entry.addProperty("fingerprint", c.getFingerprint());
            entry.addProperty("publicKey", Base64.getEncoder().encodeToString(c.getPublicKey().getEncoded()));
            entry.addProperty("favorite", c.isFavorite());
            entry.addProperty("lastSeen", c.getLastSeen());
            entry.addProperty("addedAt", c.getAddedAt());
            entry.addProperty("notes", c.getNotes());
            list.add(entry);
        }
        try {
            Filesafe.write(file, list.toString().getBytes(StandardCharsets.UTF_8), true);
        } catch (Exception e) { throw new ContactException("Could not save contacts", e); }
    }

    public List<Contact> load() throws ContactException {
        List<Contact> result = new ArrayList<>();
        if (!Files.exists(file)) return result;
        try {
            var factory = KeyFactory.getInstance("EC");
            for (var element : JsonParser.parseString(Files.readString(file)).getAsJsonArray()) {
                var row = element.getAsJsonObject();
                var spec = new X509EncodedKeySpec(Base64.getDecoder().decode(row.get("publicKey").getAsString()));
                var contact = new Contact(row.get("displayName").getAsString(), row.get("username").getAsString(),
                        row.get("fingerprint").getAsString(), factory.generatePublic(spec), row.get("addedAt").getAsLong(),
                        row.get("lastSeen").getAsLong(), row.get("favorite").getAsBoolean(), row.get("notes").getAsString());
                if (!result.contains(contact)) result.add(contact);
            }
            return result;
        } catch (Exception e) { throw new ContactException("Unable to verify contacts.json. The original file has been preserved.", e); }
    }
}
