package com.mycompany.javafxapplication1.partition;

import java.util.zip.CRC32;

public class CRC32Util {
    public static long compute(byte[] data) {
        CRC32 crc = new CRC32();
        crc.update(data);
        return crc.getValue();
    }

    public static long compute(byte[] data, int len) {
        CRC32 crc = new CRC32();
        crc.update(data, 0, len);
        return crc.getValue();
    }
}
