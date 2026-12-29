package com.mycompany.javafxapplication1.remote;

import junit.framework.TestCase;

public class CommandResultTest extends TestCase {

    public CommandResultTest(String testName) {
        super(testName);
    }

    /**
     * Test getExitCode()
     */
    public void testGetExitCode() {
        CommandResult result =
                new CommandResult(0, "OK", "");

        assertEquals(0, result.getExitCode());
    }

    /**
     * Test getStdout()
     */
    public void testGetStdout() {
        CommandResult result =
                new CommandResult(0, "Command output", "");

        assertEquals("Command output", result.getStdout());
    }

    /**
     * Test getStderr()
     */
    public void testGetStderr() {
        CommandResult result =
                new CommandResult(1, "", "Error occurred");

        assertEquals("Error occurred", result.getStderr());
    }

    /**
     * Test toString() format and content
     */
    public void testToString() {
        CommandResult result =
                new CommandResult(127, "OUT", "ERR");

        String text = result.toString();

        assertTrue(text.contains("ExitCode=127"));
        assertTrue(text.contains("STDOUT"));
        assertTrue(text.contains("OUT"));
        assertTrue(text.contains("STDERR"));
        assertTrue(text.contains("ERR"));
    }
}
