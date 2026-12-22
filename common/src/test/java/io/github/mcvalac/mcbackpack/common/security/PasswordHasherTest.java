package io.github.mcvalac.mcbackpack.common.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest {

    @Test
    void aHashMatchesOnlyItsPassword() {
        String hash = PasswordHasher.hash("secret");
        assertTrue(PasswordHasher.verify("secret", hash));
        assertFalse(PasswordHasher.verify("Secret", hash));
        assertFalse(hash.contains("secret"));
        assertNotEquals(hash, PasswordHasher.hash("secret"), "every hash has its own salt");
    }

    /** Written by MCBackpack 2.1.0: the passwords players already set must keep working. */
    @Test
    void aStoredHashStillMatches() {
        String stored = "pbkdf2$120000$Yfjc+MBouV6oMK05f9c2xg==$7q4c2pvvL+sSnQbkBi5UV96V0Y/KZDglUD2iOE+TTxQ=";
        assertTrue(PasswordHasher.verify("secret", stored));
        assertFalse(PasswordHasher.verify("other", stored));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "remote-protected", "pbkdf2$", "pbkdf2$1$not base64$x", "pbkdf2$many$AAAA$AAAA"})
    void aMalformedHashMatchesNothing(String stored) {
        assertFalse(PasswordHasher.verify("secret", stored));
    }
}
