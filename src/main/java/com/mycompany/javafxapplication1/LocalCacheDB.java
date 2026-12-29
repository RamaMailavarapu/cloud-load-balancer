package com.mycompany.javafxapplication1;

import java.sql.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class LocalCacheDB {

    private static final String DB_URL = "jdbc:sqlite:local_cache.db";

    public LocalCacheDB() {
        init();
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(DB_URL);
    }

    public void init() {
        try (Connection c = connect();
             Statement st = c.createStatement()) {

            st.execute(
                "CREATE TABLE IF NOT EXISTS session_cache (" +
                " id INTEGER PRIMARY KEY CHECK (id = 1)," +
                " username TEXT," +
                " role TEXT," +
                " last_login_utc TEXT" +
                ")"
            );

            st.execute(
                "CREATE TABLE IF NOT EXISTS file_cache (" +
                " id INTEGER PRIMARY KEY AUTOINCREMENT," +
                " owner_username TEXT NOT NULL," +
                " file_name TEXT NOT NULL," +
                " file_path TEXT," +
                " last_modified_utc TEXT," +
                " shared_by TEXT," +
                " permission TEXT," +
                " cached_at_utc TEXT NOT NULL" +
                ")"
            );

            st.execute(
                "INSERT OR IGNORE INTO session_cache(id) VALUES (1)"
            );

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ================= SESSION CACHE =================

    public void cacheSession(String username, String role) {
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE session_cache SET username=?, role=?, last_login_utc=? WHERE id=1"
             )) {
            ps.setString(1, username);
            ps.setString(2, role);
            ps.setString(3, Instant.now().toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public CachedSession getCachedSession() {
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT username, role, last_login_utc FROM session_cache WHERE id=1"
             );
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                return new CachedSession(
                        rs.getString("username"),
                        rs.getString("role"),
                        rs.getString("last_login_utc")
                );
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return new CachedSession(null, null, null);
    }
    // ================= TEST HELPERS =================

// Used by JUnit tests
public String getCachedRole(String username) {
    CachedSession session = getCachedSession();
    if (session.getUsername() == null) return null;
    if (!session.getUsername().equals(username)) return null;
    return session.getRole();
}

// Used by JUnit tests
public boolean hasCachedSession(String username) {
    CachedSession session = getCachedSession();
    return session.getUsername() != null &&
           session.getUsername().equals(username);
}


    // ================= FILE CACHE =================

    public void cacheFilesForUser(String username, List<FileMeta> files) {
        try (Connection c = connect()) {
            c.setAutoCommit(false);

            PreparedStatement del = c.prepareStatement(
                    "DELETE FROM file_cache WHERE owner_username=?"
            );
            del.setString(1, username);
            del.executeUpdate();

            PreparedStatement ins = c.prepareStatement(
                    "INSERT INTO file_cache " +
                    "(owner_username, file_name, file_path, last_modified_utc, shared_by, permission, cached_at_utc) " +
                    "VALUES (?,?,?,?,?,?,?)"
            );

            String now = Instant.now().toString();
            for (FileMeta f : files) {
                ins.setString(1, username);
                ins.setString(2, f.getFileName());
                ins.setString(3, f.getFilePath());
                ins.setString(4, f.getLastModifiedUtc());
                ins.setString(5, f.getSharedBy());
                ins.setString(6, f.getPermission());
                ins.setString(7, now);
                ins.addBatch();
            }

            ins.executeBatch();
            c.commit();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }


    public List<FileMeta> getCachedFilesForUser(String username) {
        List<FileMeta> list = new ArrayList<>();

        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT file_name, file_path, last_modified_utc, shared_by, permission " +
                     "FROM file_cache WHERE owner_username=?"
             )) {

            ps.setString(1, username);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                list.add(new FileMeta(
                        rs.getString("file_name"),
                        rs.getString("file_path"),
                        rs.getString("last_modified_utc"),
                        rs.getString("shared_by"),
                        rs.getString("permission")
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    // ================= SIMPLE POJOs =================

    public static class CachedSession {
        private final String username;
        private final String role;
        private final String lastLoginUtc;

        public CachedSession(String u, String r, String t) {
            this.username = u;
            this.role = r;
            this.lastLoginUtc = t;
        }

        public String getUsername() { return username; }
        public String getRole() { return role; }
        public String getLastLoginUtc() { return lastLoginUtc; }
    }

    public static class FileMeta {
        private final String fileName;
        private final String filePath;
        private final String lastModifiedUtc;
        private final String sharedBy;
        private final String permission;

        public FileMeta(String fn, String fp, String lm, String sb, String p) {
            this.fileName = fn;
            this.filePath = fp;
            this.lastModifiedUtc = lm;
            this.sharedBy = sb;
            this.permission = p;
        }

        public String getFileName() { return fileName; }
        public String getFilePath() { return filePath; }
        public String getLastModifiedUtc() { return lastModifiedUtc; }
        public String getSharedBy() { return sharedBy; }
        public String getPermission() { return permission; }
    }
}
