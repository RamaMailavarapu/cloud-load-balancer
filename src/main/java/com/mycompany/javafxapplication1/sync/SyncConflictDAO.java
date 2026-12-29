package com.mycompany.javafxapplication1.sync;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Statement;

public class SyncConflictDAO {

    private final Connection sqliteConn;

    public SyncConflictDAO(Connection sqliteConn) {
        this.sqliteConn = sqliteConn;
    }

    public void ensureSchema() throws Exception {
        try (Statement st = sqliteConn.createStatement()) {
            st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS sync_conflicts (" +
                " id INTEGER PRIMARY KEY AUTOINCREMENT," +
                " table_name TEXT NOT NULL," +
                " row_uuid TEXT NOT NULL," +
                " direction TEXT NOT NULL," +               // LOCAL->REMOTE or REMOTE->LOCAL
                " local_ts INTEGER," +
                " remote_ts INTEGER," +
                " decision TEXT NOT NULL," +                // REMOTE_WINS / LOCAL_WINS / IGNORED_STALE
                " reason TEXT," +
                " created_at INTEGER NOT NULL" +
                ")"
            );
        }
    }

    public void log(String table, String uuid, String direction,
                    Long localTs, Long remoteTs,
                    String decision, String reason) throws Exception {

        String sql =
            "INSERT INTO sync_conflicts(table_name,row_uuid,direction,local_ts,remote_ts,decision,reason,created_at) " +
            "VALUES(?,?,?,?,?,?,?,?)";

        try (PreparedStatement ps = sqliteConn.prepareStatement(sql)) {
            ps.setString(1, table);
            ps.setString(2, uuid);
            ps.setString(3, direction);
            if (localTs == null) ps.setNull(4, java.sql.Types.BIGINT); else ps.setLong(4, localTs);
            if (remoteTs == null) ps.setNull(5, java.sql.Types.BIGINT); else ps.setLong(5, remoteTs);
            ps.setString(6, decision);
            ps.setString(7, reason);
            ps.setLong(8, System.currentTimeMillis());
            ps.executeUpdate();
        }
    }
}
