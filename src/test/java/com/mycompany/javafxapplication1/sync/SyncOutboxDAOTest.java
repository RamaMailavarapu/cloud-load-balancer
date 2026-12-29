package com.mycompany.javafxapplication1.sync;

import junit.framework.TestCase;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;

public class SyncOutboxDAOTest extends TestCase {

    private Connection sqliteConn;
    private SyncOutboxDAO dao;

    public SyncOutboxDAOTest(String testName) {
        super(testName);
    }

    @Override
    protected void setUp() throws Exception {
        // In-memory SQLite database
        sqliteConn = DriverManager.getConnection("jdbc:sqlite::memory:");
        dao = new SyncOutboxDAO(sqliteConn);
        dao.ensureSchema();
    }

    @Override
    protected void tearDown() throws Exception {
        if (sqliteConn != null) {
            sqliteConn.close();
        }
    }

    /**
     * Test schema creation
     */
    public void testEnsureSchema() throws Exception {
        try (Statement st = sqliteConn.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT name FROM sqlite_master WHERE type='table' AND name='sync_outbox'")) {

            assertTrue(rs.next());
            assertEquals("sync_outbox", rs.getString(1));
        }
    }

    /**
     * Test enqueueUpsert()
     */
    public void testEnqueueUpsert() throws Exception {
        dao.enqueueUpsert(
                "files",
                "uuid-1",
                "{\"uuid\":\"uuid-1\"}",
                1000L
        );

        List<SyncRecord> pending = dao.fetchPending(10);
        assertEquals(1, pending.size());

        SyncRecord rec = pending.get(0);
        assertEquals("files", rec.tableName);
        assertEquals("uuid-1", rec.rowUuid);
        assertEquals("UPSERT", rec.operation);
        assertEquals("PENDING", rec.status);
    }

    /**
     * Test enqueueDelete()
     */
    public void testEnqueueDelete() throws Exception {
        dao.enqueueDelete("files", "uuid-2", 2000L);

        List<SyncRecord> pending = dao.fetchPending(10);
        assertEquals(1, pending.size());

        SyncRecord rec = pending.get(0);
        assertEquals("DELETE", rec.operation);
        assertNull(rec.payloadJson);
    }

    /**
     * Test fetchPending() limit
     */
    public void testFetchPendingWithLimit() throws Exception {
        dao.enqueueUpsert("files", "uuid-1", "{}", 100);
        dao.enqueueUpsert("files", "uuid-2", "{}", 200);
        dao.enqueueUpsert("files", "uuid-3", "{}", 300);

        List<SyncRecord> pending = dao.fetchPending(2);
        assertEquals(2, pending.size());
    }

    /**
     * Test markDone()
     */
    public void testMarkDone() throws Exception {
        dao.enqueueUpsert("files", "uuid-done", "{}", 123);

        SyncRecord rec = dao.fetchPending(1).get(0);
        dao.markDone(rec.id);

        try (Statement st = sqliteConn.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT status FROM sync_outbox WHERE id=" + rec.id)) {

            rs.next();
            assertEquals("DONE", rs.getString(1));
        }
    }

    /**
     * Test markFailed() increments retries
     */
    public void testMarkFailed() throws Exception {
        dao.enqueueUpsert("files", "uuid-fail", "{}", 456);

        SyncRecord rec = dao.fetchPending(1).get(0);
        dao.markFailed(rec.id);

        try (Statement st = sqliteConn.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT status, retries FROM sync_outbox WHERE id=" + rec.id)) {

            rs.next();
            assertEquals("FAILED", rs.getString("status"));
            assertEquals(1, rs.getInt("retries"));
        }
    }
}
