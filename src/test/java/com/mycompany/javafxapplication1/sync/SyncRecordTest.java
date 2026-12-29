package com.mycompany.javafxapplication1.sync;

import junit.framework.TestCase;

public class SyncRecordTest extends TestCase {

    public SyncRecordTest(String testName) {
        super(testName);
    }

    /**
     * Test constructor assigns all fields correctly (UPSERT)
     */
    public void testConstructorWithPayload() {
        SyncRecord record = new SyncRecord(
                1L,
                "files",
                "uuid-123",
                "UPSERT",
                "{\"uuid\":\"uuid-123\"}",
                1000L,
                "PENDING",
                0
        );

        assertEquals(1L, record.id);
        assertEquals("files", record.tableName);
        assertEquals("uuid-123", record.rowUuid);
        assertEquals("UPSERT", record.operation);
        assertEquals("{\"uuid\":\"uuid-123\"}", record.payloadJson);
        assertEquals(1000L, record.updatedAt);
        assertEquals("PENDING", record.status);
        assertEquals(0, record.retries);
    }

    /**
     * Test constructor with null payload (DELETE)
     */
    public void testConstructorWithoutPayload() {
        SyncRecord record = new SyncRecord(
                2L,
                "files",
                "uuid-456",
                "DELETE",
                null,
                2000L,
                "PENDING",
                1
        );

        assertEquals(2L, record.id);
        assertEquals("files", record.tableName);
        assertEquals("uuid-456", record.rowUuid);
        assertEquals("DELETE", record.operation);
        assertNull(record.payloadJson);
        assertEquals(2000L, record.updatedAt);
        assertEquals("PENDING", record.status);
        assertEquals(1, record.retries);
    }
}
