package com.mycompany.javafxapplication1.sync;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SyncOutboxDAO {

    private final Connection sqliteConn;

    public SyncOutboxDAO(Connection sqliteConn) {
        this.sqliteConn = sqliteConn;
    }

    public void ensureSchema() throws SQLException {
        try (Statement st = sqliteConn.createStatement()) {
            st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS sync_outbox (" +
                " id INTEGER PRIMARY KEY AUTOINCREMENT," +
                " table_name TEXT NOT NULL," +
                " row_uuid TEXT NOT NULL," +
                " operation TEXT NOT NULL," +
                " payload_json TEXT," +
                " updated_at INTEGER NOT NULL," +
                " status TEXT NOT NULL DEFAULT 'PENDING'," +
                " retries INTEGER NOT NULL DEFAULT 0" +
                ")"
            );
        }
    }

    public void enqueueUpsert(String table, String uuid, String payloadJson, long updatedAt) throws SQLException {
        enqueue(table, uuid, "UPSERT", payloadJson, updatedAt);
    }

    public void enqueueDelete(String table, String uuid, long updatedAt) throws SQLException {
        enqueue(table, uuid, "DELETE", null, updatedAt);
    }

    private void enqueue(String table, String uuid, String op, String payloadJson, long updatedAt) throws SQLException {
        String sql = "INSERT INTO sync_outbox(table_name,row_uuid,operation,payload_json,updated_at,status,retries) " +
                     "VALUES(?,?,?,?,?,'PENDING',0)";
        try (PreparedStatement ps = sqliteConn.prepareStatement(sql)) {
            ps.setString(1, table);
            ps.setString(2, uuid);
            ps.setString(3, op);
            ps.setString(4, payloadJson);
            ps.setLong(5, updatedAt);
            ps.executeUpdate();
        }
    }

    public List<SyncRecord> fetchPending(int limit) throws SQLException {
        String sql = "SELECT id, table_name, row_uuid, operation, payload_json, updated_at, status, retries " +
                     "FROM sync_outbox WHERE status='PENDING' ORDER BY id ASC LIMIT ?";
        List<SyncRecord> list = new ArrayList<>();
        try (PreparedStatement ps = sqliteConn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new SyncRecord(
                        rs.getLong("id"),
                        rs.getString("table_name"),
                        rs.getString("row_uuid"),
                        rs.getString("operation"),
                        rs.getString("payload_json"),
                        rs.getLong("updated_at"),
                        rs.getString("status"),
                        rs.getInt("retries")
                    ));
                }
            }
        }
        return list;
    }

    public void markDone(long outboxId) throws SQLException {
        try (PreparedStatement ps = sqliteConn.prepareStatement(
                "UPDATE sync_outbox SET status='DONE' WHERE id=?")) {
            ps.setLong(1, outboxId);
            ps.executeUpdate();
        }
    }

    public void markFailed(long outboxId) throws SQLException {
        try (PreparedStatement ps = sqliteConn.prepareStatement(
                "UPDATE sync_outbox SET status='FAILED', retries=retries+1 WHERE id=?")) {
            ps.setLong(1, outboxId);
            ps.executeUpdate();
        }
    }
}
