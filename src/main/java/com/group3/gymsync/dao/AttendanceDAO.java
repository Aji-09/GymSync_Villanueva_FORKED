package com.group3.gymsync.dao;

import com.group3.gymsync.config.DatabaseConnection;
import com.group3.gymsync.model.Attendance;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Data Access Object for CRUD operations on the {@code attendance} table.
 */
public class AttendanceDAO extends BaseDAO {
    private static final String SELECT_COLUMNS =
            "SELECT attendance_id, member_id, membership_id, check_in, check_out, access_result, denial_reason "
                    + "FROM attendance";

    public AttendanceDAO() {
        super();
    }

    public AttendanceDAO(DatabaseConnection databaseConnection) {
        super(databaseConnection);
    }

    public Attendance create(Attendance attendance) throws SQLException {
        Objects.requireNonNull(attendance, "attendance");
        String sql = "INSERT INTO attendance "
                + "(member_id, membership_id, check_in, check_out, access_result, denial_reason) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        int id = executeInsertWithGeneratedKey(sql, ps -> {
            ps.setInt(1, attendance.getMemberId());
            setNullableInt(ps, 2, attendance.getMembershipId());
            ps.setString(3, attendance.getCheckIn());
            setNullableString(ps, 4, attendance.getCheckOut());
            ps.setString(5, attendance.getAccessResult());
            setNullableString(ps, 6, attendance.getDenialReason());
        });
        attendance.setAttendanceId(id);
        return attendance;
    }

    public Optional<Attendance> findById(int attendanceId) throws SQLException {
        String sql = SELECT_COLUMNS + " WHERE attendance_id = ?";
        return queryForObject(sql, ps -> ps.setInt(1, attendanceId), AttendanceDAO::mapRow);
    }

    public List<Attendance> findAll() throws SQLException {
        String sql = SELECT_COLUMNS + " ORDER BY attendance_id DESC";
        return queryForList(sql, null, AttendanceDAO::mapRow);
    }

    public List<Attendance> findByMemberId(int memberId) throws SQLException {
        String sql = SELECT_COLUMNS + " WHERE member_id = ? ORDER BY check_in DESC, attendance_id DESC";
        return queryForList(sql, ps -> ps.setInt(1, memberId), AttendanceDAO::mapRow);
    }

    public List<Attendance> findByMembershipId(int membershipId) throws SQLException {
        String sql = SELECT_COLUMNS + " WHERE membership_id = ? ORDER BY check_in DESC, attendance_id DESC";
        return queryForList(sql, ps -> ps.setInt(1, membershipId), AttendanceDAO::mapRow);
    }

    public List<Attendance> findByDate(String isoDatePrefix) throws SQLException {
        Objects.requireNonNull(isoDatePrefix, "isoDatePrefix");
        String pattern = escapeLike(isoDatePrefix.trim()) + "%";
        String sql = SELECT_COLUMNS + " WHERE check_in LIKE ? ESCAPE '\\' ORDER BY check_in, attendance_id";
        return queryForList(sql, ps -> ps.setString(1, pattern), AttendanceDAO::mapRow);
    }

    public Optional<Attendance> findOpenCheckInByMemberId(int memberId) throws SQLException {
        String sql = SELECT_COLUMNS + " WHERE member_id = ? AND access_result = ? AND check_out IS NULL "
                + "ORDER BY check_in DESC, attendance_id DESC LIMIT 1";
        return queryForObject(sql, ps -> {
            ps.setInt(1, memberId);
            ps.setString(2, Attendance.ACCESS_GRANTED);
        }, AttendanceDAO::mapRow);
    }

    public boolean update(Attendance attendance) throws SQLException {
        Objects.requireNonNull(attendance, "attendance");
        String sql = "UPDATE attendance SET member_id = ?, membership_id = ?, check_in = ?, "
                + "check_out = ?, access_result = ?, denial_reason = ? WHERE attendance_id = ?";
        return executeUpdate(sql, ps -> {
            ps.setInt(1, attendance.getMemberId());
            setNullableInt(ps, 2, attendance.getMembershipId());
            ps.setString(3, attendance.getCheckIn());
            setNullableString(ps, 4, attendance.getCheckOut());
            ps.setString(5, attendance.getAccessResult());
            setNullableString(ps, 6, attendance.getDenialReason());
            ps.setInt(7, attendance.getAttendanceId());
        }) > 0;
    }

    public boolean recordCheckOut(int attendanceId, String checkOut) throws SQLException {
        Objects.requireNonNull(checkOut, "checkOut");
        String sql = "UPDATE attendance SET check_out = ? WHERE attendance_id = ?";
        return executeUpdate(sql, ps -> {
            ps.setString(1, checkOut);
            ps.setInt(2, attendanceId);
        }) > 0;
    }

    public boolean delete(int attendanceId) throws SQLException {
        String sql = "DELETE FROM attendance WHERE attendance_id = ?";
        return executeUpdate(sql, ps -> ps.setInt(1, attendanceId)) > 0;
    }

    private static Attendance mapRow(ResultSet rs) throws SQLException {
        return new Attendance(
                rs.getInt("attendance_id"),
                rs.getInt("member_id"),
                getNullableInt(rs, "membership_id"),
                rs.getString("check_in"),
                rs.getString("check_out"),
                rs.getString("access_result"),
                rs.getString("denial_reason")
        );
    }
}
