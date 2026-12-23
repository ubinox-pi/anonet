/* ANONET • Copyright (c) 2026 Ramjee Prasad. See LICENSE. */
package com.anonet.anonetclient.contacts;

import com.anonet.anonetclient.identity.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;

class ContactPersistenceTest {
    private static Contact add(ContactManager book, String name) throws Exception {
        var me = DeterministicIdentity.deriveFromSeedPhrase(SeedPhrase.generate());
        var id = AnonetId.fromLocalIdentity(me,name);
        return book.addContact(name,id.getFullUsername(),me.getFingerprint(),me.getPublicKey());
    }

    @Test void cardAndFavoriteSurviveReload(@TempDir Path profile) throws Exception {
        var book = new ContactManager(profile);
        add(book,"Alice");
        var bob = add(book,"Bob");
        book.setFavorite(bob,true);
        var saved = new ContactManager(profile);
        saved.load();
        assertEquals(bob.getFingerprint(),saved.getSortedContacts().getFirst().getFingerprint());
        var serializer = new ContactExporter();
        var card = serializer.importFromShareableFormat(serializer.exportToShareableFormat(bob));
        assertEquals(bob.getFingerprint(),card.getFingerprint());
        assertEquals(bob.getPublicKey(),card.getPublicKey());
    }

    @Test void failedWriteKeepsBookIntact(@TempDir Path profile) throws Exception {
        var book = new ContactManager(profile);
        var person = add(book,"Alice");
        Files.move(profile.resolve("contacts.json"),profile.resolve("old"));
        Files.createDirectory(profile.resolve("contacts.json"));
        assertThrows(ContactException.class,() -> book.removeContact(person));
        assertThrows(ContactException.class,() -> book.setFavorite(person,true));
        assertFalse(person.isFavorite());
        assertEquals(1,book.getAllContacts().size());
    }
}
