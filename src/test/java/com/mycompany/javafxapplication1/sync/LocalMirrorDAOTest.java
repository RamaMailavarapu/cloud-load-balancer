package com.mycompany.javafxapplication1.sync;

import junit.framework.TestCase;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

public class LocalMirrorDAOTest extends TestCase {

    private Connection sqliteConn;
    private LocalMirrorDAO dao;

    public LocalMirrorDAOTest(String testName) {
        super(testName);
    }

    @Override
    protected void setUp() throws Exception {
        // In-memory SQLite database
        sqliteConn = DriverManager.getConnection("jdbc:sqlite::memory:");

        // Create required table
        try (Statement st = sqliteConn.createStatement()) {
            st.executeUpdate(
                "CREATE TABLE files (" +
                "uuid TEXT PRIMARY KEY," +
                "filename TEXT," +
                "owner TEXT," +
                "updated_at INTEGER," +
                "deleted INTEGER" +
                ")"
            );
        }

        dao = new LocalMirrorDAO(sqliteConn);
    }

    @Override
    protected void tearDown() throws Exception {
        if (sqliteConn != null) {
            sqliteConn.close();
        }
    }

    /**
     * Test insert when record does not exist
     */
    public void testInsertFromRemote() throws Exception {
        RemoteMirrorDAO.FileRow row =
                new RemoteMirrorDAO.FileRow(
                        "uuid-1",
                        "fileA.txt",
                        "user1",
                        1000L,
                        0
                );

        dao.upsertFileFromRemote(row);

        try (Statement st = sqliteConn.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT filename, owner, updated_at FROM files WHERE uuid='uuid-1'")) {

            assertTrue(rs.next());
            assertEquals("fileA.txt", rs.getString(1));
            assertEquals("user1", rs.getString(2));
            assertEquals(1000L, rs.getLong(3));
        }
    }

    /**
     * Test update when remote is newer than local
     */
    public void testUpdateWhenRemoteIsNewer() throws Exception {
        try (Statement st = sqliteConn.createStatement()) {
            st.executeUpdate(
                "INSERT INTO files VALUES('uuid-2','old.txt','user1',500,0)"
            );
        }

        RemoteMirrorDAO.FileRow newer =
                new RemoteMirrorDAO.FileRow(
                        "uuid-2",
                        "new.txt",
                        "user2",
                        1500L,
                        0
                );

        dao.upsertFileFromRemote(newer);

        try (Statement st = sqliteConn.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT filename, owner, updated_at FROM files WHERE uuid='uuid-2'")) {

            rs.next();
            assertEquals("new.txt", rs.getString(1));
            assertEquals("user2", rs.getString(2));
            assertEquals(1500L, rs.getLong(3));
        }
    }

    /**
     * Test ignore update when local is newer (last-write-wins)
     */
    public void testIgnoreWhenLocalIsNewer() throws Exception {
        try (Statement st = sqliteConn.createStatement()) {
            st.executeUpdate(
                "INSERT INTO files VALUES('uuid-3','local.txt','localUser',2000,0)"
            );
        }

        RemoteMirrorDAO.FileRow olderRemote =
                new RemoteMirrorDAO.FileRow(
                        "uuid-3",
                        "remote.txt",
                        "remoteUser",
                        1000L,
                        0
                );

        dao.upsertFileFromRemote(olderRemote);

        try (Statement st = sqliteConn.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT filename, owner, updated_at FROM files WHERE uuid='uuid-3'")) {

            rs.next();
            assertEquals("local.txt", rs.getString(1));
            assertEquals("localUser", rs.getString(2));
            assertEquals(2000L, rs.getLong(3));
        }
    }
}
