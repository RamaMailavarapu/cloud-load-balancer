package com.mycompany.javafxapplication1.loadbalancer;

import junit.framework.TestCase;

public class RoundRobinSchedulerTest extends TestCase {

    public RoundRobinSchedulerTest(String testName) {
        super(testName);
    }

    /**
     * Test submit() stores requests correctly
     */
    public void testSubmit() {
        RoundRobinScheduler scheduler = new RoundRobinScheduler();

        FileRequest r1 = new FileRequest("file1.txt", 1);
        FileRequest r2 = new FileRequest("file2.txt", 1);

        scheduler.submit(r1);
        scheduler.submit(r2);

        assertNotNull(scheduler.next());
    }

    /**
     * Test next() returns null when empty
     */
    public void testNextWhenEmpty() {
        RoundRobinScheduler scheduler = new RoundRobinScheduler();
        assertNull(scheduler.next());
    }

    /**
     * Test round-robin order
     */
    public void testRoundRobinOrder() {
        RoundRobinScheduler scheduler = new RoundRobinScheduler();

        FileRequest r1 = new FileRequest("file1.txt", 1);
        FileRequest r2 = new FileRequest("file2.txt", 1);
        FileRequest r3 = new FileRequest("file3.txt", 1);

        scheduler.submit(r1);
        scheduler.submit(r2);
        scheduler.submit(r3);

        assertEquals(r1, scheduler.next());
        assertEquals(r2, scheduler.next());
        assertEquals(r3, scheduler.next());
        assertNull(scheduler.next()); // all removed
    }

    /**
     * Test index wraps correctly
     */
    public void testIndexWrapAround() {
        RoundRobinScheduler scheduler = new RoundRobinScheduler();

        FileRequest r1 = new FileRequest("file1.txt", 1);
        FileRequest r2 = new FileRequest("file2.txt", 1);

        scheduler.submit(r1);
        scheduler.submit(r2);

        assertEquals(r1, scheduler.next());
        scheduler.submit(r1); // reinsert
        assertEquals(r2, scheduler.next());
        assertEquals(r1, scheduler.next());
    }
}
