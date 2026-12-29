package com.mycompany.javafxapplication1.mqtt;

import org.eclipse.paho.client.mqttv3.*;

public class MqttSmokeTest {

    public static void main(String[] args) throws Exception {

        String broker = "tcp://host.docker.internal:1883";

        MqttClient client = new MqttClient(broker, "smoke-test");
        client.connect();

        client.subscribe("test/topic", (t, m) ->
            System.out.println("Received: " + new String(m.getPayload()))
        );

        client.publish(
            "test/topic",
            new MqttMessage("HELLO MQTT".getBytes())
        );

        Thread.sleep(2000);
        client.disconnect();
    }
}
