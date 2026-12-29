package com.mycompany.javafxapplication1.mqtt;

import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;

public class MqttClientFactory {

    public static MqttClient create(String clientId) throws Exception {

        // ✅ Docker-safe default (service name on same network)
        String broker = System.getenv().getOrDefault("MQTT_BROKER", "tcp://mqtt-broker:1883");

        System.out.println("[MQTT] Creating client → " + clientId);
        System.out.println("[MQTT] Broker → " + broker);
        System.out.println("[MQTT] Connecting...");

        MqttClient client = new MqttClient(broker, clientId);

        MqttConnectOptions opt = new MqttConnectOptions();
        opt.setAutomaticReconnect(true);
        opt.setCleanSession(true);
        opt.setConnectionTimeout(5);

        client.connect(opt);
        return client;
    }
}
