package com.mycompany.javafxapplication1;

import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Optional;

import com.mycompany.javafxapplication1.mqtt.MqttClientFactory;
import com.mycompany.javafxapplication1.mqtt.Topics;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttMessage;


public class AdvancedPanelController {

    // ===== Left dashboard =====
    @FXML
    private Button accountBtn;

    @FXML
    private Button fileBtn;

    @FXML
    private Button terminalBtn;

    @FXML
    private Button advancedBtn;

    @FXML
    private Button logoutBtn;

    @FXML
    private Label loggedInLabel;

    // ===== TabPane + tabs (optional, but nice to have) =====
    @FXML
    private TabPane advancedTabPane;

    @FXML
    private Tab userManagementTab;

    @FXML
    private Tab hostManagerTab;

    // ===== User Management tab =====
    @FXML
    private TableView<User> userTableView;

    @FXML
    private TableColumn<User, String> colUser;

    @FXML
    private TableColumn<User, String> colPass;

    @FXML
    private TableColumn<User, String> colRole;

    @FXML
    private Button promoteBtn;

    @FXML
    private Button demoteBtn;

    @FXML
    private Button deleteUserBtn;

    @FXML
    private Button refreshBtn;
    


    // ===== Host Manager tab =====
    @FXML
    private TextField hmServiceField;

    @FXML
    private TextField hmScaleField;

    @FXML
    private TextArea hmOutputArea;

    // shared DB instance
    private final DB db = App.getDb();

    // ==============================
    // Initialise – called automatically
    // ==============================
    @FXML
    private void initialize() {
        String username = db.getActiveUser();
        String role     = db.getActiveRole();

        // If somehow opened without login
        if (username == null || role == null) {
            showAlert("Error", "No Active User",
                    "Please log in first.", Alert.AlertType.ERROR);
            setUserActionButtonsEnabled(false);
            setHostManagerControlsEnabled(false);
            return;
        }

        // Only admins can use Advanced Panel
        if (!"admin".equalsIgnoreCase(role)) {
            
            // Log Unauthorised attempt
             AuditLogger.get().warn(
                    username,
                    "UNAUTHORISED_ADMIN_PANEL_ACCESS",
                    "Non-admin attempted to access Advanced Panel"
             );
            
            showAlert("Not Authorised", "Admin Only",
                    "Only admin users can access the Advanced Panel.",
                    Alert.AlertType.ERROR);
            setUserActionButtonsEnabled(false);
            setHostManagerControlsEnabled(false);
            return;
        }
        
        // LOG ADMIN ACCESS
        
        AuditLogger.get().info(
        username,
        "ADMIN_PANEL_OPEN",
        "Advanced panel accessed"
        );


        if (loggedInLabel != null) {
            loggedInLabel.setText("Logged in as: " + username + " (" + role + ")");
        }

        // Advanced Panel is the current section
        if (advancedBtn != null) {
            advancedBtn.setDisable(true);
        }

        // ===== USER MANAGEMENT TABLE SETUP =====
        if (colUser != null) colUser.setCellValueFactory(new PropertyValueFactory<>("username"));
        if (colPass != null) colPass.setCellValueFactory(new PropertyValueFactory<>("hashedPassword"));
        if (colRole != null) colRole.setCellValueFactory(new PropertyValueFactory<>("role"));

        setUserActionButtonsEnabled(false);

        if (userTableView != null) {
            userTableView.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
                setUserActionButtonsEnabled(newVal != null);
            });
        }

        refreshUsers();

        // ===== HOST MANAGER SETUP =====
        if (hmOutputArea != null) {
            hmOutputArea.setEditable(false);
        }
        // Host manager controls are allowed (admin only)
        setHostManagerControlsEnabled(true);
    }

    // ==============================
    // Helper methods
    // ==============================
    private void setUserActionButtonsEnabled(boolean enabled) {
        if (promoteBtn != null) promoteBtn.setDisable(!enabled);
        if (demoteBtn != null)  demoteBtn.setDisable(!enabled);
        if (deleteUserBtn != null) deleteUserBtn.setDisable(!enabled);
    }

    private void setHostManagerControlsEnabled(boolean enabled) {
        if (hmServiceField != null) hmServiceField.setDisable(!enabled);
        if (hmScaleField != null)   hmScaleField.setDisable(!enabled);
        // Host Manager buttons are wired by onAction only,
        // so disabling fields is usually enough; but you
        // can also give them fx:id and disable them here.
    }

    private void showAlert(String title, String header, String content, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private Stage getCurrentStage() {
        return (Stage) logoutBtn.getScene().getWindow();
    }

    private void switchScene(String fxmlName, String title) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlName));
            Parent root = loader.load();
            Stage stage = getCurrentStage();
            Scene scene = new Scene(root, 900, 600);
scene.getStylesheets().add(
    getClass().getResource("app.css").toExternalForm()
);
stage.setScene(scene);

            stage.setTitle(title);
        } catch (IOException e) {
            e.printStackTrace();
            showAlert("Error", "Navigation Error",
                    "Could not open " + title + ".", Alert.AlertType.ERROR);
        }
    }

    private void backToLoginWindow() {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("primary.fxml"));
            Stage newStage = new Stage();
            newStage.setScene(new Scene(root, 640, 480));
            newStage.setTitle("Login");
            newStage.show();

            getCurrentStage().close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // ==============================
    // USER MANAGEMENT – load / refresh
    // ==============================
    private void refreshUsers() {
        if (userTableView == null) return;

        try {
            ObservableList<User> users = db.getAllUsers();
            userTableView.setItems(users);
        } catch (ClassNotFoundException e) {
            e.printStackTrace();
            showAlert("Error", "Load Users Failed",
                    "Could not load users from the database.\n" + e.getMessage(),
                    Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleRefresh(ActionEvent event) {
        refreshUsers();
    }

    // ==============================
    // USER MANAGEMENT – promote / demote / delete
    // ==============================
    @FXML
    private void handlePromote(ActionEvent event) {
        if (userTableView == null) return;

        User selected = userTableView.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        String username = selected.getUsername();

        try {
            boolean ok = db.updateUserRole(username, "admin");
            if (ok) {
                
                AuditLogger.get().warn(
                db.getActiveUser(),
                "PROMOTE_USER",
                "Promoted user '" + username + "' to admin"
            );
                
                
                showAlert("Success", "User Promoted",
                        "User '" + username + "' is now an admin.",
                        Alert.AlertType.INFORMATION);
                refreshUsers();
            } else {
                showAlert("Error", "Promotion Failed",
                        "Could not promote user '" + username + "'.",
                        Alert.AlertType.ERROR);
            }
        } catch (ClassNotFoundException e) {
            e.printStackTrace();
            showAlert("Error", "Promotion Failed",
                    "An error occurred while promoting the user.",
                    Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleDemote(ActionEvent event) {
        if (userTableView == null) return;

        User selected = userTableView.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        String username = selected.getUsername();

        // Prevent demoting default admin
        if ("admin".equalsIgnoreCase(username)) {
            showAlert("Error", "Operation Not Allowed",
                    "The default 'admin' account cannot be demoted.",
                    Alert.AlertType.ERROR);
            return;
        }

        try {
            boolean ok = db.updateUserRole(username, "standard");
            if (ok) {
                
                AuditLogger.get().warn(
                db.getActiveUser(),
                "DEMOTE_USER",
                "Demoted user '" + username + "' to standard"
            );
                
                showAlert("Success", "User Demoted",
                        "User '" + username + "' is now a standard user.",
                        Alert.AlertType.INFORMATION);
                refreshUsers();
            } else {
                showAlert("Error", "Demotion Failed",
                        "Could not demote user '" + username + "'.",
                        Alert.AlertType.ERROR);
            }
        } catch (ClassNotFoundException e) {
            e.printStackTrace();
            showAlert("Error", "Demotion Failed",
                    "An error occurred while demoting the user.",
                    Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleDeleteUser(ActionEvent event) {
        if (userTableView == null) return;

        User selected = userTableView.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        String username   = selected.getUsername();
        String activeUser = db.getActiveUser();

        if ("admin".equalsIgnoreCase(username)) {
            showAlert("Error", "Operation Not Allowed",
                    "The default 'admin' account cannot be deleted.",
                    Alert.AlertType.ERROR);
            return;
        }

        if (username.equalsIgnoreCase(activeUser)) {
            showAlert("Error", "Operation Not Allowed",
                    "You cannot delete your own account while logged in.",
                    Alert.AlertType.ERROR);
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Deletion");
        confirm.setHeaderText("Delete User");
        confirm.setContentText("Are you sure you want to delete user '" + username + "'?");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                boolean ok = db.deleteUser(username);
                if (ok) {
                    
                    AuditLogger.get().warn(
                    db.getActiveUser(),
                    "DELETE_USER",
                    "Deleted user account '" + username + "'"
                );
                    
                    showAlert("Success", "User Deleted",
                            "User '" + username + "' has been deleted.",
                            Alert.AlertType.INFORMATION);
                    refreshUsers();
                } else {
                    showAlert("Error", "Deletion Failed",
                            "Could not delete user '" + username + "'.",
                            Alert.AlertType.ERROR);
                }
            } catch (ClassNotFoundException e) {
                e.printStackTrace();
                showAlert("Error", "Deletion Failed",
                        "An error occurred while deleting the user.",
                        Alert.AlertType.ERROR);
            }
        }
    }

    // ==============================
    // HOST MANAGER – Docker via ProcessBuilder
    // ==============================
   @FXML
private void handleSimulateHighLoad(ActionEvent event) {
    publishScaleCommand("SCALE_UP");
}

@FXML
private void handleSimulateLowLoad(ActionEvent event) {
    publishScaleCommand("SCALE_DOWN");
}

private void publishScaleCommand(String command) {
    try {
        MqttClient client =
                MqttClientFactory.create("ui-" + System.currentTimeMillis());

client.publish(
        Topics.HOST_SCALE,
        new MqttMessage(command.getBytes())
);

// ✅ LOG HOST SCALING ACTION
AuditLogger.get().info(
        db.getActiveUser(),
        "HOST_SCALE_COMMAND",
        "Sent host scale command: " + command
);

appendHostOutput("Sent command: " + command + "\n");


        client.disconnect();

    } catch (Exception e) {
        AuditLogger.get().error(
        db.getActiveUser(),
        "HOST_SCALE_COMMAND_FAILED",
        "Failed to send host scale command: " + command,
        e
    );

    appendHostOutput("MQTT error: " + e.getMessage() + "\n");

    }
}

    

    

    /**
     * Executes a command using ProcessBuilder.
     * On Windows it uses PowerShell, on Linux/macOS it uses bash.
     * All output is appended into hmOutputArea.
     */
    

    private void appendHostOutput(String text) {
        if (hmOutputArea != null) {
            hmOutputArea.appendText(text);
        }
    }

    // ==============================
    // Navigation – left panel
    // ==============================
    private void goToFileManagement() {
        switchScene("file_management.fxml", "Dashboard - File Management");
    }

    @FXML
    private void handleFileManagement(ActionEvent event) {
        goToFileManagement();
    }

    @FXML
    private void handleAccountManagement(ActionEvent event) {
        showAlert("Info", "Account Management",
                "Account Management screen will be implemented separately.",
                Alert.AlertType.INFORMATION);
    }

    @FXML
    private void handleTerminal(ActionEvent event) {
        showAlert("Info", "Terminal",
                "Terminal screen will be implemented separately.",
                Alert.AlertType.INFORMATION);
    }

@FXML
private void handleLogout(ActionEvent event) {

    AuditLogger.get().info(
            db.getActiveUser(),
            "LOGOUT",
            "Admin logged out"
    );

    db.logout();
    backToLoginWindow();
}
}

