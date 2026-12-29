package com.mycompany.javafxapplication1.sync;

public class SyncRecord {
    public final long id;
    public final String tableName;
    public final String rowUuid;
    public final String operation;   // "UPSERT" or "DELETE"
    public final String payloadJson; // nullable for DELETE
    public final long updatedAt;
    public final String status;
    public final int retries;

    public SyncRecord(long id, String tableName, String rowUuid, String operation,
                      String payloadJson, long updatedAt, String status, int retries) {
        this.id = id;
        this.tableName = tableName;
        this.rowUuid = rowUuid;
        this.operation = operation;
        this.payloadJson = payloadJson;
        this.updatedAt = updatedAt;
        this.status = status;
        this.retries = retries;
    }
}
