package com.mycompany.javafxapplication1.loadbalancer;

public interface Scheduler {
    void submit(FileRequest request);
    FileRequest next();
}
