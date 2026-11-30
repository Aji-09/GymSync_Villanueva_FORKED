package com.group3.gymsync.service;

import com.group3.gymsync.config.DatabaseConnection;
import com.group3.gymsync.dao.AdminDAO;
import com.group3.gymsync.model.Admin;
import com.group3.gymsync.util.InputValidator;
import com.group3.gymsync.util.PasswordUtil;

import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;

/**
 * Service handling admin authentication, account creation, and password management.
 */
public class AuthenticationService {
    private final AdminDAO adminDAO;

    public AuthenticationService() {
        this(new DatabaseConnection());
    }

    public AuthenticationService(DatabaseConnection databaseConnection) {
        this(new AdminDAO(databaseConnection));
    }

    public AuthenticationService(AdminDAO adminDAO) {
        this.adminDAO = Objects.requireNonNull(adminDAO, "adminDAO");
    }

    public Optional<Admin> login(String username, String rawPassword) throws SQLException {
        String normalizedUsername = InputValidator.requireNonBlank(username, "Username");
        if (InputValidator.isBlank(rawPassword)) {
            throw new IllegalArgumentException("Password is required.");
        }

        Optional<Admin> adminOpt = adminDAO.findByUsername(normalizedUsername);
        if (adminOpt.isEmpty()) {
            return Optional.empty();
        }

        Admin admin = adminOpt.get();
        if (!PasswordUtil.verifyPassword(rawPassword, admin.getPasswordHash())) {
            return Optional.empty();
        }

        // Automatically upgrade initial unhashed seed credentials upon first verified login.
        if (!PasswordUtil.isHashed(admin.getPasswordHash())) {
            String upgradedHash = PasswordUtil.hashPassword(rawPassword);
            adminDAO.updatePasswordHash(admin.getAdminId(), upgradedHash);
            admin.setPasswordHash(upgradedHash);
        }

        return Optional.of(admin);
    }

    public Admin createAdmin(String username, String rawPassword) throws SQLException {
        String normalizedUsername = InputValidator.requireNonBlank(username, "Username");
        if (InputValidator.isBlank(rawPassword)) {
            throw new IllegalArgumentException("Password is required.");
        }
        if (adminDAO.findByUsername(normalizedUsername).isPresent()) {
            throw new IllegalArgumentException("Username already exists: " + normalizedUsername);
        }

        String hashedPassword = PasswordUtil.hashPassword(rawPassword);
        Admin admin = new Admin(0, normalizedUsername, hashedPassword, null);
        return adminDAO.create(admin);
    }

    public void changePassword(int adminId, String currentPassword, String newPassword) throws SQLException {
        if (InputValidator.isBlank(currentPassword)) {
            throw new IllegalArgumentException("Current password is required.");
        }
        if (InputValidator.isBlank(newPassword)) {
            throw new IllegalArgumentException("New password is required.");
        }

        Admin admin = adminDAO.findById(adminId)
                .orElseThrow(() -> new IllegalArgumentException("Admin account not found."));

        if (!PasswordUtil.verifyPassword(currentPassword, admin.getPasswordHash())) {
            throw new IllegalArgumentException("Current password is incorrect.");
        }

        String newHash = PasswordUtil.hashPassword(newPassword);
        adminDAO.updatePasswordHash(adminId, newHash);
    }

    public Optional<Admin> findById(int adminId) throws SQLException {
        return adminDAO.findById(adminId);
    }

    public Optional<Admin> findByUsername(String username) throws SQLException {
        String normalizedUsername = InputValidator.requireNonBlank(username, "Username");
        return adminDAO.findByUsername(normalizedUsername);
    }
}
