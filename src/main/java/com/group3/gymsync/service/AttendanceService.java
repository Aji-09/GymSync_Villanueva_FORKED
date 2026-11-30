package com.group3.gymsync.service;

import com.group3.gymsync.config.DatabaseConnection;
import com.group3.gymsync.dao.AttendanceDAO;
import com.group3.gymsync.dao.MemberDAO;
import com.group3.gymsync.dao.MembershipDAO;
import com.group3.gymsync.model.Attendance;
import com.group3.gymsync.model.Member;
import com.group3.gymsync.model.Membership;
import com.group3.gymsync.util.InputValidator;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Service handling member check-in validation, access logging, and check-out tracking.
 */
public class AttendanceService {
    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final AttendanceDAO attendanceDAO;
    private final MemberDAO memberDAO;
    private final MembershipDAO membershipDAO;

    public AttendanceService() {
        this(new DatabaseConnection());
    }

    public AttendanceService(DatabaseConnection databaseConnection) {
        this(
                new AttendanceDAO(databaseConnection),
                new MemberDAO(databaseConnection),
                new MembershipDAO(databaseConnection)
        );
    }

    public AttendanceService(AttendanceDAO attendanceDAO, MemberDAO memberDAO, MembershipDAO membershipDAO) {
        this.attendanceDAO = Objects.requireNonNull(attendanceDAO, "attendanceDAO");
        this.memberDAO = Objects.requireNonNull(memberDAO, "memberDAO");
        this.membershipDAO = Objects.requireNonNull(membershipDAO, "membershipDAO");
    }

    public Attendance checkInByMemberCode(String memberCode) throws SQLException {
        String normalizedCode = InputValidator.requireNonBlank(memberCode, "Member code");
        Member member = memberDAO.findByMemberCode(normalizedCode)
                .orElseThrow(() -> new IllegalArgumentException("Member not found for code: " + normalizedCode));
        return checkInByMemberId(member.getMemberId());
    }

    public Attendance checkInByMemberId(int memberId) throws SQLException {
        Member member = memberDAO.findById(memberId)
                .orElseThrow(() -> new IllegalArgumentException("Member not found."));

        if (attendanceDAO.findOpenCheckInByMemberId(memberId).isPresent()) {
            throw new IllegalArgumentException("Member is already checked in.");
        }

        Attendance attendance = new Attendance();
        attendance.setMemberId(memberId);
        attendance.setCheckIn(LocalDateTime.now().format(TIMESTAMP_FORMAT));

        if (!Member.STATUS_ACTIVE.equals(member.getStatus())) {
            attendance.setMembershipId(null);
            attendance.setAccessResult(Attendance.ACCESS_DENIED);
            attendance.setDenialReason("Member account is " + member.getStatus() + ".");
            return attendanceDAO.create(attendance);
        }

        Membership membership = resolveLatestMembership(memberId);
        String previousStatus = membership != null ? membership.getStatus() : null;
        attendance.evaluateMembership(membership);

        if (membership != null && !Objects.equals(previousStatus, membership.getStatus())) {
            membershipDAO.updateStatus(membership.getMembershipId(), membership.getStatus());
        }

        return attendanceDAO.create(attendance);
    }

    public Attendance checkOutMember(int memberId) throws SQLException {
        Attendance openAttendance = attendanceDAO.findOpenCheckInByMemberId(memberId)
                .orElseThrow(() -> new IllegalArgumentException("No open check-in found for member."));

        openAttendance.recordCheckOut();
        attendanceDAO.recordCheckOut(openAttendance.getAttendanceId(), openAttendance.getCheckOut());
        return openAttendance;
    }

    public Attendance checkOutAttendance(int attendanceId) throws SQLException {
        Attendance attendance = attendanceDAO.findById(attendanceId)
                .orElseThrow(() -> new IllegalArgumentException("Attendance record not found."));

        if (!Attendance.ACCESS_GRANTED.equals(attendance.getAccessResult())) {
            throw new IllegalArgumentException("Denied attendance records cannot be checked out.");
        }
        if (attendance.getCheckOut() != null && !attendance.getCheckOut().isBlank()) {
            throw new IllegalArgumentException("Attendance record is already checked out.");
        }

        attendance.recordCheckOut();
        attendanceDAO.recordCheckOut(attendanceId, attendance.getCheckOut());
        return attendance;
    }

    public Optional<Attendance> getOpenCheckInForMember(int memberId) throws SQLException {
        return attendanceDAO.findOpenCheckInByMemberId(memberId);
    }

    public List<Attendance> getAttendanceByMember(int memberId) throws SQLException {
        return attendanceDAO.findByMemberId(memberId);
    }

    public List<Attendance> getAttendanceByDate(String isoDate) throws SQLException {
        String normalizedDate = InputValidator.parseIsoDate(isoDate, "Date").toString();
        return attendanceDAO.findByDate(normalizedDate);
    }

    public List<Attendance> getAllAttendance() throws SQLException {
        return attendanceDAO.findAll();
    }

    private Membership resolveLatestMembership(int memberId) throws SQLException {
        Optional<Membership> active = membershipDAO.findActiveByMemberId(memberId);
        if (active.isPresent()) {
            return active.get();
        }
        List<Membership> history = membershipDAO.findByMemberId(memberId);
        return history.isEmpty() ? null : history.getFirst();
    }
}
