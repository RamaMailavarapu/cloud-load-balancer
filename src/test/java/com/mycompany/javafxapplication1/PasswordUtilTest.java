package com.mycompany.javafxapplication1;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordUtilTest {

    @Test
    void hashPasswordRejectsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                PasswordUtil.hashPassword(null)
        );
    }

    @Test
    void hashPasswordRejectsEmptyString() {
        assertThrows(IllegalArgumentException.class, () ->
                PasswordUtil.hashPassword("")
        );
    }

    @Test
    void hashPasswordProducesConsistentHash() {
        String password = "securePassword123";

        String hash1 = PasswordUtil.hashPassword(password);
        String hash2 = PasswordUtil.hashPassword(password);

        assertNotNull(hash1);
        assertEquals(hash1, hash2);
        assertFalse(hash1.isEmpty());
    }

    @Test
    void hashPasswordProducesDifferentHashesForDifferentPasswords() {
        String hash1 = PasswordUtil.hashPassword("password1");
        String hash2 = PasswordUtil.hashPassword("password2");

        assertNotEquals(hash1, hash2);
    }

    @Test
    void verifyReturnsTrueForCorrectPassword() {
        String password = "mySecret";
        String hash = PasswordUtil.hashPassword(password);

        assertTrue(PasswordUtil.verify(password, hash));
    }

    @Test
    void verifyReturnsFalseForIncorrectPassword() {
        String password = "mySecret";
        String wrongPassword = "wrongSecret";

        String hash = PasswordUtil.hashPassword(password);

        assertFalse(PasswordUtil.verify(wrongPassword, hash));
    }
}
