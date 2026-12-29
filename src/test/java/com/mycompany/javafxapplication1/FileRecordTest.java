package com.mycompany.javafxapplication1;

import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FileRecordTest {

    @Test
    void constructorInitialisesFieldsCorrectly() {
        FileRecord record = new FileRecord(
                1,
                "admin",
                "test.txt",
                "hello world"
        );

        assertEquals(1, record.getId());
        assertEquals("admin", record.getOwner());
        assertEquals("test.txt", record.getFilename());
        assertEquals("hello world", record.getContent());
    }

    @Test
    void contentDefaultsToEmptyStringWhenNull() {
        FileRecord record = new FileRecord(
                2,
                "user1",
                "empty.txt",
                null
        );

        assertEquals("", record.getContent());
    }

    @Test
    void filenameCanBeUpdated() {
        FileRecord record = new FileRecord(
                3,
                "user2",
                "old.txt",
                "data"
        );

        record.setFilename("new.txt");

        assertEquals("new.txt", record.getFilename());
    }

    @Test
    void contentCanBeUpdated() {
        FileRecord record = new FileRecord(
                4,
                "user3",
                "file.txt",
                "old"
        );

        record.setContent("new content");

        assertEquals("new content", record.getContent());
    }

    @Test
    void propertiesAreNotNull() {
        FileRecord record = new FileRecord(
                5,
                "owner",
                "file.txt",
                "text"
        );

        assertNotNull(record.idProperty());
        assertNotNull(record.ownerProperty());
        assertNotNull(record.filenameProperty());
        assertNotNull(record.contentProperty());

        assertTrue(record.idProperty() instanceof SimpleIntegerProperty);
        assertTrue(record.ownerProperty() instanceof SimpleStringProperty);
        assertTrue(record.filenameProperty() instanceof SimpleStringProperty);
        assertTrue(record.contentProperty() instanceof SimpleStringProperty);
    }

    @Test
    void toStringReturnsFilename() {
        FileRecord record = new FileRecord(
                6,
                "admin",
                "display.txt",
                "content"
        );

        assertEquals("display.txt", record.toString());
    }
}
