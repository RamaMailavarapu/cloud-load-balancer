package com.mycompany.javafxapplication1;

import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.text.Text;
import org.junit.jupiter.api.*;

import java.lang.reflect.Field;
import java.util.concurrent.CountDownLatch;

import static org.junit.jupiter.api.Assertions.*;

class RegisterControllerTest {

    private static boolean javafxStarted = false;
    private RegisterController controller;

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
        controller = new RegisterController();

        // Inject dummy UI controls
        inject("registerBtn", new Button());
        inject("backLoginBtn", new Button());
        inject("passPasswordField", new PasswordField());
        inject("rePassPasswordField", new PasswordField());
        inject("userTextField", new TextField());
        inject("fileText", new Text());
        inject("selectBtn", new Button());
    }

    private void inject(String fieldName, Object value) throws Exception {
        Field f = RegisterController.class.getDeclaredField(fieldName);
        f.setAccessible(true);
        f.set(controller, value);
    }

    @Test
    void controllerCreatesSuccessfully() {
        assertNotNull(controller);
    }

    @Test
    void registerWithEmptyFieldsDoesNotCrash() {
        assertDoesNotThrow(() ->
                controller.registerBtnHandler(null)
        );
    }

    @Test
    void backToLoginDoesNotCrash() {
        assertDoesNotThrow(() ->
                controller.backLoginBtnHandler(null)
        );
    }

    @Test
    void selectFileHandlerDoesNotCrashWithoutStage() {
        assertDoesNotThrow(() ->
                controller.selectBtnHandler(null)
        );
    }
}
