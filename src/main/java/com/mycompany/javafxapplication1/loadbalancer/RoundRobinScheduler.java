package com.mycompany.javafxapplication1.loadbalancer;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

public class RoundRobinScheduler implements Scheduler {

    private final List<FileRequest> list = new CopyOnWriteArrayList<>();
    private final AtomicInteger index = new AtomicInteger(0);

    @Override
    public void submit(FileRequest request) {
        list.add(request);
    }

    @Override
    public FileRequest next() {
        if (list.isEmpty()) return null;
        int i = Math.abs(index.getAndIncrement() % list.size());
        return list.remove(i);
    }
}
