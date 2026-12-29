package com.mycompany.javafxapplication1.partition;

import java.io.File;
import com.mycompany.javafxapplication1.partition.LocalChunkStorage;

public class PartitionTest {

    public static void main(String[] args) throws Exception {
        FilePartitionService fps =
        new FilePartitionService(
                new LocalChunkStorage("/app_storage/chunks")
        );

        File input = new File("test.txt");
        File output = new File("recovered.txt");

        fps.storeFile(input, "ntu-user");

        // If this is the first file inserted in empty DB, file_id is typically 1.
        // Otherwise, query DB for latest inserted file_id.
        fps.retrieveFile(1, output);

        System.out.println("✅ Partition test completed successfully");
    }
}
