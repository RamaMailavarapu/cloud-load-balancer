package com.mycompany.javafxapplication1.sync;

import com.google.gson.Gson;
import java.sql.*;

public class LocalMirrorDAO {

    private final Connection sqliteConn;
    private final Gson gson = new Gson();

    public enum ApplyResult {
        APPLIED,
        IGNORED_LOCAL_NEWER
    }

    public LocalMirrorDAO(Connection sqliteConn) {
        this.sqliteConn = sqliteConn;
    }

    /**
     * Conflict strategy (Requirement 13):
     * - Last-write-wins by updated_at
     * - If timestamps equal -> REMOTE wins (>=)
     * - Apply is atomic via SQLite DO UPDATE ... WHERE clause
     */
    public ApplyResult upsertFileFromRemote(RemoteMirrorDAO.FileRow row) throws SQLException {

        String sql =
            "INSERT INTO files(uuid, filename, owner, updated_at, deleted) VALUES(?,?,?,?,?) " +
            "ON CONFLICT(uuid) DO UPDATE SET " +
            "filename=excluded.filename, owner=excluded.owner, updated_at=excluded.updated_at, deleted=excluded.deleted " +
            "WHERE excluded.updated_at >= files.updated_at";

        try (PreparedStatement ps = sqliteConn.prepareStatement(sql)) {
            ps.setString(1, row.uuid);
            ps.setString(2, row.filename);
            ps.setString(3, row.owner);
            ps.setLong(4, row.updated_at);
            ps.setInt(5, row.deleted);

            int affected = ps.executeUpdate();
            // affected==1 means insert or update applied, affected==0 means ignored (local newer)
            return affected == 0 ? ApplyResult.IGNORED_LOCAL_NEWER : ApplyResult.APPLIED;
        }
    }

    // used by DatabaseSyncService logging
    public Long getLocalUpdatedAtPublic(String uuid) throws SQLException {
        return getLocalUpdatedAt(uuid);
    }

    private Long getLocalUpdatedAt(String uuid) throws SQLException {
        try (PreparedStatement ps = sqliteConn.prepareStatement(
                "SELECT updated_at FROM files WHERE uuid=?")) {
            ps.setString(1, uuid);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getLong(1);
            }
        }
        return null;
    }
}
