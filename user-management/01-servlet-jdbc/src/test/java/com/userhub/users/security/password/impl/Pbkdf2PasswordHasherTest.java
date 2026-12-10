package com.userhub.users.security.password.impl;

import com.userhub.users.security.password.PasswordHasher;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Pbkdf2PasswordHasherTest {

    private final PasswordHasher hasher = new Pbkdf2PasswordHasher(1_000);

    @Test
    void matchesTheRightPasswordOnly() {
        String stored = hasher.hash("change-me-123");

        assertTrue(hasher.matches("change-me-123", stored));
        assertFalse(hasher.matches("change-me-124", stored));
        assertFalse(hasher.matches("CHANGE-ME-123", stored));
        assertFalse(hasher.matches("", stored));
        assertFalse(hasher.matches(null, stored));
    }

    @Test
    void storedFormatIsSelfDescribingAndNeverContainsThePassword() {
        String stored = hasher.hash("change-me-123");
        String[] parts = stored.split("\\$");

        assertEquals(4, parts.length);
        assertEquals("pbkdf2_sha256", parts[0]);
        assertEquals("1000", parts[1]);
        assertFalse(stored.contains("change-me-123"));
    }

    @Test
    void samePasswordGivesDifferentHashesBecauseOfTheSalt() {
        assertNotEquals(hasher.hash("same-pass-1"), hasher.hash("same-pass-1"));
    }

    @Test
    void oldHashesStillVerifyAfterRaisingIterations() {
        String oldHash = new Pbkdf2PasswordHasher(500).hash("change-me-123");
        Pbkdf2PasswordHasher stronger = new Pbkdf2PasswordHasher(1_000);

        assertTrue(stronger.matches("change-me-123", oldHash));
        assertTrue(stronger.needsRehash(oldHash));
        assertFalse(stronger.needsRehash(stronger.hash("change-me-123")));
    }

    @Test
    void malformedStoredHashesNeverMatch() {
        for (String bad : new String[]{null, "", "plain-text", "bcrypt$10$x$y", "pbkdf2_sha256$abc$AAAA$AAAA",
                "pbkdf2_sha256$1000$!!!$AAAA", "pbkdf2_sha256$1000$AAAA"}) {
            assertFalse(hasher.matches("change-me-123", bad), String.valueOf(bad));
            assertTrue(hasher.needsRehash(bad));
        }
    }

    @Test
    void rejectsEmptyPasswordAndBadSettings() {
        assertThrows(IllegalArgumentException.class, () -> hasher.hash(""));
        assertThrows(IllegalArgumentException.class, () -> hasher.hash(null));
        assertThrows(IllegalArgumentException.class, () -> new Pbkdf2PasswordHasher(0));
    }
}
