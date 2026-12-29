package com.mycompany.javafxapplication1.sync;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;

public class DatabaseSyncService {

    private final Connection sqliteConn;
    private final Connection mysqlConn;

    private final SyncOutboxDAO outbox;
    private final RemoteMirrorDAO remote;
    private final LocalMirrorDAO local;
    private final SyncConflictDAO conflicts;

    public DatabaseSyncService(Connection sqliteConn, Connection mysqlConn) throws Exception {
        this.sqliteConn = sqliteConn;
        this.mysqlConn = mysqlConn;
        this.outbox = new SyncOutboxDAO(sqliteConn);
        this.remote = new RemoteMirrorDAO(mysqlConn);
        this.local = new LocalMirrorDAO(sqliteConn);
        this.conflicts = new SyncConflictDAO(sqliteConn);

        outbox.ensureSchema();
        ensureSyncStateSchema();
        conflicts.ensureSchema();
    }

    // --- public API ---
    public void syncNow() throws Exception {
        // 1) push local changes → remote (offline-first)
        pushOutbox();

        // 2) pull remote updates → local
        pullRemoteUpdates();
    }

    // --- Step 1: push local outbox to MySQL (conflict-aware LWW) ---
    private void pushOutbox() throws Exception {
        List<SyncRecord> pending = outbox.fetchPending(100);

        for (SyncRecord rec : pending) {
            try {
                boolean applied = true;

                if ("UPSERT".equalsIgnoreCase(rec.operation)) {
                    if ("files".equalsIgnoreCase(rec.tableName)) {
                        applied = remote.upsertFilesFromJsonIfNewer(rec.payloadJson);
                    }
                } else if ("DELETE".equalsIgnoreCase(rec.operation)) {
                    if ("files".equalsIgnoreCase(rec.tableName)) {
                        applied = remote.softDeleteFileIfNewer(rec.rowUuid, rec.updatedAt);
                    }
                }

                // If not applied, it means remote already has newer data -> conflict resolved by REMOTE_WINS
                if (!applied) {
                    Long remoteTs = remote.getFilesUpdatedAt(rec.rowUuid);
                    conflicts.log(
                            rec.tableName,
                            rec.rowUuid,
                            "LOCAL->REMOTE",
                            rec.updatedAt,
                            remoteTs,
                            "REMOTE_WINS",
                            "Remote row is newer or equal timestamp; local change ignored (LWW)"
                    );
                }

                outbox.markDone(rec.id);

            } catch (Exception e) {
                outbox.markFailed(rec.id);
                conflicts.log(
                        rec.tableName,
                        rec.rowUuid,
                        "LOCAL->REMOTE",
                        rec.updatedAt,
                        null,
                        "FAILED",
                        "Push failed: " + e.getClass().getSimpleName() + " - " + e.getMessage()
                );
            }
        }
    }

    // --- Step 2: pull remote updates into SQLite (conflict-aware LWW) ---
    private void pullRemoteUpdates() throws Exception {
        long lastSync = getLastSyncTs();

        List<RemoteMirrorDAO.FileRow> updates = remote.pullFilesUpdatedAfter(lastSync);
        long maxTs = lastSync;

        sqliteConn.setAutoCommit(false);
        try {
            for (RemoteMirrorDAO.FileRow row : updates) {
                LocalMirrorDAO.ApplyResult res = local.upsertFileFromRemote(row);

                if (res == LocalMirrorDAO.ApplyResult.IGNORED_LOCAL_NEWER) {
                    // Local newer -> LOCAL_WINS (it will be pushed by outbox next sync)
                    Long localTs = local.getLocalUpdatedAtPublic(row.uuid);
                    conflicts.log(
                            "files",
                            row.uuid,
                            "REMOTE->LOCAL",
                            localTs,
                            row.updated_at,
                            "LOCAL_WINS",
                            "Local row is newer; remote update ignored (LWW)"
                    );
                }

                if (row.updated_at > maxTs) maxTs = row.updated_at;
            }

            setLastSyncTs(maxTs);
            sqliteConn.commit();
        } catch (Exception e) {
            sqliteConn.rollback();
            throw e;
        } finally {
            sqliteConn.setAutoCommit(true);
        }
    }

    // --- Sync state table in SQLite ---
    private void ensureSyncStateSchema() throws Exception {
        try (Statement st = sqliteConn.createStatement()) {
            st.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS sync_state (" +
                    "id INTEGER PRIMARY KEY CHECK (id=1)," +
                    "last_sync_ts INTEGER NOT NULL" +
                    ")"
            );
            st.executeUpdate("INSERT OR IGNORE INTO sync_state(id,last_sync_ts) VALUES(1,0)");
        }
    }

    private long getLastSyncTs() throws Exception {
        try (PreparedStatement ps = sqliteConn.prepareStatement("SELECT last_sync_ts FROM sync_state WHERE id=1");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getLong(1);
        }
    }

    private void setLastSyncTs(long ts) throws Exception {
        try (PreparedStatement ps = sqliteConn.prepareStatement("UPDATE sync_state SET last_sync_ts=? WHERE id=1")) {
            ps.setLong(1, ts);
            ps.executeUpdate();
        }
    }
}
