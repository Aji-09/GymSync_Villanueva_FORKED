package com.group3.gymsync.dao;

import com.group3.gymsync.config.DatabaseConnection;
import com.group3.gymsync.model.Member;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Data Access Object for CRUD operations on the {@code members} table.
 */
public class MemberDAO extends BaseDAO {
    private static final String SELECT_COLUMNS =
            "SELECT member_id, member_code, full_name, contact_number, email, date_registered, status FROM members";

    public MemberDAO() {
        super();
    }

    public MemberDAO(DatabaseConnection databaseConnection) {
        super(databaseConnection);
    }

    public Member create(Member member) throws SQLException {
        Objects.requireNonNull(member, "member");
        String sql = "INSERT INTO members (member_code, full_name, contact_number, email, date_registered, status) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        int id = executeInsertWithGeneratedKey(sql, ps -> {
            ps.setString(1, member.getMemberCode());
            ps.setString(2, member.getFullName());
            setNullableString(ps, 3, member.getContactNumber());
            setNullableString(ps, 4, member.getEmail());
            ps.setString(5, member.getDateRegistered());
            ps.setString(6, member.getStatus());
        });
        member.setMemberId(id);
        return member;
    }

    public Optional<Member> findById(int memberId) throws SQLException {
        String sql = SELECT_COLUMNS + " WHERE member_id = ?";
        return queryForObject(sql, ps -> ps.setInt(1, memberId), MemberDAO::mapRow);
    }

    public Optional<Member> findByMemberCode(String memberCode) throws SQLException {
        Objects.requireNonNull(memberCode, "memberCode");
        String sql = SELECT_COLUMNS + " WHERE member_code = ?";
        return queryForObject(sql, ps -> ps.setString(1, memberCode), MemberDAO::mapRow);
    }

    public Optional<Member> findByEmail(String email) throws SQLException {
        Objects.requireNonNull(email, "email");
        String sql = SELECT_COLUMNS + " WHERE email = ?";
        return queryForObject(sql, ps -> ps.setString(1, email), MemberDAO::mapRow);
    }

    public List<Member> findAll() throws SQLException {
        String sql = SELECT_COLUMNS + " ORDER BY member_id";
        return queryForList(sql, null, MemberDAO::mapRow);
    }

    public List<Member> findByStatus(String status) throws SQLException {
        Objects.requireNonNull(status, "status");
        String sql = SELECT_COLUMNS + " WHERE status = ? ORDER BY member_id";
        return queryForList(sql, ps -> ps.setString(1, status), MemberDAO::mapRow);
    }

    public List<Member> searchByNameOrCode(String keyword) throws SQLException {
        if (keyword == null || keyword.isBlank()) {
            return findAll();
        }
        String pattern = "%" + escapeLike(keyword.trim()) + "%";
        String sql = SELECT_COLUMNS
                + " WHERE full_name LIKE ? ESCAPE '\\' OR member_code LIKE ? ESCAPE '\\' ORDER BY member_id";
        return queryForList(sql, ps -> {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
        }, MemberDAO::mapRow);
    }

    public boolean update(Member member) throws SQLException {
        Objects.requireNonNull(member, "member");
        String sql = "UPDATE members SET member_code = ?, full_name = ?, contact_number = ?, "
                + "email = ?, date_registered = ?, status = ? WHERE member_id = ?";
        return executeUpdate(sql, ps -> {
            ps.setString(1, member.getMemberCode());
            ps.setString(2, member.getFullName());
            setNullableString(ps, 3, member.getContactNumber());
            setNullableString(ps, 4, member.getEmail());
            ps.setString(5, member.getDateRegistered());
            ps.setString(6, member.getStatus());
            ps.setInt(7, member.getMemberId());
        }) > 0;
    }

    public boolean updateStatus(int memberId, String status) throws SQLException {
        Objects.requireNonNull(status, "status");
        String sql = "UPDATE members SET status = ? WHERE member_id = ?";
        return executeUpdate(sql, ps -> {
            ps.setString(1, status);
            ps.setInt(2, memberId);
        }) > 0;
    }

    public boolean delete(int memberId) throws SQLException {
        String sql = "DELETE FROM members WHERE member_id = ?";
        return executeUpdate(sql, ps -> ps.setInt(1, memberId)) > 0;
    }

    private static Member mapRow(ResultSet rs) throws SQLException {
        return new Member(
                rs.getInt("member_id"),
                rs.getString("member_code"),
                rs.getString("full_name"),
                rs.getString("contact_number"),
                rs.getString("email"),
                rs.getString("date_registered"),
                rs.getString("status")
        );
    }
}
