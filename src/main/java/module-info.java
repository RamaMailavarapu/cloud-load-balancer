module com.mycompany.javafxapplication1 {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.graphics;
    requires java.base;
    requires java.sql; // added
    requires org.eclipse.paho.client.mqttv3; // MQTT library
    requires com.google.gson;
    
    //Requirement 18: Remote terminal (JSch)
    requires jsch;



    opens com.mycompany.javafxapplication1 to javafx.fxml;
    opens com.mycompany.javafxapplication1.loadbalancer;
    opens com.mycompany.javafxapplication1.mqtt;

    exports com.mycompany.javafxapplication1;
}
