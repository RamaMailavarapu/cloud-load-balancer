package com.mycompany.javafxapplication1;

import junit.framework.TestCase;

/**
 * Unit tests for AuditLogRaw (POJO)
 */
public class AuditLogRawTest extends TestCase {

    private AuditLogRaw log;

    public AuditLogRawTest(String testName) {
        super(testName);
    }

    @Override
    protected void setUp() {
        log = new AuditLogRaw(
                "2026-01-15T10:00:00Z",
                "INFO",
                "admin",
                "LOGIN",
                "Admin logged in successfully"
        );
    }

    /** TC-AUDIT-01 */
    public void testGetTimestamp() {
        assertEquals("2026-01-15T10:00:00Z", log.getTimestamp());
    }

    /** TC-AUDIT-02 */
    public void testGetLevel() {
        assertEquals("INFO", log.getLevel());
    }

    /** TC-AUDIT-03 */
    public void testGetUser() {
        assertEquals("admin", log.getUser());
    }

    /** TC-AUDIT-04 */
    public void testGetAction() {
        assertEquals("LOGIN", log.getAction());
    }

    /** TC-AUDIT-05 */
    public void testGetDetails() {
        assertEquals("Admin logged in successfully", log.getDetails());
    }
}
