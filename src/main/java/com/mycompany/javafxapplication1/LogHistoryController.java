package com.mycompany.javafxapplication1;

import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;

public class LogHistoryController {

    @FXML private TableView<AuditLogRaw> logTable;

    @FXML private TableColumn<AuditLogRaw, String> colTimestamp;
    @FXML private TableColumn<AuditLogRaw, String> colLevel;
    @FXML private TableColumn<AuditLogRaw, String> colUser;
    @FXML private TableColumn<AuditLogRaw, String> colAction;
    @FXML private TableColumn<AuditLogRaw, String> colDetails;

    private final DB db = App.getDb();

    @FXML
    private void initialize() {

        //  Admin-only protection
        if (!"admin".equalsIgnoreCase(db.getActiveRole())) {
            throw new SecurityException("Admin only");
        }

        colTimestamp.setCellValueFactory(new PropertyValueFactory<>("timestamp"));
        colLevel.setCellValueFactory(new PropertyValueFactory<>("level"));
        colUser.setCellValueFactory(new PropertyValueFactory<>("user"));
        colAction.setCellValueFactory(new PropertyValueFactory<>("action"));
        colDetails.setCellValueFactory(new PropertyValueFactory<>("details"));

        loadLogs();
    }

    private void loadLogs() {
        try {
            logTable.setItems(db.getEventLogs());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
