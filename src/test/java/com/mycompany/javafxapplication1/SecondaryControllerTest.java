package com.mycompany.javafxapplication1;

import javafx.application.Platform;
import javafx.scene.control.*;
import org.junit.jupiter.api.*;

import java.lang.reflect.Field;
import java.util.concurrent.CountDownLatch;

import static org.junit.jupiter.api.Assertions.*;

class SecondaryControllerTest {

    private static boolean javafxStarted = false;
    private SecondaryController controller;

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
        controller = new SecondaryController();

        // Inject dummy UI components
        inject("userTextField", new TextField());
        inject("customTextField", new TextField());
        inject("dataTableView", new TableView<User>());
        inject("secondaryButton", new Button());
        inject("refreshBtn", new Button());
    }

    private void inject(String fieldName, Object value) throws Exception {
        Field f = SecondaryController.class.getDeclaredField(fieldName);
        f.setAccessible(true);
        f.set(controller, value);
    }

    @Test
    void controllerCreatesSuccessfully() {
        assertNotNull(controller);
    }

    @Test
    void initialiseDoesNotCrash() {
        String[] userInfo = {"testuser", "standard"};
        assertDoesNotThrow(() ->
                controller.initialise(userInfo)
        );
    }

    @Test
    void refreshHandlerDoesNotCrash() {
        assertDoesNotThrow(() ->
                controller.RefreshBtnHandler(null)
        );
    }

    @Test
    void logoutDoesNotCrash() {
        assertDoesNotThrow(() ->
                controller.switchToPrimary(null)
        );
    }

    @Test
    void promoteWithoutSelectionDoesNotCrash() {
        assertDoesNotThrow(() ->
                controller.handlePromoteToAdmin(null)
        );
    }

    @Test
    void demoteWithoutSelectionDoesNotCrash() {
        assertDoesNotThrow(() ->
                controller.handleDemoteToStandard(null)
        );
    }

    @Test
    void deleteWithoutSelectionDoesNotCrash() {
        assertDoesNotThrow(() ->
                controller.handleDeleteAccount(null)
        );
    }

    @Test
    void openUpdatePasswordDialogDoesNotCrash() {
        assertDoesNotThrow(() ->
                controller.openUpdatePasswordDialog(null)
        );
    }
}
