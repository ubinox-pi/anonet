/*
 * Copyright (c) 2026 Ramjee Prasad
 * Licensed under a custom Non-Commercial, Attribution, Share-Alike License.
 * See the LICENSE file in the project root for full license information.
 *
 * Project: anonet-client
 * Package: com.anonet.anonetclient.identity
 * Created by: Ashish Kushwaha on 02-02-2026 12:35
 * File: IdentityBackup.java
 *
 * This source code is intended for educational and non-commercial purposes only.
 * Redistribution and use in source and binary forms, with or without modification,
 * are permitted provided that the following conditions are met:
 *   - Attribution must be given to the original author.
 *   - The code must be shared under the same license.
 *   - Commercial use is strictly prohibited.
 *
 */

package com.anonet.anonetclient.identity;

import com.anonet.anonetclient.storage.Filesafe;
import com.google.gson.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.*;

/** Password-protected exports. Version 1 JSON is accepted only for recovery. */
public final class IdentityBackup {
    private IdentityBackup() {}
    private static final Base64.Encoder ENCODE = Base64.getEncoder();
    private static final Base64.Decoder DECODE = Base64.getDecoder();
    private static final String FORMAT = "anonet-backup-2";
    private static final int ITERATIONS = 600_000;
    public record Restored(String name, SeedPhrase phrase, LocalIdentity identity) {}

    static Cipher cipher(int mode, char[] password, byte[] salt, byte[] iv, String format)
            throws GeneralSecurityException {
        if (salt.length != 16 || iv.length != 12) throw new GeneralSecurityException("Invalid backup");
        var spec = new PBEKeySpec(password, salt, ITERATIONS, 256);
        try {
            byte[] key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            try {
                Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
                cipher.init(mode, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, iv));
                cipher.updateAAD(format.getBytes(StandardCharsets.UTF_8));
                return cipher;
            } finally {
                Arrays.fill(key, (byte) 0);
            }
        } finally {
            spec.clearPassword();
        }
    }

    public static Path exportIdentity(LocalIdentity active, SeedPhrase phrase, String name, Path path, char[] password) {
        if (password.length < 12) throw new IllegalArgumentException("Use at least 12 characters for the backup password.");
        if (!active.getFingerprint().equals(DeterministicIdentity.deriveFromSeedPhrase(phrase).getFingerprint()))
            throw new IdentityException("Those words do not match the active identity.");
        Username.fromFingerprint(name, active.getFingerprint());
        try {
            JsonObject data = new JsonObject();
            data.addProperty("displayName", name);
            data.addProperty("seedPhrase", phrase.getMnemonic());
            data.addProperty("fingerprint", active.getFingerprint());
            data.addProperty("publicKeyBase64", ENCODE.encodeToString(active.getPublicKey().getEncoded()));
            var random = new SecureRandom();
            byte[] salt = random.generateSeed(16);
            byte[] iv = random.generateSeed(12);
            byte[] ciphertext = cipher(Cipher.ENCRYPT_MODE, password, salt, iv, FORMAT)
                    .doFinal(data.toString().getBytes(StandardCharsets.UTF_8));
            JsonObject file = new JsonObject();
            file.addProperty("version", FORMAT);
            file.addProperty("salt", ENCODE.encodeToString(salt));
            file.addProperty("iv", ENCODE.encodeToString(iv));
            file.addProperty("data", ENCODE.encodeToString(ciphertext));
            Filesafe.write(path, file.toString().getBytes(StandardCharsets.UTF_8), false);
            return path;
        } catch (FileAlreadyExistsException e) {
            throw new IdentityException("That file already exists. Choose a new filename.", e);
        } catch (Exception e) {
            throw new IdentityException("Unable to save backup. Check the destination.", e);
        }
    }

    public static Restored read(Path path, char[] password) {
        try {
            if (Files.size(path) > 65536) throw new IdentityException("Invalid backup length.");
            JsonObject data = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            String version = data.get("version").getAsString();
            if (FORMAT.equals(version)) {
                byte[] bytes = cipher(Cipher.DECRYPT_MODE, password, DECODE.decode(data.get("salt").getAsString()),
                        DECODE.decode(data.get("iv").getAsString()), FORMAT).doFinal(DECODE.decode(data.get("data").getAsString()));
                data = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
                Arrays.fill(bytes, (byte) 0);
            } else if (!"1.0".equals(version) || password.length != 0) {
                throw new IdentityException("For original unprotected backups leave the password empty.");
            }
            SeedPhrase words = SeedPhrase.fromWords(data.get("seedPhrase").getAsString());
            LocalIdentity id = DeterministicIdentity.deriveFromSeedPhrase(words);
            if (!id.getFingerprint().equalsIgnoreCase(data.get("fingerprint").getAsString()) ||
                    !Arrays.equals(id.getPublicKey().getEncoded(), DECODE.decode(data.get("publicKeyBase64").getAsString())))
                throw new IdentityException("Backup identity does not match its recovery words.");
            String name = data.get("displayName").getAsString();
            Username.fromFingerprint(name, id.getFingerprint());
            return new Restored(name, words, id);
        } catch (IdentityException e) {
            throw e;
        } catch (Exception e) {
            throw new IdentityException("Cannot open the backup. Check the file and password.", e);
        }
    }
}
