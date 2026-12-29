package com.mycompany.javafxapplication1;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

class LogHistoryControllerTest {

    /**
     * Admin-only protection is enforced.
     * We invoke initialize() via reflection so JavaFX UI
     * controls are NOT required.
     */
    @Test
    void nonAdminUserIsBlockedFromLogHistory() throws Exception {

        // Force non-admin role
        DB db = App.getDb();
        db.setActiveUser("user1", "standard");

        LogHistoryController controller = new LogHistoryController();

        Method init = LogHistoryController.class
                .getDeclaredMethod("initialize");
        init.setAccessible(true);

        Exception ex = assertThrows(Exception.class, () -> init.invoke(controller));

        // Root cause must be SecurityException
        Throwable cause = ex.getCause();
        assertNotNull(cause);
        assertTrue(cause instanceof SecurityException);
        assertEquals("Admin only", cause.getMessage());
    }

    /**
     * Admin access does not throw security exception.
     * UI fields are not touched in this test.
     */
    @Test
    void adminUserPassesSecurityCheck() throws Exception {

        DB db = App.getDb();
        db.setActiveUser("admin", "admin");

        LogHistoryController controller = new LogHistoryController();

        Method init = LogHistoryController.class
                .getDeclaredMethod("initialize");
        init.setAccessible(true);

        // Should NOT throw SecurityException
        try {
            init.invoke(controller);
        } catch (Exception ex) {
            // If it fails, it must NOT be due to security
            assertFalse(ex.getCause() instanceof SecurityException);
        }
    }
}
