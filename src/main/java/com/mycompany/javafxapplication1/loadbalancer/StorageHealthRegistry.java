package com.mycompany.javafxapplication1.loadbalancer;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class StorageHealthRegistry {

    // nodeId → last heartbeat timestamp
    private static final Map<String, Long> healthMap = new ConcurrentHashMap<>();

    // heartbeat timeout (10 seconds)
    private static final long TIMEOUT_MS = 10_000;

    public static void updateHeartbeat(String nodeId) {
        healthMap.put(nodeId, System.currentTimeMillis());
    }

    public static boolean isHealthy(String nodeId) {
        Long lastSeen = healthMap.get(nodeId);
        return lastSeen != null &&
               (System.currentTimeMillis() - lastSeen) <= TIMEOUT_MS;
    }

    public static Set<String> getHealthyNodes() {
        long now = System.currentTimeMillis();
        healthMap.entrySet().removeIf(
                e -> (now - e.getValue()) > TIMEOUT_MS
        );
        return healthMap.keySet();
    }
}
