package com.mycompany.javafxapplication1;

import java.security.MessageDigest;

public class PasswordUtil {

    public static String hashPassword(String password) {
        if (password == null || password.length() < 1)
            throw new IllegalArgumentException("Password must be at least 1 character");

        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(password.getBytes());
            StringBuilder sb = new StringBuilder();

            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException("Password hashing failed", e);
        }
    }

    public static boolean verify(String rawPassword, String storedHash) {
        return hashPassword(rawPassword).equals(storedHash);
    }
}
