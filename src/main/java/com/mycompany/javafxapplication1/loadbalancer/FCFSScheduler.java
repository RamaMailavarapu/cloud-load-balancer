package com.mycompany.javafxapplication1.loadbalancer;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

public class FCFSScheduler implements Scheduler {

    private final Queue<FileRequest> queue = new ConcurrentLinkedQueue<>();

    @Override
    public void submit(FileRequest request) {
        queue.offer(request);
    }

    @Override
    public FileRequest next() {
        return queue.poll();
    }
}
