package com.mycompany.javafxapplication1;

import com.mycompany.hostmanager.HostManagerApp;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HostManagerAppTest {

    @Test
    void hostManagerClassLoadsSuccessfully() {
        // This test verifies that the HostManagerApp class
        // can be loaded by the JVM without errors.
        assertDoesNotThrow(() -> {
            Class.forName("com.mycompany.hostmanager.HostManagerApp");
        });
    }

    @Test
    void mainMethodExists() throws Exception {
        // Verify that a main(String[]) method exists
        var method = HostManagerApp.class.getMethod("main", String[].class);
        assertNotNull(method);
    }
}
