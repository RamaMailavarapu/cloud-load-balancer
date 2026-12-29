package com.mycompany.javafxapplication1.sync;

import com.google.gson.Gson;
import java.sql.*;
import java.util.*;

public class RemoteMirrorDAO {

    private final Connection mysqlConn;
    private final Gson gson = new Gson();

    public RemoteMirrorDAO(Connection mysqlConn) {
        this.mysqlConn = mysqlConn;
    }

    public static class FileRow {
        public String uuid;
        public String filename;
        public String owner;
        public long updated_at;
        public int deleted;
    }

    /**
     * Requirement 13 (conflict handling):
     * Apply local UPSERT only if it is NEWER than remote row.
     * Tie-break: if equal timestamp -> keep remote (so local is ignored unless strictly newer).
     *
     * Returns true if applied, false if ignored due to remote newer/equal.
     */
    public boolean upsertFilesFromJsonIfNewer(String json) throws SQLException {
        FileRow row = gson.fromJson(json, FileRow.class);

        // Insert if missing.
        // Update only if incoming.updated_at > current.updated_at
        String sql =
            "INSERT INTO files(uuid, filename, owner, updated_at, deleted) " +
            "VALUES(?,?,?,?,?) " +
            "ON DUPLICATE KEY UPDATE " +
            "filename = IF(VALUES(updated_at) > updated_at, VALUES(filename), filename), " +
            "owner    = IF(VALUES(updated_at) > updated_at, VALUES(owner), owner), " +
            "deleted  = IF(VALUES(updated_at) > updated_at, VALUES(deleted), deleted), " +
            "updated_at = GREATEST(updated_at, VALUES(updated_at))";

        try (PreparedStatement ps = mysqlConn.prepareStatement(sql)) {
            ps.setString(1, row.uuid);
            ps.setString(2, row.filename);
            ps.setString(3, row.owner);
            ps.setLong(4, row.updated_at);
            ps.setInt(5, row.deleted);

            ps.executeUpdate();
        }

        // Determine if it actually applied by comparing remote updated_at
        Long remoteTs = getFilesUpdatedAt(row.uuid);
        return remoteTs != null && remoteTs == row.updated_at && row.deleted == getFilesDeleted(row.uuid);
    }

    /**
     * Requirement 13:
     * Soft delete only if local delete is NEWER than remote row.
     * Returns true if applied, false if ignored (remote newer/equal).
     */
    public boolean softDeleteFileIfNewer(String uuid, long updatedAt) throws SQLException {

        // Insert tombstone if missing, otherwise update only if incoming is newer
        String sql =
            "INSERT INTO files(uuid, filename, owner, updated_at, deleted) " +
            "VALUES(?, '', '', ?, 1) " +
            "ON DUPLICATE KEY UPDATE " +
            "deleted = IF(VALUES(updated_at) > updated_at, 1, deleted), " +
            "updated_at = GREATEST(updated_at, VALUES(updated_at))";

        try (PreparedStatement ps = mysqlConn.prepareStatement(sql)) {
            ps.setString(1, uuid);
            ps.setLong(2, updatedAt);
            ps.executeUpdate();
        }

        Long remoteTs = getFilesUpdatedAt(uuid);
        Integer remoteDel = getFilesDeleted(uuid);
        return remoteTs != null && remoteTs == updatedAt && remoteDel != null && remoteDel == 1;
    }

    public List<FileRow> pullFilesUpdatedAfter(long lastSyncTs) throws SQLException {
        String sql = "SELECT uuid, filename, owner, updated_at, deleted " +
                     "FROM files WHERE updated_at > ? ORDER BY updated_at ASC";
        List<FileRow> rows = new ArrayList<>();
        try (PreparedStatement ps = mysqlConn.prepareStatement(sql)) {
            ps.setLong(1, lastSyncTs);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    FileRow r = new FileRow();
                    r.uuid = rs.getString("uuid");
                    r.filename = rs.getString("filename");
                    r.owner = rs.getString("owner");
                    r.updated_at = rs.getLong("updated_at");
                    r.deleted = rs.getInt("deleted");
                    rows.add(r);
                }
            }
        }
        return rows;
    }

    public String toJson(FileRow row) {
        return gson.toJson(row);
    }

    // --- helpers for conflict logging / applied check ---
    public Long getFilesUpdatedAt(String uuid) throws SQLException {
        try (PreparedStatement ps = mysqlConn.prepareStatement(
                "SELECT updated_at FROM files WHERE uuid=?")) {
            ps.setString(1, uuid);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getLong(1);
            }
        }
        return null;
    }

    private Integer getFilesDeleted(String uuid) throws SQLException {
        try (PreparedStatement ps = mysqlConn.prepareStatement(
                "SELECT deleted FROM files WHERE uuid=?")) {
            ps.setString(1, uuid);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        return null;
    }
}
