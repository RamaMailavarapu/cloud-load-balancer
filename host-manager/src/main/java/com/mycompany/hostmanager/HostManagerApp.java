/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */

package com.mycompany.hostmanager;

/**
 *
 * @author ntu-user
 */


import org.eclipse.paho.client.mqttv3.*;

import java.io.BufferedReader;
import java.io.InputStreamReader;


public class HostManagerApp {

    public static void main(String[] args) throws Exception {

        System.out.println("Host Manager started – listening for scale commands...");

        MqttClient client = new MqttClient(
        "tcp://localhost:1883",
        "host-manager-" + System.currentTimeMillis()
);
client.connect();


        client.setCallback(new MqttCallback() {

            @Override
            public void connectionLost(Throwable cause) {
                System.err.println("MQTT lost: " + cause.getMessage());
            }

            @Override
            public void messageArrived(String topic, MqttMessage message) {
                String command = new String(message.getPayload());
                System.out.println("Host Manager received: " + command);

                try {
                    if ("SCALE_UP".equals(command)) {
                        scaleUp();
                    } else if ("SCALE_DOWN".equals(command)) {
                        scaleDown();
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }

            @Override
            public void deliveryComplete(IMqttDeliveryToken token) {}
        });

        client.subscribe("host/scale");


        // keep alive
        Thread.currentThread().join();
    }

    /* ================= Docker Control ================= */

    private static void scaleUp() throws Exception {
        System.out.println("Scaling UP – starting container");

        ProcessBuilder pb = new ProcessBuilder(
                "docker", "run", "-d",
                "--name", "storage-node-" + System.currentTimeMillis(),
                "pedrombmachado/simple-ssh-container:base"
        );

        run(pb);
    }

    private static void scaleDown() throws Exception {
    System.out.println("Scaling DOWN – stopping storage container");

    ProcessBuilder pb = new ProcessBuilder(
            "docker", "ps", "--filter", "ancestor=pedrombmachado/simple-ssh-container:base", "-q"
    );

    Process p = pb.start();
    BufferedReader br = new BufferedReader(
            new InputStreamReader(p.getInputStream())
    );

    String containerId = br.readLine();
    if (containerId != null) {
        ProcessBuilder stop =
                new ProcessBuilder("docker", "stop", containerId);
        run(stop);
    } else {
        System.out.println("No storage container to stop");
    }
}


    private static void run(ProcessBuilder pb) throws Exception {
        pb.redirectErrorStream(true);
        Process p = pb.start();

        try (BufferedReader br =
                     new BufferedReader(new InputStreamReader(p.getInputStream()))) {
            String line;
            while ((line = br.readLine()) != null) {
                System.out.println(line);
            }
        }
    }
}
