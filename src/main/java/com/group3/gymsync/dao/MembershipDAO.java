package com.group3.gymsync.dao;

import com.group3.gymsync.config.DatabaseConnection;
import com.group3.gymsync.model.Membership;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Data Access Object for CRUD operations on the {@code memberships} table.
 */
public class MembershipDAO extends BaseDAO {
    private static final String SELECT_COLUMNS =
            "SELECT membership_id, membership_code, member_id, plan_id, start_date, end_date, "
                    + "base_fee, custom_fee, total_fee, status FROM memberships";

    public MembershipDAO() {
        super();
    }

    public MembershipDAO(DatabaseConnection databaseConnection) {
        super(databaseConnection);
    }

    public Membership create(Membership membership) throws SQLException {
        Objects.requireNonNull(membership, "membership");
        String sql = "INSERT INTO memberships "
                + "(membership_code, member_id, plan_id, start_date, end_date, base_fee, custom_fee, total_fee, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        int id = executeInsertWithGeneratedKey(sql, ps -> {
            ps.setString(1, membership.getMembershipCode());
            ps.setInt(2, membership.getMemberId());
            ps.setInt(3, membership.getPlanId());
            ps.setString(4, membership.getStartDate());
            ps.setString(5, membership.getEndDate());
            ps.setInt(6, membership.getBaseFee());
            ps.setInt(7, membership.getCustomFee());
            ps.setInt(8, membership.getTotalFee());
            ps.setString(9, membership.getStatus());
        });
        membership.setMembershipId(id);
        return membership;
    }

    public Optional<Membership> findById(int membershipId) throws SQLException {
        String sql = SELECT_COLUMNS + " WHERE membership_id = ?";
        return queryForObject(sql, ps -> ps.setInt(1, membershipId), MembershipDAO::mapRow);
    }

    public Optional<Membership> findByMembershipCode(String membershipCode) throws SQLException {
        Objects.requireNonNull(membershipCode, "membershipCode");
        String sql = SELECT_COLUMNS + " WHERE membership_code = ?";
        return queryForObject(sql, ps -> ps.setString(1, membershipCode), MembershipDAO::mapRow);
    }

    public List<Membership> findAll() throws SQLException {
        String sql = SELECT_COLUMNS + " ORDER BY membership_id";
        return queryForList(sql, null, MembershipDAO::mapRow);
    }

    public List<Membership> findByMemberId(int memberId) throws SQLException {
        String sql = SELECT_COLUMNS + " WHERE member_id = ? ORDER BY membership_id DESC";
        return queryForList(sql, ps -> ps.setInt(1, memberId), MembershipDAO::mapRow);
    }

    public Optional<Membership> findActiveByMemberId(int memberId) throws SQLException {
        String sql = SELECT_COLUMNS + " WHERE member_id = ? AND status = ? "
                + "ORDER BY end_date DESC, membership_id DESC LIMIT 1";
        return queryForObject(sql, ps -> {
            ps.setInt(1, memberId);
            ps.setString(2, Membership.STATUS_ACTIVE);
        }, MembershipDAO::mapRow);
    }

    public List<Membership> findByStatus(String status) throws SQLException {
        Objects.requireNonNull(status, "status");
        String sql = SELECT_COLUMNS + " WHERE status = ? ORDER BY membership_id";
        return queryForList(sql, ps -> ps.setString(1, status), MembershipDAO::mapRow);
    }

    public boolean update(Membership membership) throws SQLException {
        Objects.requireNonNull(membership, "membership");
        String sql = "UPDATE memberships SET membership_code = ?, member_id = ?, plan_id = ?, "
                + "start_date = ?, end_date = ?, base_fee = ?, custom_fee = ?, total_fee = ?, status = ? "
                + "WHERE membership_id = ?";
        return executeUpdate(sql, ps -> {
            ps.setString(1, membership.getMembershipCode());
            ps.setInt(2, membership.getMemberId());
            ps.setInt(3, membership.getPlanId());
            ps.setString(4, membership.getStartDate());
            ps.setString(5, membership.getEndDate());
            ps.setInt(6, membership.getBaseFee());
            ps.setInt(7, membership.getCustomFee());
            ps.setInt(8, membership.getTotalFee());
            ps.setString(9, membership.getStatus());
            ps.setInt(10, membership.getMembershipId());
        }) > 0;
    }

    public boolean updateStatus(int membershipId, String status) throws SQLException {
        Objects.requireNonNull(status, "status");
        String sql = "UPDATE memberships SET status = ? WHERE membership_id = ?";
        return executeUpdate(sql, ps -> {
            ps.setString(1, status);
            ps.setInt(2, membershipId);
        }) > 0;
    }

    public boolean delete(int membershipId) throws SQLException {
        String sql = "DELETE FROM memberships WHERE membership_id = ?";
        return executeUpdate(sql, ps -> ps.setInt(1, membershipId)) > 0;
    }

    private static Membership mapRow(ResultSet rs) throws SQLException {
        return new Membership(
                rs.getInt("membership_id"),
                rs.getString("membership_code"),
                rs.getInt("member_id"),
                rs.getInt("plan_id"),
                rs.getString("start_date"),
                rs.getString("end_date"),
                rs.getInt("base_fee"),
                rs.getInt("custom_fee"),
                rs.getInt("total_fee"),
                rs.getString("status")
        );
    }
}
