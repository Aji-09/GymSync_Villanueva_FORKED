package com.group3.gymsync.dao;

import com.group3.gymsync.config.DatabaseConnection;
import com.group3.gymsync.model.Admin;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Data Access Object for CRUD operations on the {@code admin} table.
 */
public class AdminDAO extends BaseDAO {
    private static final String SELECT_COLUMNS =
            "SELECT admin_id, username, password_hash, created_at FROM admin";

    public AdminDAO() {
        super();
    }

    public AdminDAO(DatabaseConnection databaseConnection) {
        super(databaseConnection);
    }

    public Admin create(Admin admin) throws SQLException {
        Objects.requireNonNull(admin, "admin");
        boolean hasCreatedAt = admin.getCreatedAt() != null && !admin.getCreatedAt().isBlank();
        String sql = hasCreatedAt
                ? "INSERT INTO admin (username, password_hash, created_at) VALUES (?, ?, ?)"
                : "INSERT INTO admin (username, password_hash) VALUES (?, ?)";

        int id = executeInsertWithGeneratedKey(sql, ps -> {
            ps.setString(1, admin.getUsername());
            ps.setString(2, admin.getPasswordHash());
            if (hasCreatedAt) {
                ps.setString(3, admin.getCreatedAt());
            }
        });
        admin.setAdminId(id);

        if (!hasCreatedAt) {
            findById(id).ifPresent(saved -> admin.setCreatedAt(saved.getCreatedAt()));
        }
        return admin;
    }

    public Optional<Admin> findById(int adminId) throws SQLException {
        String sql = SELECT_COLUMNS + " WHERE admin_id = ?";
        return queryForObject(sql, ps -> ps.setInt(1, adminId), AdminDAO::mapRow);
    }

    public Optional<Admin> findByUsername(String username) throws SQLException {
        Objects.requireNonNull(username, "username");
        String sql = SELECT_COLUMNS + " WHERE username = ?";
        return queryForObject(sql, ps -> ps.setString(1, username), AdminDAO::mapRow);
    }

    public List<Admin> findAll() throws SQLException {
        String sql = SELECT_COLUMNS + " ORDER BY admin_id";
        return queryForList(sql, null, AdminDAO::mapRow);
    }

    public boolean update(Admin admin) throws SQLException {
        Objects.requireNonNull(admin, "admin");
        String sql = "UPDATE admin SET username = ?, password_hash = ? WHERE admin_id = ?";
        return executeUpdate(sql, ps -> {
            ps.setString(1, admin.getUsername());
            ps.setString(2, admin.getPasswordHash());
            ps.setInt(3, admin.getAdminId());
        }) > 0;
    }

    public boolean updatePasswordHash(int adminId, String newPasswordHash) throws SQLException {
        Objects.requireNonNull(newPasswordHash, "newPasswordHash");
        String sql = "UPDATE admin SET password_hash = ? WHERE admin_id = ?";
        return executeUpdate(sql, ps -> {
            ps.setString(1, newPasswordHash);
            ps.setInt(2, adminId);
        }) > 0;
    }

    public boolean delete(int adminId) throws SQLException {
        String sql = "DELETE FROM admin WHERE admin_id = ?";
        return executeUpdate(sql, ps -> ps.setInt(1, adminId)) > 0;
    }

    private static Admin mapRow(ResultSet rs) throws SQLException {
        return new Admin(
                rs.getInt("admin_id"),
                rs.getString("username"),
                rs.getString("password_hash"),
                rs.getString("created_at")
        );
    }
}
