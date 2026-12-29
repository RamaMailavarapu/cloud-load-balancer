package com.mycompany.javafxapplication1;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MySQLRequirementTestTest {

    /**
     * Verifies that the MySQL requirement check
     * runs without throwing exceptions.
     *
     * This test does NOT require MySQL to be running.
     */
    @Test
    void mysqlRequirementCheckRunsSafely() {

        assertDoesNotThrow(() -> {
            MySQLRequirementTest.main(new String[]{});
        });
    }
}
