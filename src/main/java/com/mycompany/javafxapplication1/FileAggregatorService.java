package com.mycompany.javafxapplication1;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.*;
import java.util.zip.CRC32;

public class FileAggregatorService {

    private static final int CHUNK_SIZE = 1024; // 1 KB
    private static final String AES = "AES";

    private final DB db = new DB();
    private final SecretKey secretKey;

    public FileAggregatorService() throws Exception {
        this.secretKey = generateKey();
    }

    /* =========================
       ENCRYPT → CHUNK → STORE
       ========================= */
    public List<byte[]> encryptAndChunk(String fileName, String content) throws Exception {

        byte[] encrypted = encrypt(content.getBytes());
        List<byte[]> chunks = new ArrayList<>();

        int index = 0;
        for (int i = 0; i < encrypted.length; i += CHUNK_SIZE) {

            int end = Math.min(encrypted.length, i + CHUNK_SIZE);
            byte[] chunk = Arrays.copyOfRange(encrypted, i, end);

            long checksum = crc32(chunk);
            storeMetadata(fileName, index, checksum);

            chunks.add(chunk);
            index++;
        }

        return chunks;
    }

    /* =========================
       VALIDATE → REASSEMBLE → DECRYPT
       ========================= */
    public String reconstructFile(String fileName, List<byte[]> chunks) throws Exception {

        ByteBuffer buffer = ByteBuffer.allocate(
                chunks.stream().mapToInt(b -> b.length).sum()
        );

        for (int i = 0; i < chunks.size(); i++) {

            byte[] chunk = chunks.get(i);
            long calculated = crc32(chunk);
            long stored = getStoredChecksum(fileName, i);

            if (calculated != stored) {
                throw new SecurityException("CRC32 validation failed for chunk " + i);
            }

            buffer.put(chunk);
        }

        byte[] decrypted = decrypt(buffer.array());
        return new String(decrypted);
    }

    /* =========================
       AES ENCRYPT / DECRYPT
       ========================= */
    private byte[] encrypt(byte[] data) throws Exception {
        Cipher cipher = Cipher.getInstance(AES);
        cipher.init(Cipher.ENCRYPT_MODE, secretKey);
        return cipher.doFinal(data);
    }

    private byte[] decrypt(byte[] data) throws Exception {
        Cipher cipher = Cipher.getInstance(AES);
        cipher.init(Cipher.DECRYPT_MODE, secretKey);
        return cipher.doFinal(data);
    }

    private SecretKey generateKey() throws Exception {
        KeyGenerator gen = KeyGenerator.getInstance(AES);
        gen.init(128, new SecureRandom());
        return gen.generateKey();
    }

    /* =========================
       CRC32
       ========================= */
    private long crc32(byte[] data) {
        CRC32 crc = new CRC32();
        crc.update(data);
        return crc.getValue();
    }

    /* =========================
       METADATA STORAGE (MySQL)
       ========================= */
    private void storeMetadata(String fileName, int index, long checksum) throws Exception {

        try (Connection conn = db.getMySQLConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "INSERT INTO file_chunks (file_name, chunk_index, checksum) VALUES (?, ?, ?)")
        ) {
            ps.setString(1, fileName);
            ps.setInt(2, index);
            ps.setLong(3, checksum);
            ps.executeUpdate();
        }
    }

    private long getStoredChecksum(String fileName, int index) throws Exception {

        try (Connection conn = db.getMySQLConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT checksum FROM file_chunks WHERE file_name=? AND chunk_index=?")
        ) {
            ps.setString(1, fileName);
            ps.setInt(2, index);

            var rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getLong(1);
            }
        }

        throw new IllegalStateException("Missing metadata for chunk " + index);
    }
}
