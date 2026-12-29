package com.mycompany.javafxapplication1;

import javafx.application.Platform;
import javafx.scene.control.*;
import org.junit.jupiter.api.*;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.concurrent.CountDownLatch;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class FileManagementControllerTest {

    private FileManagementController controller;

    /* ===============================
       Start JavaFX Toolkit ONCE
       =============================== */
    @BeforeAll
    void initJavaFX() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        Platform.startup(latch::countDown);
        latch.await();
    }

    @BeforeEach
    void setup() throws Exception {
        controller = new FileManagementController();

        inject("fileTableView", new TableView<>());
        inject("colFileName", new TableColumn<>());
        inject("colFileSize", new TableColumn<>());
        inject("colOwner", new TableColumn<>());

        inject("fileNameField", new TextField());
        inject("fileContentArea", new TextArea());

        inject("saveBtn", new Button());
        inject("deleteBtn", new Button());
        inject("shareBtn", new Button());
        inject("newBtn", new Button());

        inject("loggedInLabel", new Label());
        inject("modeLabel", new Label());
        inject("statusLabel", new Label());

        inject("accountBtn", new Button());
        inject("fileBtn", new Button());
        inject("terminalBtn", new Button());
        inject("advancedBtn", new Button());
        inject("logHistoryBtn", new Button());
        inject("logoutBtn", new Button());
    }

    /* ===============================
       Reflection helpers
       =============================== */
    private void inject(String fieldName, Object value) throws Exception {
        Field f = FileManagementController.class.getDeclaredField(fieldName);
        f.setAccessible(true);
        f.set(controller, value);
    }

    private Object get(String fieldName) throws Exception {
        Field f = FileManagementController.class.getDeclaredField(fieldName);
        f.setAccessible(true);
        return f.get(controller);
    }

    private void call(String methodName) throws Exception {
        Method m = FileManagementController.class
                .getDeclaredMethod(methodName, javafx.event.ActionEvent.class);
        m.setAccessible(true);
        m.invoke(controller, new Object[]{null});
    }

    /* ===============================
       Tests
       =============================== */

    @Test
    void controllerCreatesSuccessfully() {
        assertNotNull(controller);
    }

    @Test
    void newFileClearsEditor() throws Exception {
        ((TextField) get("fileNameField")).setText("test.txt");
        ((TextArea) get("fileContentArea")).setText("content");

        call("handleNew");

        assertEquals("", ((TextField) get("fileNameField")).getText());
        assertEquals("", ((TextArea) get("fileContentArea")).getText());
    }

    @Test
    void saveWithEmptyFilenameDoesNotCrash() throws Exception {
        ((TextField) get("fileNameField")).setText("");
        ((TextArea) get("fileContentArea")).setText("data");

        assertDoesNotThrow(() -> call("handleSave"));
    }

    @Test
    void deleteWithoutSelectionDoesNotCrash() throws Exception {
        assertDoesNotThrow(() -> call("handleDelete"));
    }

    @Test
    void shareWithoutSelectionDoesNotCrash() throws Exception {
        assertDoesNotThrow(() -> call("handleShare"));
    }

    @Test
    void logoutDoesNotCrash() throws Exception {
        assertDoesNotThrow(() -> call("handleLogout"));
    }
}
