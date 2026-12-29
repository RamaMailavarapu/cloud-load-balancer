package com.mycompany.javafxapplication1;

import java.util.Optional;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;

public class SecondaryController {

    // FXML bindings (must match your FXML ids)
    @FXML
    private TextField userTextField;        // target username (defaults to active user)

    @FXML
    private TextField customTextField;      // currently unused

    @FXML
    private TableView<User> dataTableView;  // list of users

    @FXML
    private Button secondaryButton;         // Log out

    @FXML
    private Button refreshBtn;              // Refresh

    // shared DB instance from App
    private final DB db = App.getDb();

    // ==============================
    // Helper: show alerts
    // ==============================
    private void showAlert(String title, String header, String content, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }

    // ==============================
    // Called from PrimaryController after login
    // ==============================
    public void initialise(String[] userInfo) {
        String username = userInfo[0];
        String role     = userInfo[1];

        if (userTextField != null) {
            userTextField.setText(username);
        }

        setupTableColumns();
        refreshUsers();
    }

    // Called automatically by JavaFX after FXML load
    @FXML
    private void initialize() {
        setupTableColumns();
    }

    private void setupTableColumns() {
        if (dataTableView.getColumns().isEmpty()) {
            TableColumn<User, String> colUser = new TableColumn<>("Username");
            colUser.setCellValueFactory(new PropertyValueFactory<>("username"));

            TableColumn<User, String> colRole = new TableColumn<>("Role");
            colRole.setCellValueFactory(new PropertyValueFactory<>("role"));

            dataTableView.getColumns().addAll(colUser, colRole);
        }
    }

    // ==============================
    // Refresh button → reload user list
    // ==============================
    @FXML
    private void RefreshBtnHandler(ActionEvent event) {
        refreshUsers();
    }

    private void refreshUsers() {
        try {
            ObservableList<User> users = db.getAllUsers();
            dataTableView.setItems(users);
        } catch (ClassNotFoundException e) {
            e.printStackTrace();
            showAlert("Error", "Load Users Failed",
                    "Could not load users from the database.\n" + e.getMessage(),
                    Alert.AlertType.ERROR);
        }
    }

    // ==============================
    // Log out button → back to login
    // ==============================
    @FXML
    private void switchToPrimary(ActionEvent event) {
        db.logout();

        Stage currentStage = (Stage) secondaryButton.getScene().getWindow();
        try {
            Parent root = FXMLLoader.load(getClass().getResource("primary.fxml"));
            Stage newStage = new Stage();
            newStage.setScene(new Scene(root, 640, 480));
            newStage.setTitle("Login");
            newStage.show();
            currentStage.close();
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Error", "Logout Failed",
                    "Could not return to the login screen.",
                    Alert.AlertType.ERROR);
        }
    }

    // =========================================================
    // UPDATE PASSWORD — popup
    // =========================================================
    @FXML
    private void openUpdatePasswordDialog(ActionEvent event) {

        String activeUser = db.getActiveUser();
        if (activeUser == null || activeUser.isEmpty()) {
            showAlert("Error", "No Active User",
                    "You must be logged in to update your password.",
                    Alert.AlertType.ERROR);
            return;
        }

        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle("Update Password");
        dialog.setHeaderText("Update password for user: " + activeUser);

        ButtonType updateButtonType =
                new ButtonType("Update", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(updateButtonType, ButtonType.CANCEL);

        PasswordField newPassField = new PasswordField();
        newPassField.setPromptText("New password");

        PasswordField confirmPassField = new PasswordField();
        confirmPassField.setPromptText("Confirm password");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);

        grid.add(new Label("New Password:"), 0, 0);
        grid.add(newPassField, 1, 0);
        grid.add(new Label("Confirm Password:"), 0, 1);
        grid.add(confirmPassField, 1, 1);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == updateButtonType) {
                return newPassField.getText();
            }
            return null;
        });

        Optional<String> result = dialog.showAndWait();
        if (result.isPresent()) {
            String newPassword = result.get();
            String confirm = confirmPassField.getText();

            if (newPassword.length() < 1) {
                showAlert("Error", "Invalid Password",
                        "Password must be at least ONE character.",
                        Alert.AlertType.ERROR);
                return;
            }

            if (!newPassword.equals(confirm)) {
                showAlert("Error", "Passwords Do Not Match",
                        "Please re-enter matching passwords.",
                        Alert.AlertType.ERROR);
                return;
            }

            try {
                boolean ok = db.updatePassword(activeUser, newPassword);

                if (ok) {
                    showAlert("Success", "Password Updated",
                            "Your password has been updated successfully.",
                            Alert.AlertType.INFORMATION);
                } else {
                    showAlert("Error", "Failed to Update Password",
                            "Could not update password. Please try again.",
                            Alert.AlertType.ERROR);
                }

            } catch (Exception e) {
                e.printStackTrace();
                showAlert("Error", "Update Failed",
                        "An unexpected error occurred while updating the password.",
                        Alert.AlertType.ERROR);
            }
        }
    }

    // =========================================================
    // DELETE ACCOUNTS (Admin only)
    // =========================================================
    @FXML
    private void handleDeleteAccount(ActionEvent event) {
        String activeRole = db.getActiveRole();

        if (!"admin".equalsIgnoreCase(activeRole)) {
            showAlert("Error", "Not Authorised",
                    "Only admin users can delete accounts.",
                    Alert.AlertType.ERROR);
            return;
        }

        User selected = dataTableView.getSelectionModel().getSelectedItem();
        String usernameToDelete;

        if (selected != null) {
            usernameToDelete = selected.getUsername();
        } else {
            usernameToDelete = userTextField.getText().trim();
        }

        if (usernameToDelete == null || usernameToDelete.isEmpty()) {
            showAlert("Error", "No User Selected",
                    "Select a user in the table or enter a username.",
                    Alert.AlertType.ERROR);
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Deletion");
        confirm.setHeaderText("Delete User");
        confirm.setContentText("Are you sure you want to delete user '" + usernameToDelete + "'?");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                boolean ok = db.deleteUser(usernameToDelete);
                if (ok) {
                    showAlert("Success", "User Deleted",
                            "User '" + usernameToDelete + "' has been deleted.",
                            Alert.AlertType.INFORMATION);
                    refreshUsers();
                } else {
                    showAlert("Error", "Deletion Failed",
                            "Could not delete user '" + usernameToDelete + "'.",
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

    // =========================================================
    // PROMOTE TO ADMIN (Admin only)
    // =========================================================
    @FXML
    private void handlePromoteToAdmin(ActionEvent event) {
        String activeRole = db.getActiveRole();
        if (!"admin".equalsIgnoreCase(activeRole)) {
            showAlert("Error", "Not Authorised",
                    "Only admin users can promote other users.",
                    Alert.AlertType.ERROR);
            return;
        }

        User selected = dataTableView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Error", "No User Selected",
                    "Please select a user in the table to promote.",
                    Alert.AlertType.ERROR);
            return;
        }

        String username = selected.getUsername();

        try {
            boolean ok = db.updateUserRole(username, "admin");
            if (ok) {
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

    // =========================================================
    // DEMOTE TO STANDARD (Admin only)
    // =========================================================
    @FXML
    private void handleDemoteToStandard(ActionEvent event) {
        String activeRole = db.getActiveRole();
        if (!"admin".equalsIgnoreCase(activeRole)) {
            showAlert("Error", "Not Authorised",
                    "Only admin users can demote other users.",
                    Alert.AlertType.ERROR);
            return;
        }

        User selected = dataTableView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Error", "No User Selected",
                    "Please select a user in the table to demote.",
                    Alert.AlertType.ERROR);
            return;
        }

        String username = selected.getUsername();

        if ("admin".equalsIgnoreCase(username)) {
            showAlert("Error", "Operation Not Allowed",
                    "The default 'admin' account cannot be demoted.",
                    Alert.AlertType.ERROR);
            return;
        }

        try {
            boolean ok = db.updateUserRole(username, "standard");
            if (ok) {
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
}
