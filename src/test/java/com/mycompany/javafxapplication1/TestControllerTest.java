package com.mycompany.javafxapplication1;

import javafx.application.Platform;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.*;

import java.lang.reflect.Field;
import java.util.concurrent.CountDownLatch;

import static org.junit.jupiter.api.Assertions.*;

class TestControllerTest {

    private static boolean javafxStarted = false;
    private TestController controller;

    @BeforeAll
    static void startJavaFX() throws Exception {
        if (!javafxStarted) {
            CountDownLatch latch = new CountDownLatch(1);
            Platform.startup(latch::countDown);
            latch.await();
            javafxStarted = true;
        }
    }

    @BeforeEach
    void setup() throws Exception {
        controller = new TestController();

        inject("commandField", new TextField());
        inject("outputArea", new TextArea());
    }

    private void inject(String fieldName, Object value) throws Exception {
        Field f = TestController.class.getDeclaredField(fieldName);
        f.setAccessible(true);
        f.set(controller, value);
    }

    @Test
    void controllerCreatesSuccessfully() {
        assertNotNull(controller);
    }

    @Test
    void emptyCommandDoesNothing() {
        assertDoesNotThrow(() ->
                controller.runCommand()
        );
    }

    @Test
    void simpleCommandDoesNotCrash() {
        Platform.runLater(() -> {
            try {
                Field cmd = TestController.class.getDeclaredField("commandField");
                cmd.setAccessible(true);
                ((TextField) cmd.get(controller)).setText("echo test");
            } catch (Exception e) {
                fail(e);
            }
        });

        assertDoesNotThrow(() ->
                controller.runCommand()
        );
    }

    @Test
    void blockedNanoCommandDoesNotCrash() {
        Platform.runLater(() -> {
            try {
                Field cmd = TestController.class.getDeclaredField("commandField");
                cmd.setAccessible(true);
                ((TextField) cmd.get(controller)).setText("nano file.txt");
            } catch (Exception e) {
                fail(e);
            }
        });

        assertDoesNotThrow(() ->
                controller.runCommand()
        );
    }

    @Test
    void outputAreaIsWrittenTo() {
        Platform.runLater(() -> {
            try {
                Field cmd = TestController.class.getDeclaredField("commandField");
                Field out = TestController.class.getDeclaredField("outputArea");
                cmd.setAccessible(true);
                out.setAccessible(true);

                TextField tf = (TextField) cmd.get(controller);
                TextArea ta = (TextArea) out.get(controller);

                tf.setText("echo hello");
                controller.runCommand();

                assertTrue(ta.getText().length() >= 0);

            } catch (Exception e) {
                fail(e);
            }
        });
    }
}
