package com.mycompany.javafxapplication1.loadbalancer;

import junit.framework.TestCase;

public class SchedulerTest extends TestCase {

    private Scheduler scheduler;

    public SchedulerTest(String testName) {
        super(testName);
    }

    @Override
    protected void setUp() {
        // Use a real implementation of Scheduler
        scheduler = new RoundRobinScheduler();
    }

    /**
     * Test submit() does not throw and stores request
     */
    public void testSubmit() {
        FileRequest request = new FileRequest("file1.txt", 1);
        scheduler.submit(request);

        FileRequest result = scheduler.next();
        assertNotNull(result);
        assertEquals(request, result);
    }

    /**
     * Test next() returns null when no requests exist
     */
    public void testNextWhenEmpty() {
        FileRequest result = scheduler.next();
        assertNull(result);
    }

    /**
     * Test multiple submits follow scheduler contract
     */
    public void testMultipleSubmits() {
        FileRequest r1 = new FileRequest("file1.txt", 1);
        FileRequest r2 = new FileRequest("file2.txt", 1);

        scheduler.submit(r1);
        scheduler.submit(r2);

        assertEquals(r1, scheduler.next());
        assertEquals(r2, scheduler.next());
        assertNull(scheduler.next());
    }
}
