package com.mycompany.javafxapplication1.loadbalancer;

import com.mycompany.javafxapplication1.mqtt.MqttClientFactory;
import com.mycompany.javafxapplication1.mqtt.Topics;
import org.eclipse.paho.client.mqttv3.*;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;

public class LoadBalancerApp {

    // ===============================
    // Load & concurrency control
    // ===============================
    private static final AtomicInteger activeRequests = new AtomicInteger(0);
    private static final Semaphore fileSemaphore = new Semaphore(2, true);
    private static volatile boolean scalingUp = false;


    // ===============================
    // Scheduler strategy
    // ===============================
    private static final Scheduler scheduler = new PriorityScheduler();

    // ===============================
    // Scaling thresholds
    // ===============================
    private static final int SCALE_UP_THRESHOLD = 5;
    private static final int SCALE_DOWN_THRESHOLD = 2;

    private static MqttClient mqttClient;

    // ===============================
    // MAIN
    // ===============================
    public static void main(String[] args) throws Exception {

        System.out.println("Load Balancer starting...");

        mqttClient = MqttClientFactory.create(
                "java-load-balancer-" + System.currentTimeMillis()
        );

        // -------------------------------
        // Subscribe to file requests
        // -------------------------------
        mqttClient.subscribe(Topics.LB_REQUESTS, 1, LoadBalancerApp::onFileRequest);

        // -------------------------------
        // Requirement 8: Health checks
        // -------------------------------
        mqttClient.subscribe(Topics.STORAGE_HEALTH, 1, LoadBalancerApp::onHealthUpdate);

        System.out.println("[LB] Subscribed to topics");
        Thread.currentThread().join(); // keep alive
    }

    // ===============================
    // MQTT handlers
    // ===============================
    private static void onFileRequest(String topic, MqttMessage message) {
        String payload = new String(message.getPayload(), StandardCharsets.UTF_8).trim();

        FileRequest request = parseRequest(payload);
        if (request == null) {
            System.err.println("[LB] Invalid request: " + payload);
            return;
        }

        scheduler.submit(request);
        int load = activeRequests.incrementAndGet();
        checkScaling(load);

        FileRequest next = scheduler.next();
        if (next != null) {
            handleRequest(next);
        }
    }

    private static void onHealthUpdate(String topic, MqttMessage message) {
        String payload = new String(message.getPayload(), StandardCharsets.UTF_8).trim();
        String[] parts = payload.split(",");

        if (parts.length >= 1) {
            String nodeId = parts[0];
            StorageHealthRegistry.updateHeartbeat(nodeId);
            System.out.println("[LB] Health OK → " + nodeId);
        }
    }

    // ===============================
    // Request handling
    // ===============================
    private static void handleRequest(FileRequest req) {

        new Thread(() -> {
            try {
                fileSemaphore.acquire();

                String nodeId = selectHealthyStorageNode();
                if (nodeId == null) {
                    System.err.println("[LB] ❌ No healthy storage nodes");
                    return;
                }

                System.out.println("[LB] Routing " + req + " → " + nodeId);

                String routePayload =
                        nodeId + "," +
                        req.getUser() + "," +
                        req.getOperation() + "," +
                        req.getSize();

                MqttMessage msg = new MqttMessage(routePayload.getBytes(StandardCharsets.UTF_8));
                msg.setQos(1);
                mqttClient.publish(Topics.STORAGE_ROUTE, msg);

                Thread.sleep(800); // simulate work

            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                fileSemaphore.release();
                activeRequests.decrementAndGet();
            }
        }).start();
    }

    // ===============================
    // Helpers
    // ===============================
    private static FileRequest parseRequest(String payload) {
        try {
            String[] p = payload.split(",");
            if (p.length < 4) return null;

            return new FileRequest(
                    p[0].trim(),
                    FileRequest.Operation.valueOf(p[1].trim().toUpperCase()),
                    Long.parseLong(p[2].trim()),
                    Integer.parseInt(p[3].trim())
            );
        } catch (Exception e) {
            return null;
        }
    }

   private static void checkScaling(int load) {
    try {
        if (load > SCALE_UP_THRESHOLD && !scalingUp) {
            scalingUp = true;
            publishScale("SCALE_UP");
        } 
        else if (load < SCALE_DOWN_THRESHOLD && scalingUp) {
            scalingUp = false;
            publishScale("SCALE_DOWN");
        }
    } catch (Exception e) {
        e.printStackTrace();
    }
}


   private static void publishScale(String cmd) throws Exception {
    MqttMessage msg = new MqttMessage(cmd.getBytes(StandardCharsets.UTF_8));
    msg.setQos(1); // at-least-once delivery
    mqttClient.publish(Topics.HOST_SCALE, msg);
    System.out.println("[LB] Scaling command → " + cmd);
}



    // ===============================
    // Requirement 8: Healthy routing
    // ===============================
    private static String selectHealthyStorageNode() {
        return StorageHealthRegistry.getHealthyNodes()
                .stream()
                .findAny()
                .orElse(null);
    }
}
