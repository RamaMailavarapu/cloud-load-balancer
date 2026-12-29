package com.mycompany.javafxapplication1;

import java.io.File;
import java.io.IOException;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.text.Text;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

public class RegisterController {

    @FXML
    private Button registerBtn;

    @FXML
    private Button backLoginBtn;

    @FXML
    private PasswordField passPasswordField;

    @FXML
    private PasswordField rePassPasswordField;

    @FXML
    private TextField userTextField;

    @FXML
    private Text fileText;

    @FXML
    private Button selectBtn;

    private final DB db = App.getDb();

    @FXML
    private void selectBtnHandler(ActionEvent event) throws IOException {
        Stage primaryStage = (Stage) selectBtn.getScene().getWindow();
        primaryStage.setTitle("Select a File");

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Open Resource File");
        File selectedFile = fileChooser.showOpenDialog(primaryStage);

        if (selectedFile != null) {
            fileText.setText(selectedFile.getCanonicalPath());
        }
    }

    private void popup(String title, String headerMsg, String contentMsg, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(headerMsg);
        alert.setContentText(contentMsg);
        alert.showAndWait();
    }

    @FXML
    private void registerBtnHandler(ActionEvent event) {

        Stage stage = (Stage) registerBtn.getScene().getWindow();

        try {
            String user = userTextField.getText().trim();
            String pass1 = passPasswordField.getText().trim();
            String pass2 = rePassPasswordField.getText().trim();

            if (user.isEmpty() || pass1.isEmpty() || pass2.isEmpty()) {
                popup("Error", "Missing Fields",
                        "Username, Password and Repeat Password cannot be empty.",
                        Alert.AlertType.ERROR);
                return;
            }

            if (user.length() < 1 || pass1.length() < 1) {
                popup("Error", "Invalid Input",
                        "Username and Password must be at least ONE character.",
                        Alert.AlertType.ERROR);
                return;
            }

            if (!pass1.equals(pass2)) {
                popup("Error", "Passwords Do Not Match",
                        "Please re-enter matching passwords.",
                        Alert.AlertType.ERROR);
                return;
            }

            boolean created = db.createUser(user, pass1, "standard");

            if (!created) {
                popup("Error", "Registration Failed",
                        "Username already exists or an error occurred. Try another username.",
                        Alert.AlertType.ERROR);
                return;
            }

            popup("Success", "Registration Successful",
                    "User account created successfully!",
                    Alert.AlertType.INFORMATION);

            FXMLLoader loader = new FXMLLoader(getClass().getResource("primary.fxml"));
            Parent root = loader.load();

            Stage newStage = new Stage();
            newStage.setScene(new Scene(root, 640, 480));
            newStage.setTitle("Login");
            newStage.show();

            stage.close();

        } catch (Exception e) {
            e.printStackTrace();
            popup("Error", "Unexpected Error",
                    "An unexpected error occurred during registration.",
                    Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void backLoginBtnHandler(ActionEvent event) {
        Stage secondaryStage = new Stage();
        Stage primaryStage = (Stage) backLoginBtn.getScene().getWindow();

        try {
            FXMLLoader loader = new FXMLLoader();
            loader.setLocation(getClass().getResource("primary.fxml"));
            Parent root = loader.load();
            Scene scene = new Scene(root, 640, 480);

            secondaryStage.setScene(scene);
            secondaryStage.setTitle("Login");
            secondaryStage.show();
            primaryStage.close();

        } catch (Exception e) {
            e.printStackTrace();
            popup("Error", "Navigation Error",
                    "Could not return to login screen.",
                    Alert.AlertType.ERROR);
        }
    }
}
