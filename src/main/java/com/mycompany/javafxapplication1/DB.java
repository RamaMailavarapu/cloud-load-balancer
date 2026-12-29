package com.mycompany.javafxapplication1;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.sql.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.Scanner;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import java.util.Base64;

public class DB {
    // ✅ Use this connection for writes to reduce "database is locked"
// ✅ Use this connection for writes to reduce "database is locked"
private Connection connectSqlite() throws SQLException {
    Connection conn = DriverManager.getConnection("jdbc:sqlite:comp20081.db");
    try (Statement st = conn.createStatement()) {
        // Wait up to 5 seconds when DB is busy instead of failing immediately
        st.execute("PRAGMA busy_timeout = 5000;");
        // Keep sync reasonable (good for WAL)
        st.execute("PRAGMA synchronous = NORMAL;");
    }
    return conn;
}
// ✅ Call this ONLY during startup/table creation (safe time)
private void initSqlitePragmasOnce(Connection conn) {
    try (Statement st = conn.createStatement()) {
        st.execute("PRAGMA busy_timeout = 5000;");
        st.execute("PRAGMA journal_mode = WAL;");
        st.execute("PRAGMA synchronous = NORMAL;");
    } catch (SQLException e) {
        System.err.println("PRAGMA init warning: " + e.getMessage());
    }
}





    // ==============================
    // MAIN SQLITE DB (existing)
    // ==============================
    private String fileName = "jdbc:sqlite:comp20081.db";
    private int timeout = 30;

    private Random random = new SecureRandom();
    private String characters = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
    private int iterations = 10000;
    private int keylength = 256;
    private String saltValue;

    private Connection connection = null;

    private static String activeUser = null;
    private static String activeRole = null;

    // ==============================
    // LOGGING configuration
    // ==============================
    // If true, we also attempt MySQL logging (safe: if MySQL down, it won’t crash)
    private boolean mysqlLoggingEnabled = true;

    // ==============================
    // CONSTRUCTOR
    // ==============================
    public DB() {
        try {
            File fp = new File(".salt");

            if (!fp.exists()) {
                saltValue = getSaltvalue(30);
                FileWriter writer = new FileWriter(fp);
                writer.write(saltValue);
                writer.close();
            } else {
                Scanner reader = new Scanner(fp);
                while (reader.hasNextLine()) {
                    saltValue = reader.nextLine();
                }
                reader.close();
            }
            
            if (runningInDocker() && testMySQLConnection()) {
                mysqlLoggingEnabled = true;
                System.out.println("[DB] MySQL logging ENABLED (Docker detected)");
            } else {
                mysqlLoggingEnabled = false;
                System.out.println("[DB] MySQL logging DISABLED (SQLite-only mode)");
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    private Connection openConnection() throws SQLException {
    Connection conn = DriverManager.getConnection(fileName);
    Statement st = conn.createStatement();

    // 🔒 Prevent SQLITE_BUSY by waiting instead of failing
    st.execute("PRAGMA busy_timeout = 5000");
    st.execute("PRAGMA journal_mode = WAL");

    return conn;
}


    // ==================================================
    // ENABLE/DISABLE MySQL logging
    // ==================================================
    public void setMySqlLoggingEnabled(boolean enabled) {
        this.mysqlLoggingEnabled = enabled;
    }

    // ==================================================
    // CREATE TABLE (Users)
    // ==================================================
    public void createTable(String tableName) throws ClassNotFoundException {

        try {
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection(fileName);
            initSqlitePragmasOnce(connection);


            Statement statement = connection.createStatement();
            statement.setQueryTimeout(timeout);

            statement.executeUpdate(
                "CREATE TABLE IF NOT EXISTS " + tableName +
                " (id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT UNIQUE, " +
                "password TEXT, " +
                "role TEXT DEFAULT 'standard')"
            );
        }
        catch (SQLException ex) {
            Logger.getLogger(DB.class.getName()).log(Level.SEVERE, null, ex);
        }
        finally {
            closeConnection();
        }
    }

    // ==================================================
    // CREATE TABLE (FileShares)
    // ==================================================
    public void createFileSharesTable() throws ClassNotFoundException {
        try {
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection(fileName);
            initSqlitePragmasOnce(connection);


            Statement statement = connection.createStatement();
            statement.setQueryTimeout(timeout);

            statement.executeUpdate(
                "CREATE TABLE IF NOT EXISTS FileShares (" +
                " id INTEGER PRIMARY KEY AUTOINCREMENT," +
                " owner TEXT NOT NULL," +
                " target TEXT NOT NULL," +
                " filename TEXT NOT NULL," +
                " permission TEXT NOT NULL CHECK (permission IN ('read','write'))," +
                " UNIQUE(owner, target, filename)" +
                ")"
            );
        } catch (SQLException ex) {
            Logger.getLogger(DB.class.getName()).log(Level.SEVERE, null, ex);
        } finally {
            closeConnection();
        }
    }

    // ==================================================
    // CREATE TABLE (EventLogs) - SQLite audit log
    // ==================================================
    public void createEventLogsTable() throws ClassNotFoundException {
        try {
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection(fileName);
            initSqlitePragmasOnce(connection);


            Statement st = connection.createStatement();
            st.setQueryTimeout(timeout);

            st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS EventLogs (" +
                " id INTEGER PRIMARY KEY AUTOINCREMENT," +
                " ts_utc TEXT NOT NULL," +
                " username TEXT," +
                " role TEXT," +
                " event_type TEXT NOT NULL," +
                " action TEXT NOT NULL," +
                " entity TEXT," +
                " details TEXT," +
                " result TEXT," +
                " source TEXT," +
                " error TEXT" +
                ")"
            );

        } catch (SQLException ex) {
            Logger.getLogger(DB.class.getName()).log(Level.SEVERE, null, ex);
        } finally {
            closeConnection();
        }
    }

    // ==================================================
    // INSERT EVENT LOG (SQLite + optional MySQL)
    // ==================================================
    public void logEvent(String eventType, String action, String entity, String details, String result, String source, String error) {

        String ts = Instant.now().toString();
        String user = getActiveUser();
        String role = getActiveRole();

        // 1) Always log to SQLite
        try {
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection(fileName);

            PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO EventLogs (ts_utc, username, role, event_type, action, entity, details, result, source, error) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
            );

            ps.setString(1, ts);
            ps.setString(2, user);
            ps.setString(3, role);
            ps.setString(4, safe(eventType));
            ps.setString(5, safe(action));
            ps.setString(6, entity);
            ps.setString(7, details);
            ps.setString(8, result);
            ps.setString(9, source);
            ps.setString(10, error);

            ps.executeUpdate();

        } catch (Exception e) {
            // Logging must never crash the app
            System.err.println("LOGGING ERROR (SQLite): " + e.getMessage());
        } finally {
            closeConnection();
        }

        // 2) Optionally log to MySQL
        if (mysqlLoggingEnabled && isMySQLAvailable()) {
            try {
                ensureMySqlLogTableExists();
                insertMySqlLog(ts, user, role, eventType, action, entity, details, result, source, error);
            } catch (Exception e) {
                // Don't crash if MySQL is down
                System.err.println("LOGGING SKIPPED (MySQL not available): " + e.getMessage());
            }
        }
    }
// ✅ 5-arg overload (so existing controller calls compile)
// Treats "details" as details, and leaves entity/error as null.
public void logEvent(String eventType,
                     String action,
                     String details,
                     String result,
                     String source) {

    logEvent(eventType, action, null, details, result, source, null);
}


    // Convenience wrappers
    public void logUserAction(String action, String entity, String details, String result) {
        logEvent("USER_ACTION", action, entity, details, result, "UI", null);
    }

    public void logSystemEvent(String action, String entity, String details, String result) {
        logEvent("SYSTEM_EVENT", action, entity, details, result, "SYSTEM", null);
    }

    private String safe(String s) {
        return (s == null || s.isBlank()) ? "UNKNOWN" : s;
    }

    // ==================================================
    // MySQL logging helpers (optional)
    // ==================================================
    private void ensureMySqlLogTableExists() throws SQLException, ClassNotFoundException {
        Connection mysqlConn = null;
        Statement st = null;
        try {
            mysqlConn = getMySQLConnection();
            st = mysqlConn.createStatement();
            st.execute(
                "CREATE TABLE IF NOT EXISTS event_logs (" +
                " id INT AUTO_INCREMENT PRIMARY KEY," +
                " ts_utc VARCHAR(40) NOT NULL," +
                " username VARCHAR(255)," +
                " role VARCHAR(50)," +
                " event_type VARCHAR(50) NOT NULL," +
                " action VARCHAR(255) NOT NULL," +
                " entity VARCHAR(255)," +
                " details TEXT," +
                " result VARCHAR(50)," +
                " source VARCHAR(50)," +
                " error TEXT" +
                ")"
            );
        } finally {
            if (st != null) try { st.close(); } catch (Exception ignore) {}
            if (mysqlConn != null) try { mysqlConn.close(); } catch (Exception ignore) {}
        }
    }

    private void insertMySqlLog(String ts, String user, String role,
                               String eventType, String action, String entity,
                               String details, String result, String source, String error)
            throws SQLException, ClassNotFoundException {

        Connection mysqlConn = null;
        PreparedStatement ps = null;
        try {
            mysqlConn = getMySQLConnection();
            ps = mysqlConn.prepareStatement(
                "INSERT INTO event_logs (ts_utc, username, role, event_type, action, entity, details, result, source, error) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
            );
            ps.setString(1, ts);
            ps.setString(2, user);
            ps.setString(3, role);
            ps.setString(4, safe(eventType));
            ps.setString(5, safe(action));
            ps.setString(6, entity);
            ps.setString(7, details);
            ps.setString(8, result);
            ps.setString(9, source);
            ps.setString(10, error);
            ps.executeUpdate();
        } finally {
            if (ps != null) try { ps.close(); } catch (Exception ignore) {}
            if (mysqlConn != null) try { mysqlConn.close(); } catch (Exception ignore) {}
        }
    }

    // Alias to satisfy older code / AuditLogger compile errors
    public void insertAuditLogToMySQL(String ts, String username, String role,
                                     String eventType, String action,
                                     String entity, String details,
                                     String result, String source, String error)
            throws SQLException, ClassNotFoundException {
        ensureMySqlLogTableExists();
        insertMySqlLog(ts, username, role, eventType, action, entity, details, result, source, error);
    }

    // ==================================================
    // DELETE TABLE
    // ==================================================
    public void delTable(String tableName) throws ClassNotFoundException {

        try {
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection(fileName);

            Statement statement = connection.createStatement();
            statement.setQueryTimeout(timeout);

            statement.executeUpdate("DROP TABLE IF EXISTS " + tableName);
        }
        catch (SQLException ex) {
            Logger.getLogger(DB.class.getName()).log(Level.SEVERE, null, ex);
        }
        finally {
            closeConnection();
        }
    }

    // ==================================================
    // CREATE USER
    // ==================================================
    public boolean createUser(String username, String password, String role)
            throws InvalidKeySpecException, ClassNotFoundException {

        if (username == null || password == null) {
            log("Username and password cannot be null.");
            return false;
        }

        if (username.length() < 1 || password.length() < 1) {
            log("Username and password must be at least 1 character.");
            return false;
        }

        if (role == null || role.isBlank())
            role = "standard";

        try {
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection(fileName);

            PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO Users (name, password, role) VALUES (?, ?, ?)"
            );

            ps.setString(1, username);
            ps.setString(2, generateSecurePassword(password));
            ps.setString(3, role);

            ps.executeUpdate();

            logSystemEvent("CREATE_USER", "Users", "Created user=" + username + ", role=" + role, "SUCCESS");
            return true;

        } catch (SQLException ex) {
            Logger.getLogger(DB.class.getName()).log(Level.SEVERE, null, ex);
            logEvent("SYSTEM_EVENT", "CREATE_USER", "Users",
                    "Failed creating user=" + username, "FAILED", "DB", ex.getMessage());
            return false;

        } finally {
            closeConnection();
        }
    }

    // ==================================================
    // VALIDATE USER — RETURNS ROLE
    // ==================================================
    public String validateUser(String username, String password)
            throws InvalidKeySpecException, ClassNotFoundException {

        if (username == null || password == null) {
            return null;
        }

        try {
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection(fileName);

            PreparedStatement ps = connection.prepareStatement(
                "SELECT password, role FROM Users WHERE name=?"
            );

            ps.setString(1, username);

            ResultSet rs = ps.executeQuery();
            if (!rs.next()) {
                logUserAction("LOGIN", "Users", "username=" + username, "FAILED");
                return null;
            }

            String storedHash = rs.getString("password");
            String storedRole = rs.getString("role");

            String inputHash = generateSecurePassword(password);

            if (storedHash.equals(inputHash)) {
                activeUser = username;
                activeRole = storedRole;

                logUserAction("LOGIN", "Users", "username=" + username + ", role=" + storedRole, "SUCCESS");
                return storedRole;
            }

            logUserAction("LOGIN", "Users", "username=" + username, "FAILED");
            return null;

        } catch (SQLException ex) {
            Logger.getLogger(DB.class.getName()).log(Level.SEVERE, null, ex);
            logEvent("SYSTEM_EVENT", "LOGIN_DB_ERROR", "Users", null, "FAILED", "DB", ex.getMessage());
            return null;

        } finally {
            closeConnection();
        }
    }

    // ==================================================
    // GET ROLE FOR USER
    // ==================================================
    public String getUserRole(String username) throws ClassNotFoundException {

        try {
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection(fileName);

            PreparedStatement ps = connection.prepareStatement(
                "SELECT role FROM Users WHERE name=?"
            );
            ps.setString(1, username);

            ResultSet rs = ps.executeQuery();
            if (rs.next())
                return rs.getString("role");

        } catch (SQLException ex) {
            Logger.getLogger(DB.class.getName()).log(Level.SEVERE, null, ex);
            return "standard";

        } finally {
            closeConnection();
        }

        return "standard";
    }

    // ==================================================
    // GET ALL USERS — Do NOT return password hash
    // ==================================================
    
    
    public ObservableList<User> getAllUsers() throws ClassNotFoundException {

        ObservableList<User> list = FXCollections.observableArrayList();

        try {
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection(fileName);

            Statement stmt = connection.createStatement();
            stmt.setQueryTimeout(timeout);

            ResultSet rs = stmt.executeQuery("SELECT name, role FROM Users");

            while (rs.next()) {
                list.add(new User(
                    rs.getString("name"),
                    "********",
                    rs.getString("role")
                ));
            }

        } catch (SQLException ex) {
            Logger.getLogger(DB.class.getName()).log(Level.SEVERE, null, ex);

        } finally {
            closeConnection();
        }

        return list;
    }
    
    // ==================================================
// READ AUDIT LOGS (for Admin Log History screen)
// ==================================================
    public ObservableList<AuditLogRaw> getEventLogs() throws ClassNotFoundException {

    ObservableList<AuditLogRaw> logs = FXCollections.observableArrayList();

    try {
        Class.forName("org.sqlite.JDBC");
        connection = DriverManager.getConnection(fileName);

        String sql =
            "SELECT ts_utc, event_type, username, action, details " +
            "FROM EventLogs " +
            "ORDER BY ts_utc DESC";

        PreparedStatement ps = connection.prepareStatement(sql);
        ResultSet rs = ps.executeQuery();

        while (rs.next()) {
            logs.add(new AuditLogRaw(
                rs.getString("ts_utc"),        // timestamp
                rs.getString("event_type"),   // level (INFO / USER_ACTION / SYSTEM_EVENT)
                rs.getString("username"),     // user
                rs.getString("action"),       // action
                rs.getString("details")       // details
            ));
        }

    } catch (SQLException ex) {
        Logger.getLogger(DB.class.getName()).log(Level.SEVERE, null, ex);
    } finally {
        closeConnection();
    }

    return logs;
}


    // ==================================================
    // DELETE USER
    // ==================================================
    public boolean deleteUser(String username) throws ClassNotFoundException {

        try {
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection(fileName);

            PreparedStatement ps = connection.prepareStatement(
                "DELETE FROM Users WHERE name=?"
            );
            ps.setString(1, username);

            boolean ok = ps.executeUpdate() > 0;

            logSystemEvent("DELETE_USER", "Users", "Deleted user=" + username, ok ? "SUCCESS" : "FAILED");
            return ok;

        } catch (SQLException ex) {
            Logger.getLogger(DB.class.getName()).log(Level.SEVERE, null, ex);
            logEvent("SYSTEM_EVENT", "DELETE_USER", "Users",
                    "Failed delete user=" + username, "FAILED", "DB", ex.getMessage());
            return false;

        } finally {
            closeConnection();
        }
    }

    // ==================================================
    // UPDATE PASSWORD
    // ==================================================
    public boolean updatePassword(String username, String newPass)
            throws InvalidKeySpecException, ClassNotFoundException {

        if (newPass == null || newPass.length() < 1) {
            log("New password must be at least 1 character.");
            return false;
        }

        try {
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection(fileName);

            PreparedStatement ps = connection.prepareStatement(
                "UPDATE Users SET password=? WHERE name=?"
            );

            ps.setString(1, generateSecurePassword(newPass));
            ps.setString(2, username);

            boolean ok = ps.executeUpdate() > 0;

            logSystemEvent("UPDATE_PASSWORD", "Users", "username=" + username, ok ? "SUCCESS" : "FAILED");
            return ok;

        } catch (SQLException ex) {
            Logger.getLogger(DB.class.getName()).log(Level.SEVERE, null, ex);
            logEvent("SYSTEM_EVENT", "UPDATE_PASSWORD", "Users",
                    "username=" + username, "FAILED", "DB", ex.getMessage());
            return false;

        } finally {
            closeConnection();
        }
    }

    // ==================================================
    // ENSURE DEFAULT ADMIN (admin/admin)
    // ==================================================
    public void ensureDefaultAdmin() throws ClassNotFoundException, InvalidKeySpecException {

        int count = 0;

        try {
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection(fileName);

            PreparedStatement ps = connection.prepareStatement(
                    "SELECT COUNT(*) AS cnt FROM Users WHERE name = ?"
            );
            ps.setString(1, "admin");
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                count = rs.getInt("cnt");
            }

        } catch (SQLException ex) {
            Logger.getLogger(DB.class.getName()).log(Level.SEVERE, null, ex);
        } finally {
            closeConnection();
        }

        if (count == 0) {
            boolean created = createUser("admin", "admin", "admin");
            if (created) {
                log("Default admin account created (admin/admin).");
            } else {
                log("Failed to create default admin account.");
            }
        } else {
            log("Default admin already exists.");
        }
    }

    // ==================================================
    // UPDATE USER ROLE
    // ==================================================
    public boolean updateUserRole(String username, String newRole) throws ClassNotFoundException {

        if (username == null || username.isBlank() ||
            newRole == null || newRole.isBlank()) {
            return false;
        }

        try {
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection(fileName);

            PreparedStatement ps = connection.prepareStatement(
                "UPDATE Users SET role = ? WHERE name = ?"
            );
            ps.setString(1, newRole.toLowerCase());
            ps.setString(2, username);

            boolean ok = ps.executeUpdate() > 0;

            logSystemEvent("UPDATE_USER_ROLE", "Users",
                    "username=" + username + ", newRole=" + newRole,
                    ok ? "SUCCESS" : "FAILED");

            return ok;

        } catch (SQLException ex) {
            Logger.getLogger(DB.class.getName()).log(Level.SEVERE, null, ex);
            logEvent("SYSTEM_EVENT", "UPDATE_USER_ROLE", "Users",
                    "username=" + username, "FAILED", "DB", ex.getMessage());
            return false;

        } finally {
            closeConnection();
        }
    }

    // ==================================================
    // FILE SHARING HELPERS  (FIXED RETURN VALUE)
    // ==================================================
public synchronized boolean addOrUpdateFileShare(String owner, String target, String filename, String permission)
        throws ClassNotFoundException {

    String sql =
        "INSERT INTO FileShares (owner, target, filename, permission) " +
        "VALUES (?, ?, ?, ?) " +
        "ON CONFLICT(owner, target, filename) DO UPDATE SET permission = excluded.permission";

    try {
        Class.forName("org.sqlite.JDBC");

        try (Connection conn = connectSqlite();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, owner);
            ps.setString(2, target);
            ps.setString(3, filename);
            ps.setString(4, permission);

            int rows = ps.executeUpdate();

            // ✅ log success
            logUserAction("FILE_SHARE", "FileShares",
                    "owner=" + owner + ", target=" + target + ", file=" + filename + ", perm=" + permission,
                    "SUCCESS");

            return rows > 0;
        }

    } catch (SQLException e) {
        // ✅ THIS will tell us the real reason (constraint, table missing, locked DB, etc.)
        System.err.println("❌ addOrUpdateFileShare SQL ERROR: " + e.getMessage());

        logEvent("SYSTEM_EVENT", "FILE_SHARE_DB_ERROR", "FileShares",
                "owner=" + owner + ", target=" + target + ", file=" + filename + ", perm=" + permission,
                "FAILED", "DB", e.getMessage());

        return false;
    }
}




    public List<String[]> getFileSharesForTarget(String target) throws ClassNotFoundException {
        List<String[]> results = new ArrayList<>();

        try {
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection(fileName);

            PreparedStatement ps = connection.prepareStatement(
                "SELECT owner, filename, permission FROM FileShares WHERE target = ?"
            );
            ps.setString(1, target);

            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                results.add(new String[]{
                        rs.getString("owner"),
                        rs.getString("filename"),
                        rs.getString("permission")
                });
            }

        } catch (SQLException ex) {
            Logger.getLogger(DB.class.getName()).log(Level.SEVERE, null, ex);

        } finally {
            closeConnection();
        }

        return results;
    }

    public boolean deleteFileSharesForFile(String owner, String filename) throws ClassNotFoundException {
        try {
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection(fileName);

            PreparedStatement ps = connection.prepareStatement(
                "DELETE FROM FileShares WHERE owner = ? AND filename = ?"
            );
            ps.setString(1, owner);
            ps.setString(2, filename);

            ps.executeUpdate();

            logSystemEvent("DELETE_FILE_SHARES", "FileShares",
                    "owner=" + owner + ", file=" + filename,
                    "SUCCESS");

            return true;

        } catch (SQLException ex) {
            Logger.getLogger(DB.class.getName()).log(Level.SEVERE, null, ex);
            logEvent("SYSTEM_EVENT", "DELETE_FILE_SHARES", "FileShares",
                    "owner=" + owner + ", file=" + filename,
                    "FAILED", "DB", ex.getMessage());
            return false;

        } finally {
            closeConnection();
        }
    }

    // ==================================================
    // PASSWORD HASHING
    // ==================================================
    private String getSaltvalue(int length) {
        StringBuilder val = new StringBuilder(length);
        for (int i = 0; i < length; i++)
            val.append(characters.charAt(random.nextInt(characters.length())));
        return val.toString();
    }

    private byte[] hash(char[] password, byte[] salt)
            throws InvalidKeySpecException {

        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, keylength);
        Arrays.fill(password, Character.MIN_VALUE);

        try {
            SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1");
            return skf.generateSecret(spec).getEncoded();

        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new AssertionError("Hashing error: " + e.getMessage(), e);

        } finally {
            spec.clearPassword();
        }
    }

    public String generateSecurePassword(String password)
            throws InvalidKeySpecException {

        byte[] securePassword = hash(password.toCharArray(), saltValue.getBytes());
        return Base64.getEncoder().encodeToString(securePassword);
    }

    // ==================================================
    // CLOSE CONNECTION
    // ==================================================
    private void closeConnection() {
        try {
            if (connection != null && !connection.isClosed())
                connection.close();
        }
        catch (SQLException e) {
            System.err.println(e.getMessage());
        }
    }

    // ==================================================
    // ACTIVE USER MANAGEMENT
    // ==================================================
    public void logout() {
        // log logout BEFORE clearing user
        logUserAction("LOGOUT", "Auth", "user=" + activeUser, "SUCCESS");

        activeUser = null;
        activeRole = null;
    }

    public String getActiveUser() {
        return activeUser;
    }

    public String getActiveRole() {
        return activeRole;
    }

    // Used by offline login fallback
    public void setActiveSession(String username, String role) {
        activeUser = username;
        activeRole = role;
    }

    // Helper: lets UI detect "main DB (MySQL) not reachable"
    public boolean isMySqlAvailable() {
         try {
        Class.forName("com.mysql.cj.jdbc.Driver");
        try (Connection c = DriverManager.getConnection(
                MYSQL_URL, MYSQL_USER, MYSQL_PASSWORD);
             Statement st = c.createStatement()) {
            st.setQueryTimeout(3);
            st.execute("SELECT 1");
            return true;
         }
     } catch (Exception e) {
         return false;
        }
    }


    public void log(String msg) {
        System.out.println(msg);
    }

    // ==================================================
    // MYSQL CONTAINER REQUIREMENT METHODS (existing)
    // ==================================================
    
    private static final String MYSQL_URL =
        "jdbc:mysql://172.17.0.1:3306/file_partition_db"
        + "?useSSL=false"
        + "&allowPublicKeyRetrieval=true"
        + "&serverTimezone=UTC";

    private static final String MYSQL_USER = "cwkapp";
    private static final String MYSQL_PASSWORD = System.getenv().getOrDefault("MYSQL_PASSWORD", "");

    private static boolean runningInDocker() {
    return System.getenv("RUNNING_IN_DOCKER") != null;
    }

    public boolean testMySQLConnection() {
    try {
        Class.forName("com.mysql.cj.jdbc.Driver");

        try (Connection conn = DriverManager.getConnection(
                MYSQL_URL, MYSQL_USER, MYSQL_PASSWORD)) {

            PreparedStatement ps = conn.prepareStatement("SELECT 1");
            ResultSet rs = ps.executeQuery();
            return rs.next();
        }

    } catch (Exception e) {
        e.printStackTrace();
        return false;
    }
}


    public Connection getMySQLConnection() throws SQLException, ClassNotFoundException {
    Class.forName("com.mysql.cj.jdbc.Driver");
    return DriverManager.getConnection(
            MYSQL_URL, MYSQL_USER, MYSQL_PASSWORD
    );
}


    public boolean syncCurrentUserToMySQL() {
    String currentUser = getActiveUser();
    if (currentUser == null) {
        System.out.println("⚠️ No active user to sync");
        return false;
    }

    try (Connection mysqlConn = getMySQLConnection()) {

        String checkQuery = "SELECT COUNT(*) FROM users WHERE username = ?";
        PreparedStatement checkStmt = mysqlConn.prepareStatement(checkQuery);
        checkStmt.setString(1, currentUser);
        ResultSet rs = checkStmt.executeQuery();

        if (rs.next() && rs.getInt(1) > 0) {
            return true;
        }

        String insertQuery =
                "INSERT INTO users (username, email, full_name) VALUES (?, ?, ?)";
        PreparedStatement insertStmt = mysqlConn.prepareStatement(insertQuery);
        insertStmt.setString(1, currentUser);
        insertStmt.setString(2, currentUser + "@cwk.com");
        insertStmt.setString(3, "User: " + currentUser);

        insertStmt.executeUpdate();
        return true;

    } catch (Exception e) {
        e.printStackTrace();
        return false;
    }
}

    public void displayMySQLConnectionInfo() {
        System.out.println("\n=== MySQL Container Connection Details ===");
        System.out.println("JDBC URL: " + MYSQL_URL);
        System.out.println("Username: " + MYSQL_USER);
        
        System.out.println("Database: cwkdb");
        System.out.println("Tables: users, files, access_control");
        System.out.println("Container: cwk-mysql (Docker)");
        System.out.println("Port: 3306");
        System.out.println("========================================\n");
    }

    // ==================================================
    // Logging support methods expected by other classes
    // ==================================================
    private boolean isMySQLAvailable() {
    // Only try MySQL if running inside Docker
    if (!runningInDocker()) {
        return false;
    }

    try {
        testMySQLConnection();
        return true;
    } catch (Exception e) {
        return false;
    }
}


    // Backward-compatible method signature you had at bottom
    public void insertAuditLog(String timestamp,
                               String username,
                               String action,
                               String entity,
                               String details,
                               String error) {
        // Insert into SQLite EventLogs, attempt MySQL if enabled
        // (role may be null here; that's OK)
        String savedUser = getActiveUser();
        String savedRole = getActiveRole();

        // Temporarily set session for proper attribution (optional)
        if (username != null && (savedUser == null || savedUser.isBlank())) {
            setActiveSession(username, null);
        }

        logEvent("AUDIT", action, entity, details,
                (error == null || error.isBlank()) ? "SUCCESS" : "FAILED",
                "AUDIT", error);

        // restore session if we overwrote it
        if (savedUser != null) {
            setActiveSession(savedUser, savedRole);
        }
    }
}
