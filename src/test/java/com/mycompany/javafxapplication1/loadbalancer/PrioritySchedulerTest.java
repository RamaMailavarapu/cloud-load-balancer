package com.mycompany.javafxapplication1.loadbalancer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PrioritySchedulerTest {

    @Test
    void submitAndNextReturnsHighestPriorityFirst() {
        PriorityScheduler scheduler = new PriorityScheduler();

        FileRequest low =
                new FileRequest("user1",
                        FileRequest.Operation.UPLOAD,
                        100,
                        1);

        FileRequest high =
                new FileRequest("user2",
                        FileRequest.Operation.DOWNLOAD,
                        100,
                        5);

        scheduler.submit(low);
        scheduler.submit(high);

        FileRequest first = scheduler.next();
        FileRequest second = scheduler.next();

        assertEquals(high, first);
        assertEquals(low, second);
    }

    @Test
    void agingIncreasesEffectivePriorityOverTime() throws InterruptedException {
        PriorityScheduler scheduler = new PriorityScheduler();

        FileRequest olderLow =
                new FileRequest("user1",
                        FileRequest.Operation.UPLOAD,
                        100,
                        1);

        // wait so aging applies
        Thread.sleep(1200);

        FileRequest newerHigh =
                new FileRequest("user2",
                        FileRequest.Operation.DOWNLOAD,
                        100,
                        2);

        scheduler.submit(olderLow);
        scheduler.submit(newerHigh);

        FileRequest first = scheduler.next();

        // olderLow should overtake due to aging
        assertEquals(olderLow, first);
    }

    @Test
    void nextReturnsNullWhenQueueIsEmpty() {
        PriorityScheduler scheduler = new PriorityScheduler();

        assertNull(scheduler.next());
    }

    @Test
    void submitDoesNotThrowForValidRequest() {
        PriorityScheduler scheduler = new PriorityScheduler();

        FileRequest req =
                new FileRequest("user",
                        FileRequest.Operation.DELETE,
                        50,
                        3);

        assertDoesNotThrow(() -> scheduler.submit(req));
    }
}
