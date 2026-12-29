package com.mycompany.javafxapplication1;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.Files;
import java.nio.file.attribute.FileTime;
import java.text.DecimalFormat;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import javafx.stage.FileChooser;
import javafx.scene.layout.GridPane;
import javafx.scene.Node;

import com.mycompany.javafxapplication1.partition.FilePartitionService;
import com.mycompany.javafxapplication1.partition.LocalChunkStorage;
import javafx.stage.FileChooser;



public class FileManagementController {

    private static final Path FILE_ROOT = Paths.get("user_files");


    // ========= Left dashboard buttons =========
    @FXML private Button accountBtn;
    @FXML private Button fileBtn;
    @FXML private Button terminalBtn;
    @FXML private Button advancedBtn;
    @FXML private Button logHistoryBtn;   // ✅ Admin-only
    @FXML private Button logoutBtn;
    @FXML private Label loggedInLabel;
    @FXML private Label modeLabel;
    @FXML private Label statusLabel;


    // ========= File management UI =========
    @FXML private TableView<FileItem> fileTableView;
    @FXML private TableColumn<FileItem, String> colFileName;
    @FXML private TableColumn<FileItem, String> colFileSize;
    @FXML private TableColumn<FileItem, String> colOwner;

    @FXML private TextField fileNameField;
    @FXML private TextArea fileContentArea;

    @FXML private Button saveBtn;
    @FXML private Button deleteBtn;
    @FXML private Button shareBtn;
    @FXML private Button newBtn;

    private final DB db = App.getDb();
    private final LocalCacheDB cache = App.getCache();

    // NEW: audit logger
    private final AuditLogger audit = AuditLogger.get();
    
    // ===== Requirement 5 support fields =====
    private File selectedFile;
    private int selectedFileId = -1;

    // Service for file partitioning (Requirement 5)
    //private FilePartitionService filePartitionService = new FilePartitionService();

    
    // Partition Service
    private final FilePartitionService partitionService =
        new FilePartitionService(
                new LocalChunkStorage("/app_storage/chunks")
        );


    private File userDir;
    private String activeUser;
    private String activeRole;

    // NEW: offline mode flag
    private boolean offlineMode = false;
    
    @FXML
    private void handleSecureUpload() {

    FileChooser chooser = new FileChooser();
    chooser.setTitle("Select File to Securely Upload");
    File file = chooser.showOpenDialog(getCurrentStage());

    if (file == null) return;

    try {
        partitionService.storeFile(file, activeUser);

        showAlert(
                "Secure Upload",
                "File encrypted, chunked, and stored securely.",
                Alert.AlertType.INFORMATION
        );

    } catch (Exception e) {
        showAlert(
                "Secure Upload Failed",
                e.getMessage(),
                Alert.AlertType.ERROR
        );
    }
}

    
    @FXML
    private void handleUploadPartitioned() {

    try {
        // 1. Ask user to select file
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select File to Upload (Partitioned)");

        File selectedFile = chooser.showOpenDialog(getCurrentStage());
        if (selectedFile == null) {
            return; // user cancelled
        }

        // 2. Upload + partition
        partitionService.storeFile(selectedFile, activeUser);

        showAlert(
            "Success",
            "Upload Completed",
            "File encrypted, partitioned, and stored successfully.",
            Alert.AlertType.INFORMATION
        );

    } catch (Exception e) {
        showAlert(
            "Error",
            "Upload Failed",
            e.getMessage(),
            Alert.AlertType.ERROR
        );
    }
}


    @FXML
    private void handleDownloadPartitioned() {

    try {
        // Coursework-safe fixed fileId
        int fileId = 1;

        // Ask user where to save reconstructed file
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save Reconstructed File");
        chooser.setInitialFileName("reconstructed_file.txt");

        File destinationFile = chooser.showSaveDialog(getCurrentStage());
        if (destinationFile == null) {
            return;
        }

        // Reconstruct + decrypt
        partitionService.retrieveFile(fileId, destinationFile);

        showAlert(
            "Success",
            "Download Completed",
            "File reconstructed and decrypted successfully.",
            Alert.AlertType.INFORMATION
        );

    } catch (Exception e) {
        showAlert(
            "Error",
            "Download Failed",
            e.getMessage(),
            Alert.AlertType.ERROR
        );
    }
}


    
    @FXML
    private void handleSecureDownload(ActionEvent event) {

    try {
        // STEP 1: For coursework – use a fixed fileId
        // (Later can be replaced with TableView selection)
        int fileId = 1;

        // STEP 2: Ask user where to save the reconstructed file
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save Secure Reconstructed File");
        chooser.setInitialFileName("secure_reconstructed_file.txt");

        File destinationFile = chooser.showSaveDialog(getCurrentStage());
        if (destinationFile == null) {
            return; // user cancelled
        }

        // STEP 3: Reconstruct + decrypt + save
        partitionService.retrieveFile(fileId, destinationFile);

        showAlert(
                "Secure Download",
                "File reconstructed and saved successfully.",
                Alert.AlertType.INFORMATION
        );

    } catch (Exception e) {
        e.printStackTrace();
        showAlert(
                "Secure Download Failed",
                e.getMessage(),
                Alert.AlertType.ERROR
        );
    }
}




    // ==============================
    // Initialise
    // ==============================
    @FXML
    private void initialize() {
        activeUser = db.getActiveUser();
        activeRole = db.getActiveRole();
        
        // ✅ Admin-only Log History button
        boolean isAdmin = "admin".equalsIgnoreCase(activeRole);

     if (logHistoryBtn != null) {
        logHistoryBtn.setVisible(isAdmin);
        logHistoryBtn.setManaged(isAdmin); // removes empty space if hidden
        }


        if (activeUser == null) {
            audit.warn("UNKNOWN", "FILE_MGMT_OPEN_BLOCKED", "No active user; redirecting to login");
            showAlert("Error", "No Active User", "Please log in first.", Alert.AlertType.ERROR);
            backToLoginWindow();
            return;
        }

        // NEW: determine offline mode (main DB unreachable)
        offlineMode = !db.isMySqlAvailable();

        audit.info(activeUser, "FILE_MGMT_OPEN",
                "role=" + activeRole + ", offlineMode=" + offlineMode);

        // UI label
        if (loggedInLabel != null) {
            String mode = offlineMode ? " (OFFLINE MODE)" : "";
            loggedInLabel.setText("Logged in as: " + activeUser + " (" + activeRole + ")" + mode);
        }

        // Highlight current section
        if (fileBtn != null) fileBtn.setDisable(true);

        // User folder
        userDir = new File("user_files", activeUser);
        if (!userDir.exists()) userDir.mkdirs();

        // Table columns
        colFileName.setCellValueFactory(data -> data.getValue().nameProperty());
        colFileSize.setCellValueFactory(data -> data.getValue().sizeProperty());
        colOwner.setCellValueFactory(data -> data.getValue().ownerProperty());

        // Selection listener
        fileTableView.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                audit.info(activeUser, "FILE_SELECTED",
                        "file=" + newVal.getName() + ", owner=" + newVal.getOwner() + ", perm=" + newVal.getPermission());

                fileNameField.setText(newVal.getName());
                loadFileContent(newVal.getOwner(), newVal.getName());

                boolean canWrite  = newVal.canWrite(activeUser);
                boolean canDelete = newVal.isOwnedBy(activeUser);

                saveBtn.setDisable(!canWrite);
                fileContentArea.setEditable(canWrite);

                deleteBtn.setDisable(!canDelete);
            } else {
                fileNameField.clear();
                fileContentArea.clear();

                saveBtn.setDisable(false);
                fileContentArea.setEditable(true);
                deleteBtn.setDisable(true);
            }
        });

        deleteBtn.setDisable(true);

        // Offline: disable share
        if (offlineMode) {
            if (shareBtn != null) shareBtn.setDisable(true);
            if (advancedBtn != null) advancedBtn.setDisable(true);

            audit.warn(activeUser, "OFFLINE_MODE_ENABLED", "Sharing and Advanced Panel disabled (offline)");

            showAlert("Offline Mode",
                    "Main database not reachable.",
                    "You can still view and edit cached files (limited functionality).\n" + "Sharing and Advanced Panel are disabled offline.",
                    Alert.AlertType.INFORMATION);
        }
boolean offline = !db.isMySqlAvailable();

if (offline) {
    modeLabel.setText("Mode: Offline (Cached)");
    modeLabel.getStyleClass().add("warn");
} else {
    modeLabel.setText("Mode: Online");
}

newBtn.setTooltip(new Tooltip("Create a new file"));
saveBtn.setTooltip(new Tooltip("Save file changes"));
deleteBtn.setTooltip(new Tooltip("Delete selected file (owner only)"));
shareBtn.setTooltip(new Tooltip("Share file with another user"));


        refreshFileList();
    }

    // ==============================
    // Helpers
    // ==============================
    private void setStatus(String msg) {
    if (statusLabel != null) statusLabel.setText(msg);
}

private void setModeUI() {
    if (modeLabel == null) return;
    modeLabel.setText(offlineMode ? "Mode: Offline (Cached)" : "Mode: Online");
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

            audit.info(activeUser, "NAVIGATE", "to=" + fxmlName + ", title=" + title);

        } catch (IOException e) {
            audit.error(activeUser, "NAVIGATE_FAILED", "to=" + fxmlName, e);
            e.printStackTrace();
            showAlert("Error", "Navigation Error", "Could not open " + title + ".", Alert.AlertType.ERROR);
        }
    }

    private void backToLoginWindow() {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("primary.fxml"));
            Stage newStage = new Stage();
            newStage.setScene(new Scene(root, 640, 480));
            newStage.setTitle("Login");
            newStage.show();

            audit.info(activeUser, "NAVIGATE", "to=primary.fxml (login)");

            getCurrentStage().close();
        } catch (IOException e) {
            audit.error(activeUser, "NAVIGATE_FAILED", "to=primary.fxml (login)", e);
            e.printStackTrace();
        }
    }

    // ==============================
    // File list and content
    // ==============================
    private void refreshFileList() {
        if (offlineMode) {
            refreshFileListOffline();
            return;
        }
        refreshFileListOnlineAndCache();
    }

    // ONLINE: build list from disk + shares from DB, THEN cache metadata locally
    private void refreshFileListOnlineAndCache() {
        ObservableList<FileItem> items = FXCollections.observableArrayList();
        DecimalFormat df = new DecimalFormat("#.##");

        List<LocalCacheDB.FileMeta> metaToCache = new ArrayList<>();

        // 1) Own files
        File[] files = userDir.listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.isFile()) {
                    String sizeStr = humanSize(f.length(), df);
                    items.add(new FileItem(f.getName(), sizeStr, activeUser, "owner"));

                    metaToCache.add(new LocalCacheDB.FileMeta(
                            f.getName(),
                            f.getAbsolutePath(),
                            lastModifiedUtcSafe(f),
                            null,
                            "owner"
                    ));
                }
            }
        }

        // 2) Shared files from DB
        try {
            List<String[]> shares = db.getFileSharesForTarget(activeUser);
            for (String[] row : shares) {
                String owner      = row[0];
                String filename   = row[1];
                String permission = row[2];

                File ownerDir = new File("user_files", owner);
                File sharedFile = new File(ownerDir, filename);
                if (!sharedFile.exists() || !sharedFile.isFile()) continue;

                String sizeStr = humanSize(sharedFile.length(), df);
                items.add(new FileItem(filename, sizeStr, owner, permission));

                metaToCache.add(new LocalCacheDB.FileMeta(
                        filename,
                        sharedFile.getAbsolutePath(),
                        lastModifiedUtcSafe(sharedFile),
                        owner,
                        permission
                ));
            }
        } catch (Exception e) {
            // DB lost mid-run => offline
            offlineMode = true;
            if (shareBtn != null) shareBtn.setDisable(true);

            audit.warn(activeUser, "DB_CONNECTION_LOST", "Switching to offline cached list");
            showAlert("Offline Mode", "Database connection lost",
                    "Switching to cached data (limited functionality).",
                    Alert.AlertType.WARNING);

            refreshFileListOffline();
            return;
        }

        fileTableView.setItems(items);
        fileTableView.getSelectionModel().clearSelection();
        fileNameField.clear();
        fileContentArea.clear();
        saveBtn.setDisable(false);
        fileContentArea.setEditable(true);
        deleteBtn.setDisable(true);

        // Cache metadata locally
        cache.cacheFilesForUser(activeUser, metaToCache);
        audit.info(activeUser, "CACHE_REFRESHED", "cachedFiles=" + metaToCache.size());
    }

    // OFFLINE: list from LocalCacheDB only
    private void refreshFileListOffline() {
        ObservableList<FileItem> items = FXCollections.observableArrayList();
        DecimalFormat df = new DecimalFormat("#.##");

        List<LocalCacheDB.FileMeta> cached = cache.getCachedFilesForUser(activeUser);
        audit.info(activeUser, "OFFLINE_LIST_LOADED", "cachedCount=" + cached.size());

        for (LocalCacheDB.FileMeta m : cached) {
            String owner = (m.getSharedBy() == null || m.getSharedBy().isBlank()) ? activeUser : m.getSharedBy();
            String perm  = (m.getPermission() == null || m.getPermission().isBlank()) ? "read" : m.getPermission();

            String sizeStr = "N/A";
            try {
                File f = (m.getFilePath() != null) ? new File(m.getFilePath()) : null;
                if (f != null && f.exists() && f.isFile()) sizeStr = humanSize(f.length(), df);
            } catch (Exception ignored) {}

            items.add(new FileItem(m.getFileName(), sizeStr, owner, perm));
        }

        fileTableView.setItems(items);
        fileTableView.getSelectionModel().clearSelection();
        fileNameField.clear();
        fileContentArea.clear();

        saveBtn.setDisable(false);
        fileContentArea.setEditable(true);
        deleteBtn.setDisable(true);
    }

    private void loadFileContent(String owner, String filename) {
        File ownerDir = new File("user_files", owner);
        File f = new File(ownerDir, filename);

        // If missing, try cached path
        if (!f.exists()) {
            List<LocalCacheDB.FileMeta> cached = cache.getCachedFilesForUser(activeUser);
            for (LocalCacheDB.FileMeta m : cached) {
                if (filename.equals(m.getFileName()) && m.getFilePath() != null) {
                    File alt = new File(m.getFilePath());
                    if (alt.exists() && alt.isFile()) {
                        f = alt;
                        break;
                    }
                }
            }
        }

        if (!f.exists() || !f.isFile()) {
            audit.warn(activeUser, "FILE_READ_MISSING", "owner=" + owner + ", file=" + filename);
            fileContentArea.clear();
            return;
        }

        try {
            String content = Files.readString(f.toPath());
            fileContentArea.setText(content);
            audit.info(activeUser, "FILE_READ", "path=" + f.getAbsolutePath());
        } catch (IOException e) {
            audit.error(activeUser, "FILE_READ_FAILED", "file=" + filename, e);
            e.printStackTrace();
            showAlert("Error", "Read Failed", "Could not read file content.", Alert.AlertType.ERROR);
        }
    }

    private static String humanSize(long bytes, DecimalFormat df) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return df.format(bytes / 1024.0) + " KB";
        return df.format(bytes / (1024.0 * 1024.0)) + " MB";
    }

    private static String lastModifiedUtcSafe(File f) {
        try {
            FileTime t = Files.getLastModifiedTime(f.toPath());
            return Instant.ofEpochMilli(t.toMillis()).toString();
        } catch (Exception e) {
            return Instant.now().toString();
        }
    }

    // ==============================
    // New / Save / Delete
    // ==============================
    @FXML
    private void handleNew(ActionEvent event) {
        audit.info(activeUser, "FILE_NEW_CLICKED", "clearing editor");
        fileNameField.clear();
        fileContentArea.clear();
        fileTableView.getSelectionModel().clearSelection();

        saveBtn.setDisable(false);
        fileContentArea.setEditable(true);
        deleteBtn.setDisable(true);
    }

    @FXML
    private void handleSave(ActionEvent event) {
        String filename = fileNameField.getText().trim();
        String content  = fileContentArea.getText();

        if (filename.isEmpty()) {
            audit.warn(activeUser, "FILE_SAVE_BLOCKED", "missing filename");
            showAlert("Error", "Missing File Name", "Please enter a file name.", Alert.AlertType.ERROR);
            return;
        }

        FileItem selected = fileTableView.getSelectionModel().getSelectedItem();
        File targetDir;

        if (selected == null) {
            targetDir = userDir;
        } else if (selected.isOwnedBy(activeUser)) {
            targetDir = userDir;
        } else {
            if (!selected.canWrite(activeUser)) {
                audit.warn(activeUser, "FILE_SAVE_DENIED",
                        "no write permission file=" + selected.getName() + ", owner=" + selected.getOwner());
                showAlert("No Write Permission", "Access Denied",
                        "You do not have permission to modify this file.", Alert.AlertType.ERROR);
                return;
            }
            targetDir = new File("user_files", selected.getOwner());
        }

        if (!targetDir.exists()) targetDir.mkdirs();

        File f = new File(targetDir, filename);

        try (FileWriter writer = new FileWriter(f, false)) {
            writer.write(content);
            audit.info(activeUser, "FILE_SAVED", "path=" + f.getAbsolutePath() + ", bytes=" + content.length());
        } catch (IOException e) {
            audit.error(activeUser, "FILE_SAVE_FAILED", "file=" + filename, e);
            e.printStackTrace();
            showAlert("Error", "Save Failed", "Could not save file.", Alert.AlertType.ERROR);
            return;
        }

        refreshFileList();
        showAlert("Success", "File Saved",
                "File '" + filename + "' has been created/updated.",
                Alert.AlertType.INFORMATION);
    }

    @FXML
    private void handleDelete(ActionEvent event) {
        FileItem selected = fileTableView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            audit.warn(activeUser, "FILE_DELETE_BLOCKED", "no selection");
            showAlert("Error", "No File Selected", "Please select a file to delete.", Alert.AlertType.ERROR);
            return;
        }

        if (!selected.isOwnedBy(activeUser)) {
            audit.warn(activeUser, "FILE_DELETE_DENIED", "file=" + selected.getName() + ", owner=" + selected.getOwner());
            showAlert("Error", "Cannot Delete", "You can only delete files that you own.", Alert.AlertType.ERROR);
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Delete");
        confirm.setHeaderText("Delete File");
        confirm.setContentText("Are you sure you want to delete '" + selected.getName() + "'?");
        Optional<ButtonType> result = confirm.showAndWait();

        if (result.isPresent() && result.get() == ButtonType.OK) {
            File f = new File(userDir, selected.getName());
            if (!f.delete()) {
                audit.warn(activeUser, "FILE_DELETE_FAILED", "file=" + selected.getName());
                showAlert("Error", "Delete Failed", "Could not delete the file.", Alert.AlertType.ERROR);
                return;
            }

            audit.info(activeUser, "FILE_DELETED", "file=" + selected.getName());

            // Only try DB cleanup if online
            if (!offlineMode) {
                try {
                    db.deleteFileSharesForFile(activeUser, selected.getName());
                    audit.info(activeUser, "FILE_SHARES_CLEANUP", "file=" + selected.getName());
                } catch (Exception ignored) {}
            }

            refreshFileList();
            handleNew(null);

            showAlert("Success", "File Deleted",
                    "File '" + selected.getName() + "' has been deleted.",
                    Alert.AlertType.INFORMATION);
        } else {
            audit.info(activeUser, "FILE_DELETE_CANCELLED", "file=" + selected.getName());
        }
    }

    // ==============================
    // Share file with another user
    // ==============================
    @FXML
    private void handleShare(ActionEvent event) {
        if (offlineMode) {
            audit.warn(activeUser, "FILE_SHARE_BLOCKED", "offline mode");
            showAlert("Offline Mode", "Sharing not available", "Sharing requires main database connectivity.", Alert.AlertType.WARNING);
            return;
        }

        FileItem selected = fileTableView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            audit.warn(activeUser, "FILE_SHARE_BLOCKED", "no selection");
            showAlert("Error", "No File Selected", "Please select a file to share.", Alert.AlertType.ERROR);
            return;
        }

        if (!selected.isOwnedBy(activeUser)) {
            audit.warn(activeUser, "FILE_SHARE_DENIED", "not owner file=" + selected.getName());
            showAlert("Error", "Cannot Share", "You can only share files that you own.", Alert.AlertType.ERROR);
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Share File");
        dialog.setHeaderText("Share file: " + selected.getName());

        ButtonType shareButtonType = new ButtonType("Share", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(shareButtonType, ButtonType.CANCEL);

        TextField targetField = new TextField();
        targetField.setPromptText("Target username (e.g. 1, 2, 3, 4)");

        ComboBox<String> permissionBox = new ComboBox<>();
        permissionBox.getItems().addAll("Read-only", "Read and write");
        permissionBox.getSelectionModel().selectFirst();

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.add(new Label("Share with user:"), 0, 0);
        grid.add(targetField, 1, 0);
        grid.add(new Label("Permission:"), 0, 1);
        grid.add(permissionBox, 1, 1);

        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isEmpty() || result.get() != shareButtonType) {
            audit.info(activeUser, "FILE_SHARE_CANCELLED", "file=" + selected.getName());
            return;
        }

        String targetUser = targetField.getText().trim();
        if (targetUser.isEmpty()) {
            audit.warn(activeUser, "FILE_SHARE_BLOCKED", "missing target");
            showAlert("Error", "Missing Target", "Please enter a username to share with.", Alert.AlertType.ERROR);
            return;
        }

        if (targetUser.equalsIgnoreCase(activeUser)) {
            audit.warn(activeUser, "FILE_SHARE_BLOCKED", "target=self");
            showAlert("Error", "Invalid Target", "You cannot share a file with yourself.", Alert.AlertType.ERROR);
            return;
        }

        boolean targetExists = false;
        try {
            ObservableList<User> users = db.getAllUsers();
            for (User u : users) {
                if (u.getUsername().equalsIgnoreCase(targetUser)) {
                    targetExists = true;
                    break;
                }
            }
        } catch (Exception e) {
            audit.error(activeUser, "FILE_SHARE_TARGET_CHECK_FAILED", "target=" + targetUser, e);
            e.printStackTrace();
        }

        if (!targetExists) {
            audit.warn(activeUser, "FILE_SHARE_BLOCKED", "target does not exist target=" + targetUser);
            showAlert("Error", "Unknown User", "The specified user does not exist.", Alert.AlertType.ERROR);
            return;
        }

        String permChoice = permissionBox.getSelectionModel().getSelectedItem();
        String perm = "read";
        if ("Read and write".equals(permChoice)) perm = "write";

        try {
            boolean ok = db.addOrUpdateFileShare(
                    selected.getOwner(),
                    targetUser,
                    selected.getName(),
                    perm
            );

            if (ok) {
                audit.info(activeUser, "FILE_SHARED",
                        "file=" + selected.getName() + ", target=" + targetUser + ", perm=" + perm);

                showAlert("Success", "File Shared",
                        "File '" + selected.getName() + "' has been shared with '" + targetUser + "' (" + perm + ").",
                        Alert.AlertType.INFORMATION);
            } else {
                audit.warn(activeUser, "FILE_SHARE_FAILED", "db returned false target=" + targetUser);
                showAlert("Error", "Share Failed", "Could not share the file. Please try again.", Alert.AlertType.ERROR);
            }

        } catch (Exception e) {
            audit.error(activeUser, "FILE_SHARE_FAILED", "target=" + targetUser, e);
            e.printStackTrace();
            showAlert("Error", "Share Failed", "An error occurred while sharing the file.", Alert.AlertType.ERROR);
        }
    }

    // ==============================
    // Navigation
    // ==============================

@FXML
private void handleAccountManagement(ActionEvent event) {
    audit.info(activeUser, "NAV_CLICK", "Account Management");

    try {
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/mycompany/javafxapplication1/account.fxml")
        );
        Parent root = loader.load();

        Stage stage = new Stage();
        stage.setTitle("Account Management");
        stage.initOwner(((javafx.scene.Node) event.getSource()).getScene().getWindow());
        stage.initModality(javafx.stage.Modality.WINDOW_MODAL);

        Scene scene = new Scene(root, 420, 220);
        scene.getStylesheets().add(
                getClass().getResource("/com/mycompany/javafxapplication1/app.css").toExternalForm()
        );

        stage.setScene(scene);
        stage.show();

        audit.info(activeUser, "ACCOUNT_WINDOW_OPENED", "popup");

    } catch (Exception e) {
        audit.error(activeUser, "ACCOUNT_OPEN_FAILED", e.getMessage(), e);

        // IMPORTANT: show real reason in the alert so you can debug instantly if it happens again
        showAlert(
                "Error",
                "Account Management",
                "Unable to open Account Management screen.\n\nReason: " + rootCause(e),
                Alert.AlertType.ERROR
        );
    }
}

private String rootCause(Throwable t) {
    Throwable c = t;
    while (c.getCause() != null) c = c.getCause();
    return c.getClass().getSimpleName() + ": " + (c.getMessage() == null ? "" : c.getMessage());
}



    @FXML
    private void handleFileManagement(ActionEvent event) {
        audit.info(activeUser, "NAV_CLICK", "File Management (already here)");
    }

@FXML
private void handleTerminal(ActionEvent event) {
    audit.info(activeUser, "NAV_CLICK", "Terminal");

    try {
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("test.fxml")
        );
        Parent root = loader.load();

        Stage stage = new Stage(); // ✅ NEW WINDOW
        Scene scene = new Scene(root, 900, 600);
        scene.getStylesheets().add(
                getClass().getResource("app.css").toExternalForm()
        );

        stage.setTitle("Dashboard - Terminal");
        stage.setScene(scene);
        stage.show();

        audit.info(activeUser, "TERMINAL_OPENED", "popup");

    } catch (Exception e) {
        audit.error(activeUser, "TERMINAL_FAILED", e.getMessage(), e);
        showAlert("Error",
                "Terminal",
                "Unable to open terminal window.",
                Alert.AlertType.ERROR);
    }
}

@FXML
private void handleLogHistory(ActionEvent event) {

    // ✅ Extra security check (even if button is hidden)
    if (!"admin".equalsIgnoreCase(activeRole)) {
        audit.warn(activeUser, "LOG_HISTORY_DENIED", "Non-admin attempted to open log history");
        showAlert("Not Authorised", "Admin Only", "Only admin can view log history.", Alert.AlertType.ERROR);
        return;
    }

    audit.info(activeUser, "LOG_HISTORY_OPEN", "Admin opened log history");

    try {
        Parent root = FXMLLoader.load(
                getClass().getResource("/com/mycompany/javafxapplication1/log_history.fxml")
        );

        Stage stage = new Stage();
        stage.setTitle("Admin - Log History");
        stage.initOwner(((Node) event.getSource()).getScene().getWindow());
        stage.initModality(javafx.stage.Modality.WINDOW_MODAL);

        Scene scene = new Scene(root, 900, 600);
        scene.getStylesheets().add(
                getClass().getResource("/com/mycompany/javafxapplication1/app.css").toExternalForm()
        );

        stage.setScene(scene);
        stage.show();

    } catch (Exception e) {
        audit.error(activeUser, "LOG_HISTORY_OPEN_FAILED", "Could not open log_history.fxml", e);
        showAlert("Navigation Error", "Could not open Admin - Log History.\n\nReason: " + rootCause(e), Alert.AlertType.ERROR);
    }
}




    @FXML
    private void handleAdvancedPanel(ActionEvent event) {
        audit.info(activeUser, "NAV_CLICK", "Advanced Panel button clicked");
        
        //Block in offline mode
        if (offlineMode) {
        audit.warn(activeUser, "ADVANCED_PANEL_BLOCKED", "offline mode");
        showAlert(
                "Offline Mode",
                "Feature Unavailable",
                "Advanced Panel is not available in Offline (Cached) mode.",
                Alert.AlertType.WARNING
        );
        return;
    }
        // Role check
        String role = db.getActiveRole();
        if (role == null || !"admin".equalsIgnoreCase(role)) {
            audit.warn(activeUser, "ADVANCED_PANEL_DENIED", "role=" + role);
            showAlert("Not Authorised", "Admin Only", "Only admin users can access the Advanced Panel.", Alert.AlertType.ERROR);
            return;
        }
        switchScene("advanced_panel.fxml", "Dashboard - Advanced Panel");
    }

    @FXML
    private void handleLogout(ActionEvent event) {
        audit.info(activeUser, "LOGOUT", "User initiated logout");
        db.logout();
        backToLoginWindow();
    }
    // Overloaded helper to allow 3-argument alerts
    private void showAlert(String title, String message, Alert.AlertType type) {
    Alert alert = new Alert(type);
    alert.setTitle(title);
    alert.setHeaderText(null);
    alert.setContentText(message);
    alert.showAndWait();
}

}
