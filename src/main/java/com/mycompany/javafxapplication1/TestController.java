package com.mycompany.javafxapplication1;

import javafx.fxml.FXML;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.List;

public class TestController {

    @FXML
    private TextField commandField;

    @FXML
    private TextArea outputArea;

    @FXML
    private void runCommand() {

        String input = commandField.getText().trim();
        if (input.isEmpty()) return;

        outputArea.appendText("> " + input + "\n");

        try {
            List<String> command;

            boolean isWindows =
                    System.getProperty("os.name").toLowerCase().contains("win");

            if (isWindows) {

                String translated = translateForWindows(input);

                // nano is intentionally blocked
                if (translated == null) {
                    outputArea.appendText("nano is not supported on Windows\n");
                    commandField.clear();
                    return;
                }

                command = List.of("cmd.exe", "/c", translated);

            } else {
                // Linux / macOS
                command = List.of("bash", "-c", input);
            }

            ProcessBuilder pb = new ProcessBuilder(command);
            pb.redirectErrorStream(true);

            Process process = pb.start();

            BufferedReader reader =
                    new BufferedReader(new InputStreamReader(process.getInputStream()));

            String line;
            while ((line = reader.readLine()) != null) {
                outputArea.appendText(line + "\n");
            }

            process.waitFor();

        } catch (Exception e) {
            outputArea.appendText("ERROR: " + e.getMessage() + "\n");
        }

        commandField.clear();
    }

    /**
     * Maps Linux-like commands to Windows equivalents
     */
    private String translateForWindows(String input) {

        String[] parts = input.split("\\s+", 2);
        String cmd = parts[0];
        String args = parts.length > 1 ? " " + parts[1] : "";

        switch (cmd) {
            case "ls":
                return "dir" + args;

            case "cp":
                return "copy" + args;

            case "mv":
                return "move" + args;

            case "ps":
                return "tasklist";

            case "whoami":
                return "whoami";

            case "tree":
                return "tree";

            case "mkdir":
                return "mkdir" + args;

            case "nano":
                return null; // blocked intentionally

            default:
                // Allow native Windows commands
                return input;
        }
    }
}
