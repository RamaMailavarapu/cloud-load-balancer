package com.mycompany.javafxapplication1.storage;

import com.mycompany.javafxapplication1.mqtt.MqttClientFactory;
import com.mycompany.javafxapplication1.mqtt.Topics;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttMessage;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

public class StorageHealthPublisher {

    private static final long HEARTBEAT_INTERVAL_MS = 5000;

    public static void main(String[] args) throws Exception {

        // Each container has unique ID
        String nodeId = System.getenv()
                .getOrDefault("STORAGE_NODE_ID", UUID.randomUUID().toString());

        MqttClient client = MqttClientFactory.create("storage-health-" + nodeId);

        System.out.println("[STORAGE] Health publisher started for node " + nodeId);

        while (true) {
            String payload = nodeId + ",ALIVE," + System.currentTimeMillis();

            MqttMessage msg = new MqttMessage(payload.getBytes(StandardCharsets.UTF_8));
            msg.setQos(1);
            msg.setRetained(false);

            client.publish(Topics.STORAGE_HEALTH, msg);
            System.out.println("[STORAGE] Heartbeat sent → " + payload);

            Thread.sleep(HEARTBEAT_INTERVAL_MS);
        }
    }
}
