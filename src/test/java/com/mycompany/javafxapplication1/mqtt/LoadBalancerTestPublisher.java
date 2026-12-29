package com.mycompany.javafxapplication1.mqtt;

import com.mycompany.javafxapplication1.mqtt.Topics;
import org.eclipse.paho.client.mqttv3.*;

public class LoadBalancerTestPublisher {

    public static void main(String[] args) throws Exception {

        // ✅ MUST match broker
        String broker = "tcp://127.0.0.1:1883";

        // ✅ UNIQUE client ID
        MqttClient client =
                new MqttClient(broker, "lb-test-publisher-" + System.currentTimeMillis());

        client.connect();

        client.publish(
                Topics.LB_REQUESTS,
                new MqttMessage("alice,UPLOAD,2048,5".getBytes())
        );

        client.publish(
                Topics.LB_REQUESTS,
                new MqttMessage("bob,DOWNLOAD,1024,1".getBytes())
        );

        client.publish(
                Topics.LB_REQUESTS,
                new MqttMessage("charlie,DELETE,512,10".getBytes())
        );

        client.disconnect();

        System.out.println("Test messages sent");
    }
}
