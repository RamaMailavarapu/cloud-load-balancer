package com.mycompany.javafxapplication1;

import javafx.collections.ObservableList;
import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.*;

class DBTest {

    private DB db;

    @BeforeEach
    void setup() throws Exception {
        db = new DB();
        db.createTable("Users");
        db.createFileSharesTable();
        db.createEventLogsTable();
        db.ensureDefaultAdmin();
    }

    // =========================
    // AUTH / USERS
    // =========================

    @Test
    void defaultAdminLoginWorks() throws Exception {
        String role = db.validateUser("admin", "admin");
        assertEquals("admin", role);
    }

    @Test
    void invalidLoginReturnsNull() throws Exception {
        assertNull(db.validateUser("nope", "wrong"));
    }

    @Test
    void createAndLoginUser() throws Exception {
        boolean created = db.createUser("u1", "p1", "standard");
        assertTrue(created);

        String role = db.validateUser("u1", "p1");
        assertEquals("standard", role);
    }

    @Test
    void updatePasswordWorks() throws Exception {
        db.createUser("u2", "old", "standard");
        assertTrue(db.updatePassword("u2", "new"));

        assertNull(db.validateUser("u2", "old"));
        assertEquals("standard", db.validateUser("u2", "new"));
    }

    @Test
    void updateUserRoleWorks() throws Exception {
        db.createUser("u3", "p", "standard");
        assertTrue(db.updateUserRole("u3", "admin"));
        assertEquals("admin", db.getUserRole("u3"));
    }

    @Test
    void deleteUserWorks() throws Exception {
        db.createUser("u4", "p", "standard");
        assertTrue(db.deleteUser("u4"));
        assertNull(db.validateUser("u4", "p"));
    }

    // =========================
    // FILE SHARING
    // =========================

    @Test
    void addFileShareWorks() throws Exception {
        boolean ok = db.addOrUpdateFileShare(
                "admin",
                "targetUser",
                "file.txt",
                "read"
        );
        assertTrue(ok);
    }

    @Test
    void getFileSharesForTargetWorks() throws Exception {
        db.addOrUpdateFileShare("admin", "bob", "a.txt", "read");

        var shares = db.getFileSharesForTarget("bob");
        assertFalse(shares.isEmpty());
        assertEquals("admin", shares.get(0)[0]);
        assertEquals("a.txt", shares.get(0)[1]);
    }

    @Test
    void deleteFileSharesWorks() throws Exception {
        db.addOrUpdateFileShare("admin", "bob", "b.txt", "read");
        assertTrue(db.deleteFileSharesForFile("admin", "b.txt"));
    }

    // =========================
    // LOGGING
    // =========================

    @Test
    void systemEventLoggingDoesNotCrash() {
        assertDoesNotThrow(() ->
                db.logSystemEvent("TEST", "Entity", "details", "SUCCESS")
        );
    }

    @Test
    void userActionLoggingDoesNotCrash() {
        assertDoesNotThrow(() ->
                db.logUserAction("ACTION", "Entity", "details", "SUCCESS")
        );
    }

    @Test
    void getEventLogsReturnsList() throws Exception {
        ObservableList<AuditLogRaw> logs = db.getEventLogs();
        assertNotNull(logs);
    }

    // =========================
    // SESSION
    // =========================

    @Test
    void activeSessionSetAndCleared() {
        db.setActiveSession("alice", "admin");
        assertEquals("alice", db.getActiveUser());
        assertEquals("admin", db.getActiveRole());

        db.logout();
        assertNull(db.getActiveUser());
        assertNull(db.getActiveRole());
    }

    // =========================
    // PASSWORD HASHING
    // =========================

    @Test
    void securePasswordIsDeterministic() throws Exception {
        String h1 = db.generateSecurePassword("abc");
        String h2 = db.generateSecurePassword("abc");
        assertEquals(h1, h2);
    }

    // =========================
    // MYSQL (SAFE SKIP)
    // =========================

    @Test
    void mysqlAvailabilityCheckDoesNotCrash() {
        assertDoesNotThrow(() -> db.isMySqlAvailable());
    }

    @Test
    void mysqlSyncFailsGracefullyWithoutDocker() {
        assertFalse(db.syncCurrentUserToMySQL());
    }
}
