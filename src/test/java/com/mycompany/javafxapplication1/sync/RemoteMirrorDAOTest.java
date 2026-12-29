package com.mycompany.javafxapplication1.sync;

import junit.framework.TestCase;

import java.sql.Connection;
import java.sql.DriverManager;
import java.util.List;

public class RemoteMirrorDAOTest extends TestCase {

    private Connection mysqlConn;
    private RemoteMirrorDAO dao;

    public RemoteMirrorDAOTest(String testName) {
        super(testName);
    }

    @Override
    protected void setUp() {
        try {
            mysqlConn = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/file_partition_db",
                    "cwkapp",
                    System.getenv().getOrDefault("MYSQL_PASSWORD", "")
            );
            dao = new RemoteMirrorDAO(mysqlConn);
        } catch (Exception e) {
            mysqlConn = null;
            dao = null;
        }
    }

    @Override
    protected void tearDown() throws Exception {
        if (mysqlConn != null) {
            mysqlConn.close();
        }
    }

    /**
     * Test JSON serialization of FileRow
     */
    public void testToJson() {
        RemoteMirrorDAO.FileRow row = new RemoteMirrorDAO.FileRow();
        row.uuid = "uuid-1";
        row.filename = "file.txt";
        row.owner = "user1";
        row.updated_at = 1000L;
        row.deleted = 0;

        RemoteMirrorDAO tempDao =
                new RemoteMirrorDAO(mysqlConn); // connection not used for JSON

        String json = tempDao.toJson(row);

        assertNotNull(json);
        assertTrue(json.contains("uuid-1"));
        assertTrue(json.contains("file.txt"));
    }

    /**
     * Integration-style test for upsertFilesFromJson()
     */
    public void testUpsertFilesFromJsonExecution() {
        if (dao == null) {
            System.out.println("[TEST] MySQL not available – skipping upsert test");
            assertTrue(true);
            return;
        }

        String json =
                "{\"uuid\":\"uuid-test\",\"filename\":\"test.txt\",\"owner\":\"user\",\"updated_at\":1234,\"deleted\":0}";

        try {
            dao.upsertFilesFromJson(json);
            assertTrue(true);
        } catch (Exception e) {
            fail("Unexpected exception during upsert: " + e.getMessage());
        }
    }

    /**
     * Integration-style test for deleteFileByUuid()
     */
    public void testDeleteFileByUuidExecution() {
        if (dao == null) {
            System.out.println("[TEST] MySQL not available – skipping delete test");
            assertTrue(true);
            return;
        }

        try {
            dao.deleteFileByUuid("uuid-test", System.currentTimeMillis());
            assertTrue(true);
        } catch (Exception e) {
            fail("Unexpected exception during delete: " + e.getMessage());
        }
    }

    /**
     * Integration-style test for pullFilesUpdatedAfter()
     */
    public void testPullFilesUpdatedAfterExecution() {
        if (dao == null) {
            System.out.println("[TEST] MySQL not available – skipping pull test");
            assertTrue(true);
            return;
        }

        try {
            List<RemoteMirrorDAO.FileRow> rows =
                    dao.pullFilesUpdatedAfter(0L);

            assertNotNull(rows);
        } catch (Exception e) {
            fail("Unexpected exception during pull: " + e.getMessage());
        }
    }
}
