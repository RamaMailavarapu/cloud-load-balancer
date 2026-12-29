package com.mycompany.javafxapplication1;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

// Represents a file as shown in the File Management table.
public class FileItem {

    private final StringProperty name;
    private final StringProperty size;
    private final StringProperty owner;
    private final StringProperty permission;   // "owner", "read", "write"

    public FileItem(String name, String size, String owner, String permission) {
        this.name       = new SimpleStringProperty(name);
        this.size       = new SimpleStringProperty(size);
        this.owner      = new SimpleStringProperty(owner);
        this.permission = new SimpleStringProperty(permission);
    }

    // ===== Name =====
    public String getName() {
        return name.get();
    }

    public void setName(String value) {
        name.set(value);
    }

    public StringProperty nameProperty() {
        return name;
    }

    // ===== Size =====
    public String getSize() {
        return size.get();
    }

    public void setSize(String value) {
        size.set(value);
    }

    public StringProperty sizeProperty() {
        return size;
    }

    // ===== Owner =====
    public String getOwner() {
        return owner.get();
    }

    public void setOwner(String value) {
        owner.set(value);
    }

    public StringProperty ownerProperty() {
        return owner;
    }

    // ===== Permission =====
    public String getPermission() {
        return permission.get();
    }

    public void setPermission(String value) {
        permission.set(value);
    }

    public StringProperty permissionProperty() {
        return permission;
    }

    // Helpers
    public boolean isOwnedBy(String username) {
        return username != null && username.equalsIgnoreCase(getOwner());
    }

    public boolean canWrite(String username) {
        if (isOwnedBy(username)) return true;
        return "write".equalsIgnoreCase(getPermission());
    }
}
