package com.mycompany.javafxapplication1.loadbalancer;

public class FileRequest {

    public enum Operation { UPLOAD, DOWNLOAD, DELETE }

    private final String user;
    private final Operation operation;
    private final long size;
    private final int basePriority;
    private final long arrivalTime;

    public FileRequest(String user,
                       Operation operation,
                       long size,
                       int basePriority) {

        this.user = user;
        this.operation = operation;
        this.size = size;
        this.basePriority = basePriority;
        this.arrivalTime = System.currentTimeMillis();
    }

    public String getUser() { return user; }
    public Operation getOperation() { return operation; }
    public long getSize() { return size; }
    public int getBasePriority() { return basePriority; }
    public long getArrivalTime() { return arrivalTime; }

    /**
     * Requirement P — Aging mechanism
     * Priority increases with waiting time
     */
    public int getEffectivePriority() {
        long waitMs = System.currentTimeMillis() - arrivalTime;
        int agingBoost = (int) (waitMs / 1000); // +1 per second waiting
        return basePriority + agingBoost;
    }

    @Override
    public String toString() {
        return "FileRequest{" +
                "user='" + user + '\'' +
                ", op=" + operation +
                ", basePriority=" + basePriority +
                ", effectivePriority=" + getEffectivePriority() +
                '}';
    }
}
