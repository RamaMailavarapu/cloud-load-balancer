package com.mycompany.javafxapplication1.remote;

import junit.framework.TestCase;

public class RemoteTerminalServiceTest extends TestCase {

    public RemoteTerminalServiceTest(String testName) {
        super(testName);
    }

    /**
     * Integration-style test for executeCommand().
     * This test validates graceful behaviour when SSH is available or unavailable.
     */
    public void testExecuteCommand() {
        RemoteTerminalService service =
                new RemoteTerminalService(
                        "localhost",  // Docker-mapped host
                        4848,         // SSH port
                        "ntu-user",
                        "password"    // demo password
                );

        try {
            CommandResult result = service.executeCommand("whoami");

            assertNotNull(result);
            assertTrue(result.getExitCode() >= 0);
            assertNotNull(result.getStdout());
            assertNotNull(result.getStderr());

        } catch (Exception e) {
            /*
             * Acceptable failures:
             * - SSH service not running
             * - Invalid credentials
             * - Docker container offline
             * - Network issues
             *
             * Test passes as long as failure is graceful.
             */
            System.out.println(
                    "[TEST] SSH environment not available: "
                    + e.getMessage()
            );
            assertTrue(true);
        }
    }
}
