/*
 * Copyright (c) 2026 Ramjee Prasad
 * Licensed under a custom Non-Commercial, Attribution, Share-Alike License.
 * See the LICENSE file in the project root for full license information.
 *
 * Project: anonet-client
 * Package: com.anonet.anonetclient.identity
 * Created by: Ashish Kushwaha on 19-01-2026 14:30
 * File: IdentityManager.java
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

import com.anonet.anonetclient.crypto.session.HKDF;
import com.anonet.anonetclient.logging.AnonetLogger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Arrays;
import com.anonet.anonetclient.storage.Filesafe;
import com.google.gson.*;
import java.security.GeneralSecurityException;
import java.security.Signature;
import java.security.InvalidKeyException;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Manages the local user's identity - creation, persistence, and recovery.
 * Supports deterministic key generation from BIP39 seed phrases.
 */
public final class IdentityManager {

    private static final AnonetLogger LOG = AnonetLogger.get(IdentityManager.class);

    private static final String ANONET_DIRECTORY = ".anonet";
    private static final String PRIVATE_KEY_FILE = "private.key";
    private static final String PUBLIC_KEY_FILE = "public.key";
    private static final String SEED_HASH_FILE = "seed.hash";
    private static final String KEY_ALGORITHM = "EC";
    private static final int EC_KEY_SIZE = 256;

    private final Path anonetDirectory;
    private final Path privateKeyPath;
    private final Path publicKeyPath;
    private final Path seedHashPath;

    private final Path profile;

    public IdentityManager() {
        this(Path.of(System.getProperty("user.home"), ANONET_DIRECTORY));
    }

    public IdentityManager(Path dir) {
        anonetDirectory = dir;
        privateKeyPath = dir.resolve(PRIVATE_KEY_FILE);
        publicKeyPath = dir.resolve(PUBLIC_KEY_FILE);
        seedHashPath = dir.resolve(SEED_HASH_FILE);
        profile = dir.resolve("identity-v2.json");
    }

    public boolean identityExists() {
        return Files.exists(profile) || Files.exists(privateKeyPath) || Files.exists(publicKeyPath)
                || Files.exists(seedHashPath) || Files.exists(previous());
    }

    public LocalIdentity loadOrCreateIdentity() {
        return identityExists() ? loadIdentity() : createFromSeedPhrase(SeedPhrase.generate());
    }

    public LocalIdentity createFromSeedPhrase(SeedPhrase phrase) {
        return createFromSeedPhrase(phrase,new char[0]);
    }

    public synchronized LocalIdentity createFromSeedPhrase(SeedPhrase phrase, char[] password) {
        if (identityExists()) throw new IdentityException("A profile exists. Use Restore to change it.");
        return restoreFromSeedPhrase(phrase,password);
    }

    private Path previous() { return profile.resolveSibling("identity-previous.json"); }

    public LocalIdentity restoreFromSeedPhrase(SeedPhrase phrase) {
        return restoreFromSeedPhrase(phrase,new char[0]);
    }

    public synchronized LocalIdentity restoreFromSeedPhrase(SeedPhrase phrase,char[] password) {
        var identity = DeterministicIdentity.deriveFromSeedPhrase(phrase);
        byte[] encoded = encode(identity, hashSeed(phrase.toSeed()));
        if (password.length > 0) encoded = protect(encoded,password);
        try {
            var candidate = unlock(encoded,password);
            if (!identity.getFingerprint().equals(candidate.getFingerprint())) throw new IOException("Verification failed");
            if (Files.exists(profile)) {
                byte[] old = Files.readAllBytes(profile);
                try {
                    if (!locked(old)) read(old);
                    Filesafe.write(previous(), old, true);
                } catch (IdentityException invalid) {
                    Filesafe.write(anonetDirectory.resolve("damaged-" + System.nanoTime() + ".json"), old, false);
                }
            }
            Filesafe.write(profile, encoded, true);
            LocalIdentity saved = loadIdentity(password);
            if (!saved.getFingerprint().equals(identity.getFingerprint())) throw new IOException("Profile changed");
            return saved;
        } catch (IOException e) {
            throw new IdentityException("Unable to save identity. Check the profile folder.", e);
        }
    }

    // The profile supports automatic unlock under this OS account. A portable backup
    // uses an independent password. Never export this bundle as a backup.
    private byte[] encode(LocalIdentity identity, byte[] hash) {
        var data = new JsonObject();
        var base = Base64.getEncoder();
        data.addProperty("version", 2);
        data.addProperty("key", base.encodeToString(encryptPrivateKey(identity.getPrivateKey().getEncoded(), hash)));
        data.addProperty("public", base.encodeToString(identity.getPublicKey().getEncoded()));
        data.addProperty("unlock", base.encodeToString(hash));
        return data.toString().getBytes(StandardCharsets.UTF_8);
    }

    private LocalIdentity read(byte[] bytes) {
        try {
            var data = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
            if (data.get("version").getAsInt() != 2) throw new IOException();
            var base = Base64.getDecoder();
            byte[] decrypted = decryptPrivateKey(base.decode(data.get("key").getAsString()), base.decode(data.get("unlock").getAsString()));
            return checked(decrypted, base.decode(data.get("public").getAsString()));
        } catch (Exception e) {
            throw new IdentityException("Cannot open the profile. Recover it from a verified backup.", e);
        }
    }

    private LocalIdentity checked(byte[] privateBytes, byte[] publicBytes) throws GeneralSecurityException {
        var factory = KeyFactory.getInstance(KEY_ALGORITHM);
        PrivateKey secret = factory.generatePrivate(new PKCS8EncodedKeySpec(privateBytes));
        PublicKey key = factory.generatePublic(new X509EncodedKeySpec(publicBytes));
        Signature proof = Signature.getInstance("SHA256withECDSA");
        proof.initSign(secret);
        proof.update(publicBytes);
        byte[] signature = proof.sign();
        proof.initVerify(key);
        proof.update(publicBytes);
        if (!proof.verify(signature)) throw new InvalidKeyException("Identity key pair does not match");
        return new LocalIdentity(key, secret);
    }

    private static final String LOCKED = "anonet-local-profile-3";

    private boolean locked(byte[] bytes) {
        try {
            var data = JsonParser.parseString(new String(bytes,StandardCharsets.UTF_8)).getAsJsonObject();
            return LOCKED.equals(data.get("version").getAsString());
        } catch (RuntimeException e) { return false; }
    }

    public boolean requiresPassword() {
        try { return Files.exists(profile) && locked(Files.readAllBytes(profile)); }
        catch (IOException e) { throw new IdentityException("Cannot read the active profile.",e); }
    }

    private byte[] protect(byte[] encoded, char[] password) {
        if (password.length < 12) throw new IdentityException("Use at least 12 characters for this device password.");
        try {
            var random = new SecureRandom();
            byte[] salt = random.generateSeed(16);
            byte[] iv = random.generateSeed(12);
            var cipher = IdentityBackup.cipher(Cipher.ENCRYPT_MODE,password,salt,iv,LOCKED);
            var base = Base64.getEncoder();
            var data = new JsonObject();
            data.addProperty("version", LOCKED);
            data.addProperty("salt",base.encodeToString(salt));
            data.addProperty("iv",base.encodeToString(iv));
            data.addProperty("data",base.encodeToString(cipher.doFinal(encoded)));
            return data.toString().getBytes(StandardCharsets.UTF_8);
        } catch (GeneralSecurityException e) {
            throw new IdentityException("Unable to protect the active profile.",e);
        } finally { Arrays.fill(encoded,(byte)0); }
    }

    private LocalIdentity unlock(byte[] bytes,char[] password) {
        if (!locked(bytes)) return read(bytes);
        try {
            var data = JsonParser.parseString(new String(bytes,StandardCharsets.UTF_8)).getAsJsonObject();
            var base = Base64.getDecoder();
            var cipher = IdentityBackup.cipher(Cipher.DECRYPT_MODE,password,
                    base.decode(data.get("salt").getAsString()),base.decode(data.get("iv").getAsString()),LOCKED);
            byte[] plain = cipher.doFinal(base.decode(data.get("data").getAsString()));
            try { return read(plain); }
            finally { Arrays.fill(plain,(byte)0); }
        } catch (Exception e) {
            throw new IdentityException("Cannot unlock this profile. Check the password or restore your identity.",e);
        }
    }

    public synchronized void protectProfile(LocalIdentity active,char[] password) {
        if (requiresPassword()) throw new IdentityException("Profile already protected.");
        if (!active.getFingerprint().equals(loadIdentity().getFingerprint()))
            throw new IdentityException("The active identity has changed. Reopen Anonet.");
        byte[] hash = new byte[32];
        new SecureRandom().nextBytes(hash);
        byte[] protectedBytes = protect(encode(active,hash),password);
        var checked = unlock(protectedBytes,password);
        if (!checked.getFingerprint().equals(active.getFingerprint())) throw new IdentityException("Verification failed.");
        try { Filesafe.write(profile,protectedBytes,true); }
        catch (IOException e) { throw new IdentityException("Could not save the protected profile.",e); }
    }

    public LocalIdentity loadIdentity() { return loadIdentity(new char[0]); }

    public LocalIdentity loadIdentity(char[] password) {
        try {
            if (Files.exists(profile)) return unlock(Files.readAllBytes(profile),password);
            if (Files.exists(previous())) throw new IOException("Active profile missing");
            byte[] secret = Files.readAllBytes(privateKeyPath);
            byte[] key = Files.readAllBytes(publicKeyPath);
            if (Files.exists(seedHashPath)) {
                try {
                    return checked(decryptPrivateKey(secret, Files.readAllBytes(seedHashPath)), key);
                } catch (IdentityException legacy) {
                    // Try a complete legacy PKCS8 parse without mutating either file.
                }
            }
            return checked(secret, key);
        } catch (GeneralSecurityException | IOException e) {
            throw new IdentityException("Incomplete or invalid profile. Restore your original identity.", e);
        }
    }

    public Path getAnonetDirectory() { return anonetDirectory; }

    private byte[] encryptPrivateKey(byte[] pkcs8Bytes, byte[] seedHash) {
        try {
            byte[] aesKey = HKDF.deriveKey(seedHash, "anonet-pk-enc".getBytes(StandardCharsets.UTF_8),
                    "private-key".getBytes(StandardCharsets.UTF_8), 32);
            byte[] nonce = new byte[12];
            new SecureRandom().nextBytes(nonce);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            GCMParameterSpec spec = new GCMParameterSpec(128, nonce);
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(aesKey, "AES"), spec);
            byte[] ciphertext = cipher.doFinal(pkcs8Bytes);

            byte[] result = new byte[nonce.length + ciphertext.length];
            System.arraycopy(nonce, 0, result, 0, nonce.length);
            System.arraycopy(ciphertext, 0, result, nonce.length, ciphertext.length);
            return result;
        } catch (Exception e) {
            throw new IdentityException("Failed to encrypt private key", e);
        }
    }

    private byte[] decryptPrivateKey(byte[] encrypted, byte[] seedHash) {
        try {
            byte[] aesKey = HKDF.deriveKey(seedHash, "anonet-pk-enc".getBytes(StandardCharsets.UTF_8),
                    "private-key".getBytes(StandardCharsets.UTF_8), 32);
            byte[] nonce = Arrays.copyOfRange(encrypted, 0, 12);
            byte[] ciphertext = Arrays.copyOfRange(encrypted, 12, encrypted.length);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            GCMParameterSpec spec = new GCMParameterSpec(128, nonce);
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(aesKey, "AES"), spec);
            return cipher.doFinal(ciphertext);
        } catch (Exception e) {
            throw new IdentityException("Failed to decrypt private key", e);
        }
    }

    private byte[] hashSeed(byte[] seed) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return digest.digest(seed);
        } catch (NoSuchAlgorithmException e) {
            throw new IdentityException("SHA-256 not available", e);
        }
    }
}
