package com.mycompany.javafxapplication1;

import javafx.beans.property.SimpleStringProperty;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserTest {

    @Test
    void userIsCreatedCorrectly() {
        User user = new User("alice", "hashed123", "admin");

        assertEquals("alice", user.getUsername());
        assertEquals("admin", user.getRole());
        assertEquals("hashed123", user.getHashedPassword());
    }

    @Test
    void usernamePropertyWorks() {
        User user = new User("bob", "hash", "standard");

        SimpleStringProperty prop = user.usernameProperty();

        assertNotNull(prop);
        assertEquals("bob", prop.get());
    }

    @Test
    void rolePropertyWorks() {
        User user = new User("charlie", "hash", "admin");

        SimpleStringProperty prop = user.roleProperty();

        assertNotNull(prop);
        assertEquals("admin", prop.get());
    }

    @Test
    void hashedPasswordCanBeUpdated() {
        User user = new User("david", "oldHash", "standard");

        user.setHashedPassword("newHash");

        assertEquals("newHash", user.getHashedPassword());
    }

    @Test
    void passwordIsNotExposedAsProperty() {
        User user = new User("eve", "secretHash", "standard");

        // Ensure password is NOT a JavaFX property
        assertDoesNotThrow(() -> user.getHashedPassword());
        assertThrows(NoSuchMethodException.class, () ->
                User.class.getDeclaredMethod("hashedPasswordProperty")
        );
    }
}
