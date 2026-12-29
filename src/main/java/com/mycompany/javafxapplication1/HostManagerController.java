package com.mycompany.javafxapplication1;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

public class HostManagerController {

    // Left-side navigation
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

    // Host Manager UI (right side)
    @FXML
    private TextField imageField;      // Docker image name (e.g. nginx, httpd, etc.)
    @FXML
    private TextField serviceField;    // Logical service name / container prefix (e.g. webapp)
    @FXML
    private TextField scaleField;      // Desired number of instances
    @FXML
    private TextArea outputArea;       // Shows command output / status logs

    private final DB db = App.getDb();
    private String activeUser;
    private String activeRole;

    // ==============================
    // Initialise
    // ==============================
    @FXML
    private void initialize() {
        activeUser = db.getActiveUser();
        activeRole = db.getActiveRole();

        if (activeUser == null) {
            showAlert("Error", "No Active User",
                    "Please log in first.", Alert.AlertType.ERROR);
            backToLoginWindow();
            return;
        }

        if (loggedInLabel != null) {
            loggedInLabel.setText("Logged in as: " + activeUser + " (" + activeRole + ")");
        }

        // Highlight current section (Host Manager is part of Advanced features)
        if (advancedBtn != null) {
            advancedBtn.setDisable(true);
        }

        appendOutput(
            "# Host Manager ready.\n" +
            "# This component translates scaling requests into Docker commands " +
            "using Java ProcessBuilder.\n\n"
        );
    }

    // ==============================
    // Helper: alerts
    // ==============================
    private void showAlert(String title, String header, String content, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private void showAlert(String header, String content, Alert.AlertType type) {
        showAlert("Message", header, content, type);
    }

    private Stage getCurrentStage() {
        return (Stage) logoutBtn.getScene().getWindow();
    }

    private void switchScene(String fxmlName, String title) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlName));
            Parent root = loader.load();
            Stage stage = getCurrentStage();
            stage.setScene(new Scene(root, 900, 600));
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

    private void appendOutput(String text) {
        if (outputArea != null) {
            outputArea.appendText(text);
        }
    }

    // ==============================
    // Core: run Docker commands with ProcessBuilder
    // ==============================
    /**
     * Runs a Docker command using Java's ProcessBuilder.
     * Example: runDockerCommand("docker", "ps", "-a");
     */
    private String runDockerCommand(String... cmd) throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.redirectErrorStream(true);  // merge stderr into stdout

        Process process = pb.start();

        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream()))) {

            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append(System.lineSeparator());
            }
        }

        int exitCode = process.waitFor();
        sb.append("\n[Exit code: ").append(exitCode).append("]\n");

        return sb.toString();
    }

    // ==============================
    // Host Manager actions
    // ==============================
    @FXML
    private void handleListContainers(ActionEvent event) {
        appendOutput(">> docker ps -a\n");
        try {
            String out = runDockerCommand("docker", "ps", "-a");
            appendOutput(out + "\n");
        } catch (Exception e) {
            e.printStackTrace();
            appendOutput("ERROR running 'docker ps -a': " + e.getMessage() + "\n");
            showAlert("Docker Error",
                    "Failed to list containers. Is Docker installed and on PATH?",
                    Alert.AlertType.ERROR);
        }
    }

    /**
     * This method represents the "scaling interface".
     * It takes a desired replica count and converts it into a Docker command:
     *
     *   docker compose up -d --scale <service>=<replicas>
     *
     * This is exactly the role of a Host Manager translating
     * a logical scaling request (from a load balancer / controller)
     * into concrete container orchestration commands.
     */
    @FXML
    private void handleApplyScaling(ActionEvent event) {
        String image = imageField.getText().trim();
        String service = serviceField.getText().trim();
        String scaleStr = scaleField.getText().trim();

        if (service.isEmpty() || scaleStr.isEmpty()) {
            showAlert("Invalid Input",
                    "Service name and desired scale must be provided.",
                    Alert.AlertType.ERROR);
            return;
        }

        int replicas;
        try {
            replicas = Integer.parseInt(scaleStr);
            if (replicas < 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            showAlert("Invalid Scale",
                    "Scale must be a non-negative integer.",
                    Alert.AlertType.ERROR);
            return;
        }

        appendOutput(">> Scaling request: service=" + service +
                ", replicas=" + replicas + "\n");

        // Example command using docker compose
        // If 'image' is provided, we log it as part of the configuration idea.
        String scaleArg = service + "=" + replicas;

        appendOutput(">> docker compose up -d --scale " + scaleArg + "\n");

        try {
            String out = runDockerCommand("docker", "compose", "up", "-d", "--scale", scaleArg);
            appendOutput(out + "\n");
        } catch (Exception e) {
            e.printStackTrace();
            appendOutput("ERROR running scaling command: " + e.getMessage() + "\n");
            showAlert("Docker Error",
                    "Failed to apply scaling. Check Docker / docker compose.",
                    Alert.AlertType.ERROR);
        }
    }

    /**
     * Simple helper: run a single container (for testing).
     * docker run -d <image>
     */
    @FXML
    private void handleRunSingleContainer(ActionEvent event) {
        String image = imageField.getText().trim();
        if (image.isEmpty()) {
            showAlert("Missing Image",
                    "Please enter a Docker image name (e.g. nginx).",
                    Alert.AlertType.ERROR);
            return;
        }

        appendOutput(">> docker run -d " + image + "\n");
        try {
            String out = runDockerCommand("docker", "run", "-d", image);
            appendOutput(out + "\n");
        } catch (Exception e) {
            e.printStackTrace();
            appendOutput("ERROR running 'docker run -d " + image + "': " + e.getMessage() + "\n");
            showAlert("Docker Error",
                    "Failed to start container. Check Docker.",
                    Alert.AlertType.ERROR);
        }
    }

    // ==============================
    // Navigation – left side buttons
    // ==============================
    @FXML
    private void handleAccountManagement(ActionEvent event) {
        showAlert("Account Management",
                "Account Management screen will be implemented separately.",
                Alert.AlertType.INFORMATION);
    }

    @FXML
    private void handleFileManagement(ActionEvent event) {
        switchScene("file_management.fxml", "Dashboard - Files");
    }

    @FXML
    private void handleTerminal(ActionEvent event) {
        showAlert("Terminal",
                "Terminal screen will be implemented separately.",
                Alert.AlertType.INFORMATION);
    }

    @FXML
    private void handleAdvancedPanel(ActionEvent event) {
        switchScene("advanced_panel.fxml", "Dashboard - Advanced Panel");
    }

    @FXML
    private void handleLogout(ActionEvent event) {
        db.logout();
        backToLoginWindow();
    }
}
