package com.mycompany.javafxapplication1.partition;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

public class MultiContainerChunkStorage implements ChunkStorage {

    private final List<Path> containerRoots;
    private final AtomicInteger rr = new AtomicInteger(0);

    /**
     * Example roots:
     *  /mnt/fs-1/chunks
     *  /mnt/fs-2/chunks
     *  /mnt/fs-3/chunks
     */
    public MultiContainerChunkStorage(List<String> containerRoots) throws IOException {

        this.containerRoots = containerRoots.stream()
                .map(Paths::get)
                .collect(Collectors.toList());

        for (Path p : this.containerRoots) {
            Files.createDirectories(p);
        }
    }

    // =====================================================
    // STORE: round-robin across containers
    // =====================================================
    @Override
    public ChunkLocation put(int fileId, int chunkIndex, byte[] data) throws Exception {

        Path root = containerRoots.get(
                Math.abs(rr.getAndIncrement()) % containerRoots.size()
        );

        String filename = "f" + fileId + "_c" + chunkIndex + ".bin";
        Path target = root.resolve(filename);

        Files.write(
                target,
                data,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING
        );

        return new ChunkLocation(
                root.getFileName().toString(),
                target.toString()
        );
    }

    // =====================================================
    // READ
    // =====================================================
    @Override
    public byte[] get(ChunkLocation location) throws Exception {

        Path path = Paths.get(location.path);

        if (!Files.exists(path)) {
            throw new IOException("Chunk missing at " + location.path);
        }

        return Files.readAllBytes(path);
    }
}
