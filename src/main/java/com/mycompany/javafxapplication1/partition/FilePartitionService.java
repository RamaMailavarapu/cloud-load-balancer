package com.mycompany.javafxapplication1.partition;

import java.io.*;
import java.sql.*;

public class FilePartitionService {

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("MySQL Driver not found", e);
        }
    }

    private static final int CHUNK_SIZE = 1024 * 1024; // 1MB

    private static final String DB_URL =
            "jdbc:mysql://cwk-mysql:3306/file_partition_db?useSSL=false&serverTimezone=UTC";
    private static final String DB_USER = "cwkapp";
    private static final String DB_PASS = System.getenv().getOrDefault("MYSQL_PASSWORD", "");

    private final ChunkStorage storage;

    public FilePartitionService(ChunkStorage storage) {
        this.storage = storage;
    }

    // =========================================================
    // STORE FILE (encrypt + chunk + store in SAME container)
    // =========================================================
    public void storeFile(File file, String owner) throws Exception {

        if (file == null || !file.exists()) {
            throw new IllegalArgumentException("File not found");
        }

        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {
            conn.setAutoCommit(false);

            int fileId = insertFileRow(conn, file.getName(), owner);
            int chunkIndex = 0;

            try (InputStream in = new FileInputStream(file)) {
                byte[] buffer = new byte[CHUNK_SIZE];
                int bytesRead;

                while ((bytesRead = in.read(buffer)) != -1) {

                    long crc = CRC32Util.compute(buffer, bytesRead);
                    AESUtil.EncryptedChunk enc = AESUtil.encrypt(buffer, bytesRead);

                    // store encrypted chunk in SAME container
                    ChunkStorage.ChunkLocation loc =
                            storage.put(fileId, chunkIndex, enc.ciphertext);

                    // store metadata + location in DB
                    insertChunkRow(
                            conn,
                            fileId,
                            chunkIndex,
                            crc,
                            enc.originalLength,
                            enc.iv,
                            new byte[0],        // encrypted_data not used
                            loc.node,
                            loc.path
                    );

                    chunkIndex++;
                }
            }

            updateTotalChunks(conn, fileId, chunkIndex);
            conn.commit();

            System.out.println("✅ File stored securely. file_id=" + fileId +
                    ", chunks=" + chunkIndex);
        }
    }

    // =========================================================
    // RETRIEVE FILE (read from container filesystem)
    // =========================================================
    public void retrieveFile(int fileId, File destination) throws Exception {

        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {

            String sql =
                    "SELECT chunk_index, crc32, original_len, iv, storage_node, storage_path " +
                    "FROM file_chunks WHERE file_id=? ORDER BY chunk_index";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, fileId);

                try (ResultSet rs = ps.executeQuery();
                     OutputStream out = new FileOutputStream(destination)) {

                    while (rs.next()) {

                        long storedCRC = rs.getLong("crc32");
                        int originalLen = rs.getInt("original_len");
                        byte[] iv = rs.getBytes("iv");

                        String node = rs.getString("storage_node");
                        String path = rs.getString("storage_path");

                        byte[] ciphertext =
                                storage.get(new ChunkStorage.ChunkLocation(node, path));

                        byte[] plain = AESUtil.decrypt(iv, ciphertext);

                        if (plain.length != originalLen) {
                            throw new SecurityException("Length mismatch at chunk " +
                                    rs.getInt("chunk_index"));
                        }

                        long calcCRC = CRC32Util.compute(plain);
                        if (storedCRC != calcCRC) {
                            throw new SecurityException("CRC mismatch at chunk " +
                                    rs.getInt("chunk_index"));
                        }

                        out.write(plain);
                    }
                }
            }
        }

        System.out.println("✅ File reconstructed successfully at: " +
                destination.getAbsolutePath());
    }

    // =========================================================
    // DB HELPERS
    // =========================================================
    private int insertFileRow(Connection conn, String filename, String owner)
            throws Exception {

        String sql =
                "INSERT INTO files (filename, owner, total_chunks, encrypted) " +
                "VALUES (?, ?, ?, ?)";

        try (PreparedStatement ps =
                     conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, filename);
            ps.setString(2, owner);
            ps.setInt(3, 0);
            ps.setBoolean(4, true);
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private void insertChunkRow(Connection conn,
                                int fileId,
                                int idx,
                                long crc,
                                int originalLen,
                                byte[] iv,
                                byte[] enc,
                                String storageNode,
                                String storagePath)
            throws Exception {

        String sql =
                "INSERT INTO file_chunks " +
                "(file_id, chunk_index, crc32, original_len, iv, encrypted_data, storage_node, storage_path) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, fileId);
            ps.setInt(2, idx);
            ps.setLong(3, crc);
            ps.setInt(4, originalLen);
            ps.setBytes(5, iv);
            ps.setBytes(6, enc); // empty
            ps.setString(7, storageNode);
            ps.setString(8, storagePath);
            ps.executeUpdate();
        }
    }

    private void updateTotalChunks(Connection conn, int fileId, int total)
            throws Exception {

        try (PreparedStatement ps =
                     conn.prepareStatement(
                             "UPDATE files SET total_chunks=? WHERE file_id=?")) {

            ps.setInt(1, total);
            ps.setInt(2, fileId);
            ps.executeUpdate();
        }
    }
}
