package com.mycompany.javafxapplication1.mqtt;

public final class Topics {
    private Topics() {}

    // Load balancer
    public static final String LB_REQUESTS = "lb/requests";

    // Scaling
    public static final String HOST_SCALE = "host/scale";

    // ✅ Requirement 8 — Health checks
    public static final String STORAGE_HEALTH = "storage/health";

    // Routing (LB → storage node)
    public static final String STORAGE_ROUTE = "storage/route";
}
