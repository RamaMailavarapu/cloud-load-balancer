package com.mycompany.javafxapplication1;

import java.sql.ResultSet;
import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for AuditLogger
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class AuditLoggerTest {

    @BeforeAll
    static void setup() {
        AuditLogger.init();
    }

    /** TC-AUDIT-LOGGER-01 */
    @Test
    @Order(1)
    void testSingletonAvailable() {
        AuditLogger logger = AuditLogger.get();
        assertNotNull(logger, "AuditLogger singleton should not be null");
    }

    /** TC-AUDIT-LOGGER-02 */
    @Test
    @Order(2)
    void testInfoLoggingDoesNotThrow() {
        assertDoesNotThrow(() ->
                AuditLogger.get().info(
                        "testUser",
                        "TEST_INFO",
                        "Info log from unit test"
                )
        );
    }

    /** TC-AUDIT-LOGGER-03 */
    @Test
    @Order(3)
    void testWarnLoggingDoesNotThrow() {
        assertDoesNotThrow(() ->
                AuditLogger.get().warn(
                        "testUser",
                        "TEST_WARN",
                        "Warn log from unit test"
                )
        );
    }

    /** TC-AUDIT-LOGGER-04 */
    @Test
    @Order(4)
    void testErrorLoggingDoesNotThrow() {
        Exception ex = new RuntimeException("Test exception");

        assertDoesNotThrow(() ->
                AuditLogger.get().error(
                        "testUser",
                        "TEST_ERROR",
                        "Error log from unit test",
                        ex
                )
        );
    }

    /** TC-AUDIT-LOGGER-05 */
    @Test
    @Order(5)
    void testLogsPersistedInSqlite() throws Exception {
        ResultSet rs = AuditLogger.getAllLogsSqlite();

        assertNotNull(rs, "ResultSet should not be null");

        // At least one log entry should exist
        assertTrue(rs.next(), "Audit log table should contain at least one entry");

        String action = rs.getString("action");
        assertNotNull(action, "Logged action should not be null");
    }
}
