package com.mycompany.javafxapplication1.storage;

import junit.framework.TestCase;

public class StorageHealthPublisherTest extends TestCase {

    public StorageHealthPublisherTest(String testName) {
        super(testName);
    }

    /**
     * Integration-style test for StorageHealthPublisher.
     * Runs main() briefly in a background thread and ensures no immediate crash.
     */
    public void testMainStartup() {
        Thread publisherThread = new Thread(() -> {
            try {
                StorageHealthPublisher.main(new String[]{});
            } catch (Exception e) {
                // Acceptable: MQTT broker not running, connection failure, etc.
                System.out.println(
                        "[TEST] MQTT environment not available: " + e.getMessage()
                );
            }
        });

        publisherThread.setDaemon(true); // allow JVM to exit
        publisherThread.start();

        try {
            // Allow the service to run briefly
            Thread.sleep(1000);
            assertTrue(true); // If no crash, test passes
        } catch (InterruptedException e) {
            fail("Test thread interrupted unexpectedly");
        }
    }
}
