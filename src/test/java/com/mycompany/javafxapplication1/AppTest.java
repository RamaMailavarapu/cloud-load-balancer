package com.mycompany.javafxapplication1;

import junit.framework.TestCase;

/**
 * Unit tests for App class (JavaFX Application)
 * UI lifecycle is NOT tested (by design)
 */
public class AppTest extends TestCase {

    public AppTest(String testName) {
        super(testName);
    }

    /** TC-APP-01: DB singleton exists */
    public void testGetDbNotNull() {
        DB db = App.getDb();
        assertNotNull("DB instance should not be null", db);
    }

    /** TC-APP-02: Cache singleton exists */
    public void testGetCacheNotNull() {
        LocalCacheDB cache = App.getCache();
        assertNotNull("Cache instance should not be null", cache);
    }

    /** TC-APP-03: DB initialization does not crash */
    public void testDatabaseInitializationSafe() throws Exception {
        DB db = App.getDb();

        // These are exactly what App.start() calls
        db.createTable("Users");
        db.createFileSharesTable();
        db.createEventLogsTable();
        db.ensureDefaultAdmin();

        assertTrue(true); // no exception = PASS
    }

    /** TC-APP-04: App class instantiation safe */
    public void testAppInstantiation() {
        App app = new App();
        assertNotNull(app);
    }
}
