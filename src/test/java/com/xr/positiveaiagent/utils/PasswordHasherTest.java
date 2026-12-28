package com.xr.positiveaiagent.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest {

    @Test
    void hashIsBcryptAndMatches() {
        String raw = "password123";
        String hashed = PasswordHasher.hash(raw);
        assertTrue(PasswordHasher.isBcryptHash(hashed));
        assertTrue(PasswordHasher.matches(raw, hashed));
        assertFalse(PasswordHasher.matches("wrong-password", hashed));
        assertFalse(PasswordHasher.needsRehash(hashed));
    }

    @Test
    void samePasswordProducesDifferentHashes() {
        String raw = "password123";
        assertNotEquals(PasswordHasher.hash(raw), PasswordHasher.hash(raw));
    }

    @Test
    void matchesLegacyMd5AndNeedsRehash() {
        String raw = "12345678";
        String legacy = PasswordHasher.legacyMd5(raw);
        assertTrue(PasswordHasher.matches(raw, legacy));
        assertFalse(PasswordHasher.matches("87654321", legacy));
        assertTrue(PasswordHasher.needsRehash(legacy));
        assertFalse(PasswordHasher.isBcryptHash(legacy));
    }
}
