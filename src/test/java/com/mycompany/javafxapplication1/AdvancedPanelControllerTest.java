package com.mycompany.javafxapplication1;

import junit.framework.TestCase;
import javafx.scene.control.*;
import javafx.scene.control.TableView;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * JUnit 3 tests for AdvancedPanelController
 * Uses reflection to access private members (MVC-safe)
 */
public class AdvancedPanelControllerTest extends TestCase {

    private AdvancedPanelController controller;
    private DB db;

    @Override
    protected void setUp() throws Exception {
        super.setUp();

        db = App.getDb();
        controller = new AdvancedPanelController();

        // Inject required JavaFX controls
        inject("loggedInLabel", new Label());
        inject("advancedBtn", new Button());
        inject("promoteBtn", new Button());
        inject("demoteBtn", new Button());
        inject("deleteUserBtn", new Button());
        inject("hmServiceField", new TextField());
        inject("hmScaleField", new TextField());
        inject("hmOutputArea", new TextArea());
        inject("userTableView", new TableView<User>());
    }

    /* =========================
       Reflection helpers
       ========================= */
    private void inject(String field, Object value) throws Exception {
        Field f = AdvancedPanelController.class.getDeclaredField(field);
        f.setAccessible(true);
        f.set(controller, value);
    }

    private Object get(String field) throws Exception {
        Field f = AdvancedPanelController.class.getDeclaredField(field);
        f.setAccessible(true);
        return f.get(controller);
    }

    private void callInitialize() throws Exception {
        Method m = AdvancedPanelController.class.getDeclaredMethod("initialize");
        m.setAccessible(true);
        m.invoke(controller);
    }

    /* =========================
       TEST CASES
       ========================= */

    /** TC-AP-01: Admin user allowed */
    public void testInitializeAdminAllowed() throws Exception {
        db.setActiveSession("admin", "admin");

        callInitialize();

        Label label = (Label) get("loggedInLabel");
        assertTrue(label.getText().contains("admin"));
    }

    /** TC-AP-02: Non-admin blocked */
    public void testInitializeNonAdminBlocked() throws Exception {
        db.setActiveSession("user1", "standard");

        callInitialize();

        Button promote = (Button) get("promoteBtn");
        assertTrue(promote.isDisabled());
    }

    /** TC-AP-03: No active user blocked */
    public void testInitializeNoActiveUser() throws Exception {
        db.logout();

        callInitialize();

        Button promote = (Button) get("promoteBtn");
        assertTrue(promote.isDisabled());
    }

    /** TC-AP-04: Refresh users does not throw */
    public void testRefreshUsersSafe() throws Exception {
        db.setActiveSession("admin", "admin");

        Method refresh = AdvancedPanelController.class
                .getDeclaredMethod("handleRefresh", javafx.event.ActionEvent.class);
        refresh.setAccessible(true);
        refresh.invoke(controller, new Object[]{null});

        assertTrue(true); // no exception = PASS
    }

    /** TC-AP-05: Logout clears session */
    public void testLogoutClearsSession() throws Exception {
        db.setActiveSession("admin", "admin");

        Method logout = AdvancedPanelController.class
                .getDeclaredMethod("handleLogout", javafx.event.ActionEvent.class);
        logout.setAccessible(true);
        logout.invoke(controller, new Object[]{null});

        assertNull(db.getActiveUser());
        assertNull(db.getActiveRole());
    }
}
