package com.mycompany.javafxapplication1.loadbalancer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FileRequestTest {

    @Test
    void constructorAndGettersWorkCorrectly() {
        FileRequest request = new FileRequest(
                "alice",
                FileRequest.Operation.UPLOAD,
                1024L,
                5
        );

        assertEquals("alice", request.getUser());
        assertEquals(FileRequest.Operation.UPLOAD, request.getOperation());
        assertEquals(1024L, request.getSize());
        assertEquals(5, request.getBasePriority());
        assertTrue(request.getArrivalTime() > 0);
    }

    @Test
    void effectivePriorityIsAtLeastBasePriority() {
        FileRequest request = new FileRequest(
                "bob",
                FileRequest.Operation.DOWNLOAD,
                2048L,
                3
        );

        int effective = request.getEffectivePriority();

        assertTrue(
                effective >= request.getBasePriority(),
                "Effective priority must be >= base priority"
        );
    }

    @Test
    void agingIncreasesPriorityOverTime() throws InterruptedException {
        FileRequest request = new FileRequest(
                "charlie",
                FileRequest.Operation.DELETE,
                512L,
                1
        );

        int initialPriority = request.getEffectivePriority();

        // wait > 1 second to trigger aging
        Thread.sleep(1100);

        int agedPriority = request.getEffectivePriority();

        assertTrue(
                agedPriority > initialPriority,
                "Priority should increase due to aging mechanism"
        );
    }

    @Test
    void toStringContainsUsefulInformation() {
        FileRequest request = new FileRequest(
                "dave",
                FileRequest.Operation.UPLOAD,
                4096L,
                7
        );

        String text = request.toString();

        assertTrue(text.contains("dave"));
        assertTrue(text.contains("UPLOAD"));
        assertTrue(text.contains("basePriority"));
        assertTrue(text.contains("effectivePriority"));
    }
}
