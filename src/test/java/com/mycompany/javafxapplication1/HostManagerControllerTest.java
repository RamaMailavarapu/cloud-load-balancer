package com.mycompany.javafxapplication1;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

class HostManagerControllerTest {

    @Test
    void controllerClassLoadsSuccessfully() {
        assertDoesNotThrow(() -> {
            Class.forName("com.mycompany.javafxapplication1.HostManagerController");
        });
    }

    @Test
    void requiredFxmlHandlerMethodsExist() throws Exception {
        Class<?> clazz = HostManagerController.class;

        // Core Host Manager actions
        assertNotNull(clazz.getDeclaredMethod(
                "handleListContainers", javafx.event.ActionEvent.class));

        assertNotNull(clazz.getDeclaredMethod(
                "handleApplyScaling", javafx.event.ActionEvent.class));

        assertNotNull(clazz.getDeclaredMethod(
                "handleRunSingleContainer", javafx.event.ActionEvent.class));

        // Navigation actions
        assertNotNull(clazz.getDeclaredMethod(
                "handleFileManagement", javafx.event.ActionEvent.class));

        assertNotNull(clazz.getDeclaredMethod(
                "handleAdvancedPanel", javafx.event.ActionEvent.class));

        assertNotNull(clazz.getDeclaredMethod(
                "handleLogout", javafx.event.ActionEvent.class));
    }

    @Test
    void runDockerCommandMethodExists() throws Exception {
        Method m = HostManagerController.class.getDeclaredMethod(
                "runDockerCommand", String[].class);

        assertNotNull(m);
        assertTrue(m.getReturnType().equals(String.class));
    }
}
