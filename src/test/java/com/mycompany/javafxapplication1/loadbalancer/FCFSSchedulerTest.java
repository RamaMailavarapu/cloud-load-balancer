package com.mycompany.javafxapplication1.loadbalancer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FCFSSchedulerTest {

    @Test
    void nextReturnsNullWhenQueueIsEmpty() {
        FCFSScheduler scheduler = new FCFSScheduler();

        assertNull(scheduler.next(), "Empty scheduler should return null");
    }

    @Test
    void submitAndNextReturnsSameRequest() {
        FCFSScheduler scheduler = new FCFSScheduler();
        FileRequest request = new FileRequest("file1.txt", "READ", 1);

        scheduler.submit(request);
        FileRequest result = scheduler.next();

        assertSame(request, result, "Returned request should be the same object submitted");
    }

    @Test
    void schedulerProcessesRequestsInFCFSOrder() {
        FCFSScheduler scheduler = new FCFSScheduler();

        FileRequest r1 = new FileRequest("a.txt", "READ", 1);
        FileRequest r2 = new FileRequest("b.txt", "WRITE", 2);
        FileRequest r3 = new FileRequest("c.txt", "READ", 3);

        scheduler.submit(r1);
        scheduler.submit(r2);
        scheduler.submit(r3);

        assertSame(r1, scheduler.next(), "First request should be processed first");
        assertSame(r2, scheduler.next(), "Second request should be processed second");
        assertSame(r3, scheduler.next(), "Third request should be processed third");
    }

    @Test
    void nextRemovesRequestFromQueue() {
        FCFSScheduler scheduler = new FCFSScheduler();
        FileRequest request = new FileRequest("file.txt", "READ", 1);

        scheduler.submit(request);

        assertNotNull(scheduler.next());
        assertNull(scheduler.next(), "Queue should be empty after removing the only request");
    }
}
