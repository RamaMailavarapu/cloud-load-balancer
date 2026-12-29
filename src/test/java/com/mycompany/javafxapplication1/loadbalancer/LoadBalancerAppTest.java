package com.mycompany.javafxapplication1.loadbalancer;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class LoadBalancerAppTest {

    /* =====================================================
       parseRequest() — private helper
       ===================================================== */
    @Test
    void parseRequestValidPayloadCreatesRequest() throws Exception {
        Method parse =
                LoadBalancerApp.class.getDeclaredMethod("parseRequest", String.class);
        parse.setAccessible(true);

        Object result = parse.invoke(
                null,
                "alice,UPLOAD,2048,3"
        );

        assertNotNull(result);
        assertTrue(result instanceof FileRequest);

        FileRequest req = (FileRequest) result;

        assertEquals("alice", req.getUser());
        assertEquals(FileRequest.Operation.UPLOAD, req.getOperation());
        assertEquals(2048L, req.getSize());
        assertEquals(3, req.getBasePriority());
    }

    @Test
    void parseRequestRejectsMalformedPayload() throws Exception {
        Method parse =
                LoadBalancerApp.class.getDeclaredMethod("parseRequest", String.class);
        parse.setAccessible(true);

        Object result = parse.invoke(
                null,
                "bad,input"
        );

        assertNull(result);
    }

    /* =====================================================
       Requirement 8 — healthy node selection
       ===================================================== */
    @Test
    void selectHealthyStorageNodeReturnsNullWhenNoneAvailable() throws Exception {
        StorageHealthRegistry.clear();

        Method select =
                LoadBalancerApp.class.getDeclaredMethod("selectHealthyStorageNode");
        select.setAccessible(true);

        Object node = select.invoke(null);

        assertNull(node);
    }

    @Test
    void selectHealthyStorageNodeReturnsExistingNode() throws Exception {
        StorageHealthRegistry.clear();
        StorageHealthRegistry.updateHeartbeat("node-1");

        Method select =
                LoadBalancerApp.class.getDeclaredMethod("selectHealthyStorageNode");
        select.setAccessible(true);

        Object node = select.invoke(null);

        assertEquals("node-1", node);
    }

    /* =====================================================
       Scaling decision logic (logic-only)
       ===================================================== */
    @Test
    void scalingThresholdsAreCorrectlyDefined() throws Exception {
        var up =
                LoadBalancerApp.class.getDeclaredField("SCALE_UP_THRESHOLD");
        var down =
                LoadBalancerApp.class.getDeclaredField("SCALE_DOWN_THRESHOLD");

        up.setAccessible(true);
        down.setAccessible(true);

        assertEquals(5, up.getInt(null));
        assertEquals(2, down.getInt(null));
    }
}
