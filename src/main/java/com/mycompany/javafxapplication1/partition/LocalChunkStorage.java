package com.mycompany.javafxapplication1.partition;

import java.nio.file.Files;
import java.nio.file.Path;

public class LocalChunkStorage implements ChunkStorage {

    private final Path baseDir;

    public LocalChunkStorage(String baseDir) {
        this.baseDir = Path.of(baseDir);
    }

    @Override
    public ChunkLocation put(int fileId, int chunkIndex, byte[] ciphertext) throws Exception {
        Files.createDirectories(baseDir);

        Path file = baseDir.resolve(
                "file_" + fileId + "_chunk_" + chunkIndex + ".bin"
        );

        Files.write(file, ciphertext);

        return new ChunkLocation("LOCAL", file.toString());
    }

    @Override
    public byte[] get(ChunkLocation location) throws Exception {
        return Files.readAllBytes(Path.of(location.path));
    }
}
