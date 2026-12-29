package com.mycompany.javafxapplication1.partition;

import junit.framework.TestCase;
import java.util.Arrays;

public class AESUtilTest extends TestCase {

    public AESUtilTest(String testName) {
        super(testName);
    }

    /**
     * Test encrypt() produces valid encrypted chunk
     */
    public void testEncrypt() throws Exception {
        byte[] plaintext = "HELLO_SECURE_WORLD".getBytes();
        int length = plaintext.length;

        AESUtil.EncryptedChunk chunk = AESUtil.encrypt(plaintext, length);

        assertNotNull(chunk);
        assertNotNull(chunk.iv);
        assertNotNull(chunk.ciphertext);
        assertEquals(length, chunk.originalLength);

        // GCM IV should be 12 bytes
        assertEquals(12, chunk.iv.length);

        // Ciphertext must differ from plaintext
        assertFalse(Arrays.equals(plaintext, chunk.ciphertext));
    }

    /**
     * Test decrypt() restores original plaintext
     */
    public void testEncryptDecryptRoundTrip() throws Exception {
        byte[] plaintext = "CONFIDENTIAL_DATA_123".getBytes();

        AESUtil.EncryptedChunk chunk =
                AESUtil.encrypt(plaintext, plaintext.length);

        byte[] decrypted =
                AESUtil.decrypt(chunk.iv, chunk.ciphertext);

        assertNotNull(decrypted);
        assertEquals(plaintext.length, decrypted.length);
        assertTrue(Arrays.equals(plaintext, decrypted));
    }

    /**
     * Test encryption with partial length
     */
    public void testPartialLengthEncryption() throws Exception {
        byte[] plaintext = "PARTIAL_PAYLOAD_TEST".getBytes();
        int length = 7; // encrypt only first 7 bytes

        AESUtil.EncryptedChunk chunk =
                AESUtil.encrypt(plaintext, length);

        byte[] decrypted =
                AESUtil.decrypt(chunk.iv, chunk.ciphertext);

        byte[] expected = Arrays.copyOf(plaintext, length);

        assertTrue(Arrays.equals(expected, decrypted));
    }
}
