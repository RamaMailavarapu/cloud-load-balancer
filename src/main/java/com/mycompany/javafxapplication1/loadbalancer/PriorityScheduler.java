package com.mycompany.javafxapplication1.loadbalancer;

import java.util.Comparator;
import java.util.PriorityQueue;

public class PriorityScheduler implements Scheduler {

    private final PriorityQueue<FileRequest> queue =
            new PriorityQueue<>(
                    Comparator.comparingInt(FileRequest::getEffectivePriority)
                              .reversed()
            );

    @Override
    public synchronized void submit(FileRequest request) {
        queue.offer(request);
    }

    @Override
    public synchronized FileRequest next() {
        return queue.poll();
    }
}
