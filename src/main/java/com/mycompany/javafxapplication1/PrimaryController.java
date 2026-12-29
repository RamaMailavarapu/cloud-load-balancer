package com.mycompany.javafxapplication1;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.event.ActionEvent;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import java.net.URL;


import java.io.IOException;
import java.lang.reflect.Method;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

public class PrimaryController {

    @FXML
    private Button registerBtn;

    @FXML
    private TextField userTextField;

    @FXML
    private PasswordField passPasswordField;

    // Existing main DB (unchanged)
    private final DB db = App.getDb();

    // Local SQLite cache for offline mode
    private final LocalCacheDB cache = App.getCache();

    // =========================
    // Logging (file + optional MySQL)
    // =========================
    private static final Logger AUDIT = Logger.getLogger("CWK_AUDIT");
    private static boolean auditReady = false;

    private void initAuditLoggerIfNeeded() {
        if (auditReady) return;
        try {
            // Write to project folder (same place as comp20081.db / local_cache.db)
            FileHandler fh = new FileHandler("audit.log", true);
            fh.setFormatter(new SimpleFormatter());
            AUDIT.addHandler(fh);
            AUDIT.setUseParentHandlers(false);
            auditReady = true;
        } catch (Exception e) {
            // If file logging fails, still allow app to run
            e.printStackTrace();
        }
    }

private void logEvent(String username, String action, String details) {
    initAuditLoggerIfNeeded();

    String u = (username == null || username.isBlank()) ? "UNKNOWN" : username.trim();
    String msg = String.format("user=%s | action=%s | details=%s", u, action, details);

    // 1. Keep existing file logging
    AUDIT.info(msg);
    
    // 2. NEW: Log to SQLite + MySQL using existing DB.logEvent() method
    try {
        // Determine result based on action
        String result = "SUCCESS";
        if (action.contains("FAILED") || action.contains("ERROR") || action.contains("EXCEPTION")) {
            result = "FAILED";
        }
        
        // Use your existing DB.logEvent() method which already handles MySQL logging
        db.logEvent("USER_ACTION", "LOGIN_ATTEMPT", "Auth", "User attempted login", "SUCCESS", "UI", null);

        
    } catch (Exception ex) {
        AUDIT.log(Level.WARNING, "Database logging failed: " + ex.getMessage());
    }
}

    // =========================
    // Alert helpers
    // =========================
    private void error(String headerMsg, String contentMsg) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Login Error");
        alert.setHeaderText(headerMsg);
        alert.setContentText(contentMsg);
        alert.showAndWait();
    }

    private void info(String headerMsg, String contentMsg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Info");
        alert.setHeaderText(headerMsg);
        alert.setContentText(contentMsg);
        alert.showAndWait();
    }

    // =========================
    // Register navigation
    // =========================
    @FXML
    private void registerBtnHandler(ActionEvent event) {
        Stage secondaryStage = new Stage();
        Stage primaryStage = (Stage) registerBtn.getScene().getWindow();

        String typedUser = userTextField.getText() == null ? "" : userTextField.getText().trim();
        logEvent(typedUser, "NAVIGATE_REGISTER", "User clicked Register button");

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("register.fxml"));
            Parent root = loader.load();

            Scene scene = new Scene(root, 640, 480);
            URL cssUrl = getClass().getResource("app.css");
            if (cssUrl != null) scene.getStylesheets().add(cssUrl.toExternalForm());
            secondaryStage.setScene(scene);

            secondaryStage.setTitle("Register a New User");
            secondaryStage.show();

            primaryStage.close();

        } catch (Exception e) {
            e.printStackTrace();
            logEvent(typedUser, "NAVIGATE_REGISTER_FAILED", "Could not open register.fxml: " + e.getMessage());
            error("Navigation Error", "Could not open the registration screen.");
        }
    }

    // =========================
    // LOGIN HANDLER (online + offline)
    // =========================
    @FXML
    private void switchToSecondary(ActionEvent event) {

    Stage primaryStage = (Stage) ((Button) event.getSource()).getScene().getWindow();
    Stage secondaryStage = new Stage();

    String username = userTextField.getText() == null ? "" : userTextField.getText().trim();
    String password = passPasswordField.getText() == null ? "" : passPasswordField.getText().trim();

    logEvent(username, "LOGIN_ATTEMPT", "User attempted login");

    if (username.isEmpty() || password.isEmpty()) {
        logEvent(username, "LOGIN_FAILED", "Empty username/password");
        error("Incomplete Login", "Username and Password must be at least ONE character.");
        return;
    }

    try {
        // =========================
        // ONLINE LOGIN (MAIN DB)
        // =========================
        String role = db.validateUser(username, password);

        if (role != null) {
            // Cache session for offline usage
            cache.cacheSession(username, role);

            logEvent(username, "LOGIN_SUCCESS", "Online login success, role=" + role);

            FXMLLoader loader = new FXMLLoader(getClass().getResource("file_management.fxml"));
            Parent root = loader.load();

            Scene scene = new Scene(root, 900, 600);
            URL cssUrl = getClass().getResource("app.css");
            if (cssUrl != null) scene.getStylesheets().add(cssUrl.toExternalForm());

            secondaryStage.setScene(scene);
            secondaryStage.setTitle("Dashboard - File Management (" + username + ")");
            secondaryStage.show();

            primaryStage.close();
            return;
        }

        // ❌ WRONG PASSWORD → NO OFFLINE MODE
        logEvent(username, "LOGIN_FAILED", "Invalid credentials");
        error("Login Failed", "Invalid Username or Password.");

    } catch (Exception ex) {
        // =========================
        // DB FAILURE → OFFLINE MODE
        // =========================
        ex.printStackTrace();
        logEvent(username, "LOGIN_EXCEPTION", "Database unavailable");

        LocalCacheDB.CachedSession cached = cache.getCachedSession();

        if (cached != null && cached.getUsername().equalsIgnoreCase(username)) {

            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Offline Mode");
            confirm.setHeaderText("Main database unavailable");
            confirm.setContentText(
                "Cached session found for '" + cached.getUsername() +
                "' (role: " + cached.getRole() + ").\n\nContinue in OFFLINE mode?"
            );

            if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {

                db.setActiveSession(cached.getUsername(), cached.getRole());

                logEvent(username, "OFFLINE_LOGIN_SUCCESS", "Offline login enabled");

                info("Offline Mode Enabled",
                     "You are now logged in using cached data.\nSome features may be unavailable.");

                try {
                    FXMLLoader loader = new FXMLLoader(getClass().getResource("file_management.fxml"));
                    Parent root = loader.load();

                    Scene scene = new Scene(root, 900, 600);
                    URL cssUrl = getClass().getResource("app.css");
                    if (cssUrl != null) scene.getStylesheets().add(cssUrl.toExternalForm());

                    secondaryStage.setScene(scene);
                    secondaryStage.setTitle("Dashboard - File Management (OFFLINE)");
                    secondaryStage.show();

                    primaryStage.close();
                } catch (IOException e) {
                    error("Navigation Error", "Could not load dashboard.");
                }
            }
        } else {
            error("Login Failed", "Unable to login online or offline.");
        }
    }
}

}
