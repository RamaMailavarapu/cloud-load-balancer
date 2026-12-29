package com.mycompany.javafxapplication1.partition;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.util.Arrays;

public class AESUtil {

    // ✅ 16 bytes = AES-128
    private static final byte[] KEY = Arrays.copyOf(System.getenv().getOrDefault("CHUNK_ENCRYPTION_KEY", "local-demo-key").getBytes(), 16);
    private static final SecureRandom RNG = new SecureRandom();

    // GCM settings
    private static final int IV_LEN = 12;       // recommended for GCM
    private static final int TAG_BITS = 128;

    public static EncryptedChunk encrypt(byte[] plaintext, int length) throws Exception {
        byte[] iv = new byte[IV_LEN];
        RNG.nextBytes(iv);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(KEY, "AES"), new GCMParameterSpec(TAG_BITS, iv));

        byte[] slice = Arrays.copyOf(plaintext, length);
        byte[] ciphertext = cipher.doFinal(slice);

        return new EncryptedChunk(iv, ciphertext, length);
    }

    public static byte[] decrypt(byte[] iv, byte[] ciphertext) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(KEY, "AES"), new GCMParameterSpec(TAG_BITS, iv));
        return cipher.doFinal(ciphertext);
    }

    public static final class EncryptedChunk {
        public final byte[] iv;
        public final byte[] ciphertext;
        public final int originalLength;

        public EncryptedChunk(byte[] iv, byte[] ciphertext, int originalLength) {
            this.iv = iv;
            this.ciphertext = ciphertext;
            this.originalLength = originalLength;
        }
    }
}
