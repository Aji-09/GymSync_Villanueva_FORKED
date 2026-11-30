package com.group3.gymsync.dao;

import com.group3.gymsync.config.DatabaseConnection;
import com.group3.gymsync.model.MembershipPlan;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Data Access Object for CRUD operations on the {@code membership_plans} table.
 */
public class MembershipPlanDAO extends BaseDAO {
    private static final String SELECT_COLUMNS =
            "SELECT plan_id, plan_name, duration_days, standard_fee, description, status FROM membership_plans";

    public MembershipPlanDAO() {
        super();
    }

    public MembershipPlanDAO(DatabaseConnection databaseConnection) {
        super(databaseConnection);
    }

    public MembershipPlan create(MembershipPlan plan) throws SQLException {
        Objects.requireNonNull(plan, "plan");
        String sql = "INSERT INTO membership_plans (plan_name, duration_days, standard_fee, description, status) "
                + "VALUES (?, ?, ?, ?, ?)";
        int id = executeInsertWithGeneratedKey(sql, ps -> {
            ps.setString(1, plan.getPlanName());
            ps.setInt(2, plan.getDurationDays());
            ps.setInt(3, plan.getStandardFee());
            setNullableString(ps, 4, plan.getDescription());
            ps.setString(5, plan.getStatus());
        });
        plan.setPlanId(id);
        return plan;
    }

    public Optional<MembershipPlan> findById(int planId) throws SQLException {
        String sql = SELECT_COLUMNS + " WHERE plan_id = ?";
        return queryForObject(sql, ps -> ps.setInt(1, planId), MembershipPlanDAO::mapRow);
    }

    public Optional<MembershipPlan> findByPlanName(String planName) throws SQLException {
        Objects.requireNonNull(planName, "planName");
        String sql = SELECT_COLUMNS + " WHERE plan_name = ?";
        return queryForObject(sql, ps -> ps.setString(1, planName), MembershipPlanDAO::mapRow);
    }

    public List<MembershipPlan> findAll() throws SQLException {
        String sql = SELECT_COLUMNS + " ORDER BY plan_id";
        return queryForList(sql, null, MembershipPlanDAO::mapRow);
    }

    public List<MembershipPlan> findByStatus(String status) throws SQLException {
        Objects.requireNonNull(status, "status");
        String sql = SELECT_COLUMNS + " WHERE status = ? ORDER BY plan_id";
        return queryForList(sql, ps -> ps.setString(1, status), MembershipPlanDAO::mapRow);
    }

    public boolean update(MembershipPlan plan) throws SQLException {
        Objects.requireNonNull(plan, "plan");
        String sql = "UPDATE membership_plans SET plan_name = ?, duration_days = ?, standard_fee = ?, "
                + "description = ?, status = ? WHERE plan_id = ?";
        return executeUpdate(sql, ps -> {
            ps.setString(1, plan.getPlanName());
            ps.setInt(2, plan.getDurationDays());
            ps.setInt(3, plan.getStandardFee());
            setNullableString(ps, 4, plan.getDescription());
            ps.setString(5, plan.getStatus());
            ps.setInt(6, plan.getPlanId());
        }) > 0;
    }

    public boolean updateStatus(int planId, String status) throws SQLException {
        Objects.requireNonNull(status, "status");
        String sql = "UPDATE membership_plans SET status = ? WHERE plan_id = ?";
        return executeUpdate(sql, ps -> {
            ps.setString(1, status);
            ps.setInt(2, planId);
        }) > 0;
    }

    public boolean delete(int planId) throws SQLException {
        String sql = "DELETE FROM membership_plans WHERE plan_id = ?";
        return executeUpdate(sql, ps -> ps.setInt(1, planId)) > 0;
    }

    private static MembershipPlan mapRow(ResultSet rs) throws SQLException {
        return new MembershipPlan(
                rs.getInt("plan_id"),
                rs.getString("plan_name"),
                rs.getInt("duration_days"),
                rs.getInt("standard_fee"),
                rs.getString("description"),
                rs.getString("status")
        );
    }
}
