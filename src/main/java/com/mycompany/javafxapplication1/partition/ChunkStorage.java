package com.mycompany.javafxapplication1.partition;

public interface ChunkStorage {

    class ChunkLocation {
        public final String node;
        public final String path;

        public ChunkLocation(String node, String path) {
            this.node = node;
            this.path = path;
        }
    }

    ChunkLocation put(int fileId, int chunkIndex, byte[] data) throws Exception;

    byte[] get(ChunkLocation location) throws Exception;
}
