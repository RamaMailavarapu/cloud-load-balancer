package com.mycompany.javafxapplication1;

import junit.framework.TestCase;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * JUnit 3 tests for AccountController using reflection
 */
public class AccountControllerTest extends TestCase {

    private AccountController controller;
    private DB db;

    @Override
    protected void setUp() throws Exception {
        super.setUp();

        db = App.getDb();
        controller = new AccountController();

        // Inject JavaFX controls using reflection
        setPrivateField("usernameLabel", new Label());
        setPrivateField("newPasswordField", new PasswordField());
    }

    /* =========================
       Helper: set private field
       ========================= */
    private void setPrivateField(String fieldName, Object value) throws Exception {
        Field f = AccountController.class.getDeclaredField(fieldName);
        f.setAccessible(true);
        f.set(controller, value);
    }

    private Object getPrivateField(String fieldName) throws Exception {
        Field f = AccountController.class.getDeclaredField(fieldName);
        f.setAccessible(true);
        return f.get(controller);
    }

    private void invokePrivateMethod(String methodName) throws Exception {
        Method m = AccountController.class.getDeclaredMethod(methodName, javafx.event.ActionEvent.class);
        m.setAccessible(true);
        m.invoke(controller, new Object[]{null});
    }

    /* =========================
       TEST CASES
       ========================= */

    /** TC-AC-01: initialize with active user */
    public void testInitializeWithActiveUser() throws Exception {
        db.setActiveSession("admin", "admin");

        controller.initialize();

        Label label = (Label) getPrivateField("usernameLabel");
        assertEquals("Logged in as: admin", label.getText());
    }

    /** TC-AC-02: initialize without active user */
    public void testInitializeWithoutActiveUser() throws Exception {
        db.logout();

        controller.initialize();

        Label label = (Label) getPrivateField("usernameLabel");
        assertEquals("Logged in as: (unknown)", label.getText());
    }

    /** TC-AC-03: valid password update */
    public void testUpdatePasswordValid() throws Exception {
        db.setActiveSession("admin", "admin");

        PasswordField pf = (PasswordField) getPrivateField("newPasswordField");
        pf.setText("newpass123");

        invokePrivateMethod("handleUpdatePassword");

        String role = db.validateUser("admin", "newpass123");
        assertEquals("admin", role);
    }

    /** TC-AC-04: empty password rejected */
    public void testUpdatePasswordEmpty() throws Exception {
        db.setActiveSession("admin", "admin");

        PasswordField pf = (PasswordField) getPrivateField("newPasswordField");
        pf.setText("");

        invokePrivateMethod("handleUpdatePassword");

        // Old password should still work
        String role = db.validateUser("admin", "admin");
        assertEquals("admin", role);
    }

    /** TC-AC-05: no active user */
    public void testUpdatePasswordNoActiveUser() throws Exception {
        db.logout();

        PasswordField pf = (PasswordField) getPrivateField("newPasswordField");
        pf.setText("whatever");

        invokePrivateMethod("handleUpdatePassword");

        // No exception = PASS
        assertTrue(true);
    }
}
