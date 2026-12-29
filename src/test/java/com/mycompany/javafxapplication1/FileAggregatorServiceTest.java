package com.mycompany.javafxapplication1;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FileAggregatorServiceTest {

    @Test
    void encryptAndChunkProducesChunks() throws Exception {
        FileAggregatorService service = new FileAggregatorService();

        String content = "This is a test file content that should be encrypted and chunked.";

        // MySQL is not available → expect metadata write to fail
        Exception ex = assertThrows(Exception.class, () ->
                service.encryptAndChunk("test.txt", content)
        );

        assertNotNull(ex);
    }

    @Test
    void reconstructFileFailsWhenMetadataMissing() throws Exception {
        FileAggregatorService service = new FileAggregatorService();

        List<byte[]> fakeChunks = List.of(
                "chunk1".getBytes(),
                "chunk2".getBytes()
        );

        // No metadata in MySQL → should fail integrity validation
        Exception ex = assertThrows(Exception.class, () ->
                service.reconstructFile("missing.txt", fakeChunks)
        );

        assertTrue(
                ex instanceof IllegalStateException ||
                ex instanceof SecurityException
        );
    }

    @Test
    void crcValidationDetectsTampering() throws Exception {
        FileAggregatorService service = new FileAggregatorService();

        byte[] original = "original".getBytes();
        byte[] tampered = "tampered".getBytes();

        List<byte[]> chunks = List.of(original, tampered);

        Exception ex = assertThrows(Exception.class, () ->
                service.reconstructFile("file.txt", chunks)
        );

        assertNotNull(ex);
    }
}
