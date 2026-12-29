package com.mycompany.javafxapplication1.loadbalancer;

import junit.framework.TestCase;
import java.util.Set;

public class StorageHealthRegistryTest extends TestCase {

    public StorageHealthRegistryTest(String testName) {
        super(testName);
    }

    /**
     * Test updateHeartbeat() followed by isHealthy()
     */
    public void testUpdateHeartbeatAndIsHealthy() {
        String nodeId = "node-1";

        StorageHealthRegistry.updateHeartbeat(nodeId);

        boolean result = StorageHealthRegistry.isHealthy(nodeId);
        assertTrue(result);
    }

    /**
     * Test isHealthy() returns false for unknown node
     */
    public void testIsHealthyUnknownNode() {
        String nodeId = "unknown-node";

        boolean result = StorageHealthRegistry.isHealthy(nodeId);
        assertFalse(result);
    }

    /**
     * Test getHealthyNodes() contains recently updated node
     */
    public void testGetHealthyNodesWithActiveNode() {
        String nodeId = "node-2";

        StorageHealthRegistry.updateHeartbeat(nodeId);
        Set<String> healthyNodes = StorageHealthRegistry.getHealthyNodes();

        assertNotNull(healthyNodes);
        assertTrue(healthyNodes.contains(nodeId));
    }

    /**
     * Test expired node is removed after timeout
     */
    public void testExpiredNodeIsRemoved() throws InterruptedException {
        String nodeId = "node-expired";

        StorageHealthRegistry.updateHeartbeat(nodeId);

        // Wait longer than TIMEOUT_MS (10 seconds)
        Thread.sleep(11_000);

        boolean healthy = StorageHealthRegistry.isHealthy(nodeId);
        assertFalse(healthy);

        Set<String> healthyNodes = StorageHealthRegistry.getHealthyNodes();
        assertFalse(healthyNodes.contains(nodeId));
    }
}
