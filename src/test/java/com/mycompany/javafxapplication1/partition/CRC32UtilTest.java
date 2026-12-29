package com.mycompany.javafxapplication1.partition;

import junit.framework.TestCase;
import java.util.zip.CRC32;

public class CRC32UtilTest extends TestCase {

    public CRC32UtilTest(String testName) {
        super(testName);
    }

    /**
     * Test compute(byte[]) against Java's CRC32 reference
     */
    public void testComputeByteArray() {
        byte[] data = "HELLO_CRC32".getBytes();

        long result = CRC32Util.compute(data);

        CRC32 crc = new CRC32();
        crc.update(data);
        long expected = crc.getValue();

        assertEquals(expected, result);
    }

    /**
     * Test compute(byte[], len) for partial data
     */
    public void testComputeByteArrayWithLength() {
        byte[] data = "PARTIAL_DATA_TEST".getBytes();
        int len = 7;

        long result = CRC32Util.compute(data, len);

        CRC32 crc = new CRC32();
        crc.update(data, 0, len);
        long expected = crc.getValue();

        assertEquals(expected, result);
    }

    /**
     * Test full-length and partial-length consistency
     */
    public void testFullLengthConsistency() {
        byte[] data = "CONSISTENCY_CHECK".getBytes();

        long fullCrc = CRC32Util.compute(data);
        long partialCrc = CRC32Util.compute(data, data.length);

        assertEquals(fullCrc, partialCrc);
    }
}
