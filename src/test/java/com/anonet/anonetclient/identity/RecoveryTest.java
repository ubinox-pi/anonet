/* ANONET • Copyright (c) 2026 Ramjee Prasad. See LICENSE. */
package com.anonet.anonetclient.identity;

import com.anonet.anonetclient.ui.AppSettings;
import java.nio.file.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class RecoveryTest {
    @TempDir Path work;
    @Test void exportedIdentitySurvivesRestart() throws Exception {
        var manager = new IdentityManager(work);
        var phrase = SeedPhrase.generate();
        var id = manager.createFromSeedPhrase(phrase);
        Path chosen = work.resolve("exact-name.safe");
        char[] password = "correct horse test phrase".toCharArray();
        assertEquals(chosen, IdentityBackup.exportIdentity(id,phrase,"Alice",chosen,password));
        assertFalse(Files.readString(chosen).contains(phrase.getMnemonic()));
        assertThrows(IdentityException.class, () -> IdentityBackup.read(chosen,"wrong".toCharArray()));
        var restored = IdentityBackup.read(chosen,password);
        assertEquals("Alice", restored.name());
        manager.restoreFromSeedPhrase(SeedPhrase.generate());
        manager.restoreFromSeedPhrase(restored.phrase());
        assertEquals(id.getFingerprint(),new IdentityManager(work).loadIdentity().getFingerprint());
        assertTrue(Files.exists(work.resolve("identity-previous.json")));
        assertThrows(IdentityException.class, () -> manager.createFromSeedPhrase(SeedPhrase.generate()));
    }

    @Test void refuseMismatchedWordsAndExistingFiles() throws Exception {
        var phrase = SeedPhrase.generate();
        var id = new IdentityManager(work).createFromSeedPhrase(phrase);
        Path backup = Files.writeString(work.resolve("copy"),"keep");
        var password = "long test password".toCharArray();
        assertThrows(IdentityException.class,() -> IdentityBackup.exportIdentity(id,phrase,"Bob",backup,password));
        assertThrows(IdentityException.class,() -> IdentityBackup.exportIdentity(id,SeedPhrase.generate(),"Bob",backup,password));
        assertEquals("keep",Files.readString(backup));
    }

    @Test void partialProfileIsNotANewInstallation() throws Exception {
        Files.writeString(work.resolve("public.key"),"partial");
        IdentityManager manager = new IdentityManager(work);
        assertTrue(manager.identityExists());
        assertThrows(IdentityException.class,manager::loadOrCreateIdentity);
        assertFalse(Files.exists(work.resolve("identity-v2.json")));
    }

    @Test void handleLinkAndFormattedFingerprintRoundTrip() {
        var id = new IdentityManager(work).loadOrCreateIdentity();
        var card = AnonetId.fromLocalIdentity(id,"Alice");
        assertFalse(AnonetId.parse(card.toIdString()).hasKeys());
        assertEquals(card,AnonetId.parseWithKeys(card.toShareableLink(),id.getFormattedFingerprint(),id.getPublicKey()));
        assertThrows(IllegalArgumentException.class, () -> AnonetId.parseWithKeys(card.toIdString(),"0".repeat(64),id.getPublicKey()));
    }

    @Test void deviceLockPersistsAndWrongPasswordDoesNotModifyIt() throws Exception {
        var manager = new IdentityManager(work);
        var id = manager.loadOrCreateIdentity();
        char[] password = "a separate local password".toCharArray();
        manager.protectProfile(id,password);
        var reopened = new IdentityManager(work);
        assertTrue(reopened.requiresPassword());
        var path = work.resolve("identity-v2.json");
        String bytes = Files.readString(path);
        assertFalse(bytes.contains("unlock"));
        assertThrows(IdentityException.class,() -> reopened.loadIdentity("wrong".toCharArray()));
        assertEquals(bytes,Files.readString(path));
        assertEquals(id.getFingerprint(),reopened.loadIdentity(password).getFingerprint());
        var replacement = reopened.restoreFromSeedPhrase(SeedPhrase.generate(),password);
        assertEquals(replacement.getFingerprint(),new IdentityManager(work).loadIdentity(password).getFingerprint());
        assertEquals(bytes,Files.readString(work.resolve("identity-previous.json")));
    }

    @Test void settingsPreserveBackslashesAndClearRelay() {
        var saved = new AppSettings(work);
        saved.setDownloadPath("C:\\Users\\Alice\\Documents");
        saved.setRelay("relay.example.org:443");
        saved.save();
        saved.setRelay("");
        saved.save();
        var reopened = new AppSettings(work);
        reopened.load();
        assertEquals(saved.getDownloadPath(),reopened.getDownloadPath());
        assertEquals("",reopened.getRelay());
    }
}
