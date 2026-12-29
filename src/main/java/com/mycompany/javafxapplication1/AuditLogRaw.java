package com.mycompany.javafxapplication1;

public class AuditLogRaw {

    private final String timestamp;
    private final String level;
    private final String user;
    private final String action;
    private final String details;

    public AuditLogRaw(String timestamp,
                       String level,
                       String user,
                       String action,
                       String details) {
        this.timestamp = timestamp;
        this.level = level;
        this.user = user;
        this.action = action;
        this.details = details;
    }

    public String getTimestamp() { return timestamp; }
    public String getLevel()     { return level; }
    public String getUser()      { return user; }
    public String getAction()    { return action; }
    public String getDetails()   { return details; }
}
