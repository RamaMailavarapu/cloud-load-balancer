package com.mycompany.javafxapplication1;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.sql.*;
import java.time.Instant;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * AuditLogger:
 * - Always logs to console
 * - Logs to its OWN SQLite DB file: audit_logs.db  (prevents locking comp20081.db)
 * - Optional: can also write to MySQL if enabled
 */
public final class AuditLogger {

    private static final Logger JUL = Logger.getLogger(AuditLogger.class.getName());
    private static final AuditLogger INSTANCE = new AuditLogger();

    // IMPORTANT: separate DB file to avoid locking your main SQLite
    private static final String SQLITE_URL = "jdbc:sqlite:audit_logs.db";

    private volatile boolean mysqlEnabled = false;
    private String mysqlUrl;
    private String mysqlUser;
    private String mysqlPass;

    private AuditLogger() {}

    public static void init() {
        INSTANCE.ensureSqliteTable();
    }

    public static AuditLogger get() {
        return INSTANCE;
    }

    // Optional MySQL logging
    public static void enableMySQL(String url, String user, String pass) {
        INSTANCE.mysqlUrl = url;
        INSTANCE.mysqlUser = user;
        INSTANCE.mysqlPass = pass;
        INSTANCE.mysqlEnabled = true;
        INSTANCE.ensureMySqlTable();
    }

    // -----------------------
    // Public log helpers
    // -----------------------
    public void info(String actor, String action, String details) {
        log("INFO", actor, action, details, null);
    }

    public void warn(String actor, String action, String details) {
        log("WARN", actor, action, details, null);
    }

    public void error(String actor, String action, String details, Throwable ex) {
        log("ERROR", actor, action, details, ex);
    }

    // -----------------------
    // Core log method
    // -----------------------
    public void log(String level, String actor, String action, String details, Throwable ex) {
        String ts = Instant.now().toString();
        String a = actor == null ? "SYSTEM" : actor;
        String ac = action == null ? "EVENT" : action;
        String d = details == null ? "" : details;

        String line = ts + " | " + level + " | " + a + " | " + ac + " | " + d;
        if (ex != null) line += " | ex=" + ex.getClass().getSimpleName();

        // Always console
        if ("ERROR".equalsIgnoreCase(level)) {
            JUL.log(Level.SEVERE, line, ex);
        } else if ("WARN".equalsIgnoreCase(level)) {
            JUL.warning(line);
        } else {
            JUL.info(line);
        }

        // Write to SQLite (separate audit_logs.db)
        try {
            insertAuditSqlite(ts, level, a, ac, d, ex);
        } catch (Exception e) {
            System.out.println("LOGGING ERROR (SQLite audit_logs.db): " + e.getMessage());
        }

        // Optional MySQL
        if (mysqlEnabled) {
            try {
                insertAuditMySql(ts, level, a, ac, d, ex);
            } catch (Exception e) {
                System.out.println("LOGGING ERROR (MySQL): " + e.getMessage());
            }
        }
    }

    // -----------------------
    // SQLite (audit_logs.db)
    // -----------------------
    private Connection connectSqlite() throws SQLException {
        Connection c = DriverManager.getConnection(SQLITE_URL);
        // helps avoid SQLITE_BUSY if many quick writes happen
        try (Statement st = c.createStatement()) {
            st.execute("PRAGMA busy_timeout=5000");
            st.execute("PRAGMA journal_mode=WAL");
        }
        return c;
    }

    private void ensureSqliteTable() {
        try (Connection c = connectSqlite();
             Statement st = c.createStatement()) {

            st.execute(
                "CREATE TABLE IF NOT EXISTS audit_logs (" +
                " id INTEGER PRIMARY KEY AUTOINCREMENT," +
                " ts_utc TEXT NOT NULL," +
                " level TEXT NOT NULL," +
                " actor TEXT NOT NULL," +
                " action TEXT NOT NULL," +
                " details TEXT," +
                " exception TEXT" +
                ")"
            );

        } catch (SQLException e) {
            System.out.println("AUDIT LOGGER INIT ERROR (SQLite): " + e.getMessage());
        }
    }

    private void insertAuditSqlite(String ts, String level, String actor, String action,
                                  String details, Throwable ex) throws SQLException {

        String exText = ex == null ? null : stacktrace(ex);

        try (Connection c = connectSqlite();
             PreparedStatement ps = c.prepareStatement(
                 "INSERT INTO audit_logs(ts_utc, level, actor, action, details, exception) " +
                 "VALUES (?,?,?,?,?,?)"
             )) {
            ps.setString(1, ts);
            ps.setString(2, level);
            ps.setString(3, actor);
            ps.setString(4, action);
            ps.setString(5, details);
            ps.setString(6, exText);
            ps.executeUpdate();
        }
    }

    // -----------------------
    // MySQL (optional)
    // -----------------------
    private void ensureMySqlTable() {
        try (Connection c = DriverManager.getConnection(mysqlUrl, mysqlUser, mysqlPass);
             Statement st = c.createStatement()) {

            st.execute(
                "CREATE TABLE IF NOT EXISTS audit_logs (" +
                " id BIGINT PRIMARY KEY AUTO_INCREMENT," +
                " ts_utc VARCHAR(64) NOT NULL," +
                " level VARCHAR(16) NOT NULL," +
                " actor VARCHAR(64) NOT NULL," +
                " action VARCHAR(64) NOT NULL," +
                " details TEXT," +
                " exception TEXT" +
                ")"
            );

        } catch (SQLException e) {
            System.out.println("AUDIT LOGGER INIT ERROR (MySQL): " + e.getMessage());
        }
    }

    private void insertAuditMySql(String ts, String level, String actor, String action,
                                  String details, Throwable ex) throws SQLException {

        String exText = ex == null ? null : stacktrace(ex);

        try (Connection c = DriverManager.getConnection(mysqlUrl, mysqlUser, mysqlPass);
             PreparedStatement ps = c.prepareStatement(
                 "INSERT INTO audit_logs(ts_utc, level, actor, action, details, exception) " +
                 "VALUES (?,?,?,?,?,?)"
             )) {
            ps.setString(1, ts);
            ps.setString(2, level);
            ps.setString(3, actor);
            ps.setString(4, action);
            ps.setString(5, details);
            ps.setString(6, exText);
            ps.executeUpdate();
        }
    }

    private String stacktrace(Throwable ex) {
        StringWriter sw = new StringWriter();
        ex.printStackTrace(new PrintWriter(sw));
        return sw.toString();
    }
    
    // -----------------------
// ADMIN: Read logs (SQLite)
// -----------------------
public static ResultSet getAllLogsSqlite() throws SQLException {
    Connection c = DriverManager.getConnection(SQLITE_URL);
    Statement st = c.createStatement();
    return st.executeQuery(
        "SELECT ts_utc, level, actor, action, details " +
        "FROM audit_logs ORDER BY id DESC"
    );
}

}
