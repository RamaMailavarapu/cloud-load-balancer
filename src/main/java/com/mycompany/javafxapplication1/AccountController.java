package com.mycompany.javafxapplication1;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.stage.Stage;

public class AccountController {

    @FXML
    private Label usernameLabel;

    @FXML
    private PasswordField newPasswordField;

    // ✅ IMPORTANT: use the shared DB (same active user session)
    private final DB db = App.getDb();

    @FXML
    public void initialize() {
        String active = db.getActiveUser();
        if (active == null || active.isBlank()) {
            usernameLabel.setText("Logged in as: (unknown)");
        } else {
            usernameLabel.setText("Logged in as: " + active);
        }
    }

    @FXML
    private void handleUpdatePassword(ActionEvent event) {
        String activeUser = db.getActiveUser();
        if (activeUser == null || activeUser.isBlank()) {
            showAlert("Error", "No Active User", "Please login again.", Alert.AlertType.ERROR);
            return;
        }

        String newPass = newPasswordField.getText();

        // Requirement: minimum 1 character
        if (newPass == null || newPass.length() < 1) {
            showAlert("Invalid Password", "Password must be at least 1 character.", "", Alert.AlertType.WARNING);
            return;
        }

        try {
            // ✅ assumes DB.updatePassword(username, plainPassword) hashes internally
            boolean updated = db.updatePassword(activeUser, newPass);

            if (updated) {
                showAlert("Success", "Password updated successfully.", "", Alert.AlertType.INFORMATION);
                newPasswordField.clear();
            } else {
                showAlert("Failed", "Password update failed.", "", Alert.AlertType.ERROR);
            }

        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Error", "Password update failed", e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    // Optional: if account.fxml has a Close button, wire it to this
    @FXML
    private void handleClose(ActionEvent event) {
        Stage stage = (Stage) usernameLabel.getScene().getWindow();
        stage.close();
    }

    private void showAlert(String title, String header, String content, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText((content == null) ? "" : content);
        alert.showAndWait();
    }
}
