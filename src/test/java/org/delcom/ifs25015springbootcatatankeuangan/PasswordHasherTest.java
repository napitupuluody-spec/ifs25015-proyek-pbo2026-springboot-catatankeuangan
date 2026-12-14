package org.delcom.ifs25015springbootcatatankeuangan;

import org.delcom.ifs25015springbootcatatankeuangan.domain.PasswordHasher;
import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest {

    @Test
    void hashesAreSaltedSelfDescribingAndVerifiable() {
        String first = PasswordHasher.hash("rahasia123");
        String second = PasswordHasher.hash("rahasia123");

        assertNotEquals(first, second, "salt acak harus menghasilkan hash berbeda");
        String[] parts = first.split("\\$");
        assertEquals(4, parts.length);
        assertEquals(PasswordHasher.DEFAULT_ALGORITHM, parts[0]);
        assertEquals("210000", parts[1]);
        assertEquals(16, Base64.getDecoder().decode(parts[2]).length);
        assertEquals(32, Base64.getDecoder().decode(parts[3]).length);
        assertTrue(first.length() < 255, "harus muat di kolom VARCHAR(255)");
        assertFalse(first.contains("rahasia123"));

        assertTrue(PasswordHasher.matches("rahasia123", first));
        assertTrue(PasswordHasher.matches("rahasia123", second));
        assertFalse(PasswordHasher.matches("salah", first));
        assertFalse(PasswordHasher.matches("Rahasia123", first));
    }

    @Test
    void matchesRejectsNullAndMalformedHashes() {
        String valid = PasswordHasher.hash("rahasia123");
        String[] parts = valid.split("\\$");

        assertFalse(PasswordHasher.matches(null, valid));
        assertFalse(PasswordHasher.matches("rahasia123", null));
        assertFalse(PasswordHasher.matches("rahasia123", ""));
        assertFalse(PasswordHasher.matches("rahasia123", "bukan-hash"));
        assertFalse(PasswordHasher.matches("rahasia123", parts[0] + "$" + parts[1] + "$" + parts[2]));
        assertFalse(PasswordHasher.matches("rahasia123", parts[0] + "$abc$" + parts[2] + "$" + parts[3]));
        assertFalse(PasswordHasher.matches("rahasia123", parts[0] + "$0$" + parts[2] + "$" + parts[3]));
        assertFalse(PasswordHasher.matches("rahasia123", parts[0] + "$1000$%%%$" + parts[3]));
        assertFalse(PasswordHasher.matches("rahasia123", "NO-SUCH-ALG$1000$" + parts[2] + "$" + parts[3]));
        // the old unsalted SHA-256 format must never be accepted
        assertFalse(PasswordHasher.matches("rahasia123",
                "0a1b2c3d4e5f60718293a4b5c6d7e8f90a1b2c3d4e5f60718293a4b5c6d7e8f9"));
    }

    @Test
    void hashRejectsNullPasswordAndUnknownAlgorithm() {
        assertThrows(IllegalArgumentException.class, () -> PasswordHasher.hash(null));
        assertThrows(IllegalStateException.class, () -> PasswordHasher.hash("abc", "NO-SUCH-ALG"));
    }
}
