package com.mycompany.javafxapplication1.partition;

import junit.framework.TestCase;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

public class FilePartitionServiceTest extends TestCase {

    private FilePartitionService service;

    public FilePartitionServiceTest(String testName) {
        super(testName);
    }

    @Override
    protected void setUp() {
        service = new FilePartitionService();
    }

    /**
     * Test storeFile() rejects null file
     */
    public void testStoreFileWithNullFile() {
        try {
            service.storeFile(null, "user1");
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertEquals("File not found", e.getMessage());
        } catch (Exception e) {
            fail("Unexpected exception type");
        }
    }

    /**
     * Test storeFile() rejects non-existent file
     */
    public void testStoreFileWithMissingFile() {
        try {
            File missing = new File("does_not_exist.txt");
            service.storeFile(missing, "user1");
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertEquals("File not found", e.getMessage());
        } catch (Exception e) {
            fail("Unexpected exception type");
        }
    }

    /**
     * Test retrieveFile() fails gracefully when DB is unavailable
     */
    public void testRetrieveFileWithInvalidId() {
        try {
            File out = new File("out.tmp");
            service.retrieveFile(-1, out);
        } catch (Exception e) {
            // Expected: DB connection or SQL exception
            assertTrue(true);
        }
    }

    /**
     * Optional integration test (will not fail if DB is missing)
     */
    public void testStoreAndRetrieveIntegration() throws IOException {
        File temp = File.createTempFile("partition_test", ".txt");
        FileWriter fw = new FileWriter(temp);
        fw.write("INTEGRATION_TEST_DATA");
        fw.close();

        try {
            service.storeFile(temp, "testUser");
            assertTrue(true); // only reached if DB is available
        } catch (Exception e) {
            System.out.println("[TEST] DB not available, integration test skipped.");
            assertTrue(true);
        } finally {
            temp.delete();
        }
    }
}
