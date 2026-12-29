package com.mycompany.javafxapplication1;

import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.*;

import java.lang.reflect.Field;
import java.util.concurrent.CountDownLatch;

import static org.junit.jupiter.api.Assertions.*;

class PrimaryControllerTest {

    private static boolean javafxStarted = false;
    private PrimaryController controller;

    @BeforeAll
    static void initJavaFX() throws Exception {
        if (!javafxStarted) {
            CountDownLatch latch = new CountDownLatch(1);
            Platform.startup(latch::countDown);
            latch.await();
            javafxStarted = true;
        }
    }

    @BeforeEach
    void setup() throws Exception {
        controller = new PrimaryController();

        // Inject dummy UI controls via reflection
        inject("registerBtn", new Button());
        inject("userTextField", new TextField());
        inject("passPasswordField", new PasswordField());
    }

    private void inject(String fieldName, Object value) throws Exception {
        Field f = PrimaryController.class.getDeclaredField(fieldName);
        f.setAccessible(true);
        f.set(controller, value);
    }

    @Test
    void controllerCreatesSuccessfully() {
        assertNotNull(controller);
    }

    @Test
    void registerHandlerDoesNotCrashWithEmptyUser() {
        assertDoesNotThrow(() ->
                controller.registerBtnHandler(null)
        );
    }

    @Test
    void loginWithEmptyCredentialsDoesNotCrash() {
        assertDoesNotThrow(() ->
                controller.switchToSecondary(null)
        );
    }
}
