package com.mycompany.javafxapplication1;

import javafx.beans.property.StringProperty;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FileItemTest {

    @Test
    void constructorInitialisesFields() {
        FileItem item = new FileItem(
                "file.txt",
                "12 KB",
                "admin",
                "read"
        );

        assertEquals("file.txt", item.getName());
        assertEquals("12 KB", item.getSize());
        assertEquals("admin", item.getOwner());
        assertEquals("read", item.getPermission());
    }

    @Test
    void settersUpdateValues() {
        FileItem item = new FileItem("a", "1", "x", "read");

        item.setName("new.txt");
        item.setSize("99 KB");
        item.setOwner("user1");
        item.setPermission("write");

        assertEquals("new.txt", item.getName());
        assertEquals("99 KB", item.getSize());
        assertEquals("user1", item.getOwner());
        assertEquals("write", item.getPermission());
    }

    @Test
    void propertiesAreNotNull() {
        FileItem item = new FileItem("a", "1", "x", "read");

        StringProperty nameProp = item.nameProperty();
        StringProperty sizeProp = item.sizeProperty();
        StringProperty ownerProp = item.ownerProperty();
        StringProperty permProp = item.permissionProperty();

        assertNotNull(nameProp);
        assertNotNull(sizeProp);
        assertNotNull(ownerProp);
        assertNotNull(permProp);
    }

    @Test
    void isOwnedByReturnsTrueForOwner() {
        FileItem item = new FileItem("file", "1 KB", "admin", "read");

        assertTrue(item.isOwnedBy("admin"));
        assertTrue(item.isOwnedBy("ADMIN")); // case-insensitive
    }

    @Test
    void isOwnedByReturnsFalseForOtherUser() {
        FileItem item = new FileItem("file", "1 KB", "admin", "read");

        assertFalse(item.isOwnedBy("user"));
        assertFalse(item.isOwnedBy(null));
    }

    @Test
    void canWriteReturnsTrueForOwner() {
        FileItem item = new FileItem("file", "1 KB", "admin", "read");

        assertTrue(item.canWrite("admin"));
    }

    @Test
    void canWriteReturnsTrueWhenPermissionIsWrite() {
        FileItem item = new FileItem("file", "1 KB", "admin", "write");

        assertTrue(item.canWrite("user1"));
    }

    @Test
    void canWriteReturnsFalseWhenReadOnly() {
        FileItem item = new FileItem("file", "1 KB", "admin", "read");

        assertFalse(item.canWrite("user1"));
    }
}
