package com.mycompany.javafxapplication1;

import javafx.beans.property.SimpleStringProperty;

public class User {

    private final SimpleStringProperty username;
    private final SimpleStringProperty role;

    // ⚠️ hashed password is NOT exposed as a property
    private String hashedPassword;

    public User(String username, String hashedPassword, String role) {
        this.username = new SimpleStringProperty(username);
        this.hashedPassword = hashedPassword;
        this.role = new SimpleStringProperty(role);
    }

    // ---------- Username ----------
    public String getUsername() {
        return username.get();
    }

    public SimpleStringProperty usernameProperty() {
        return username;
    }

    // ---------- Role ----------
    public String getRole() {
        return role.get();
    }

    public SimpleStringProperty roleProperty() {
        return role;
    }

    // ---------- Password (SECURE) ----------
    public String getHashedPassword() {
        return hashedPassword;
    }

    public void setHashedPassword(String hashedPassword) {
        this.hashedPassword = hashedPassword;
    }
}
