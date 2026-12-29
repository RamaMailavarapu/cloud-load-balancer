package com.mycompany.javafxapplication1;

import java.net.URL;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class App extends Application {

    private static final DB db = new DB();
    private static final LocalCacheDB cache = new LocalCacheDB();

    public static DB getDb() { return db; }
    public static LocalCacheDB getCache() { return cache; }

    @Override
    public void start(Stage stage) throws Exception {

        // Existing DB setup (DO NOT TOUCH)
        db.createTable("Users");
        db.createFileSharesTable();
        db.createEventLogsTable();
        db.ensureDefaultAdmin();

        // Local cache + logging
        cache.init();
        AuditLogger.init();

        db.logSystemEvent(
                "APP_START",
                "App",
                "Application started, DB + cache initialised",
                "SUCCESS"
        );

        Parent root = FXMLLoader.load(
                getClass().getResource("primary.fxml")
        );

        Scene scene = new Scene(root, 640, 480);

        // ✅ SAFE CSS LOAD
        URL css = getClass().getResource("app.css");
        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        } else {
            System.out.println("WARNING: app.css not found");
        }

        stage.setScene(scene);
        stage.setTitle("Login Page");
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
    
}
