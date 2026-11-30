package com.group3.gymsync.model;

public class Admin {
    private int adminId;
    private String username;
    private String passwordHash;
    private String createdAt;

    public Admin() {
        this.username = "admin";
    }

    public Admin(int adminId, String username, String passwordHash, String createdAt) {
        this.adminId = adminId;
        this.username = username;
        this.passwordHash = passwordHash;
        this.createdAt = createdAt;
    }

    public boolean verifyCredentials(String inputUsername, String inputPasswordHash) {
        if (inputUsername == null || inputPasswordHash == null) {
            return false;
        }
        return inputUsername.equals(this.username) && inputPasswordHash.equals(this.passwordHash);
    }

    public void changePassword(String currentPasswordHash, String newPasswordHash) {
        if (currentPasswordHash == null || !currentPasswordHash.equals(this.passwordHash)) {
            throw new IllegalArgumentException("Current password is incorrect.");
        }
        if (newPasswordHash == null || newPasswordHash.isBlank()) {
            throw new IllegalArgumentException("New password cannot be empty.");
        }
        this.passwordHash = newPasswordHash;
    }

    public int getAdminId() {
        return adminId;
    }

    public void setAdminId(int adminId) {
        this.adminId = adminId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }
}
