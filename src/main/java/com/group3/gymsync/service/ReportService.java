package com.group3.gymsync.service;

import com.group3.gymsync.config.DatabaseConnection;
import com.group3.gymsync.dao.AttendanceDAO;
import com.group3.gymsync.dao.MemberDAO;
import com.group3.gymsync.dao.MembershipDAO;
import com.group3.gymsync.dao.PaymentDAO;
import com.group3.gymsync.model.Attendance;
import com.group3.gymsync.model.Member;
import com.group3.gymsync.model.Membership;
import com.group3.gymsync.model.Payment;
import com.group3.gymsync.model.ReportData;
import com.group3.gymsync.util.InputValidator;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Service aggregating member, membership, attendance, and payment statistics into {@link ReportData}.
 */
public class ReportService {
    private final MemberDAO memberDAO;
    private final MembershipDAO membershipDAO;
    private final AttendanceDAO attendanceDAO;
    private final PaymentDAO paymentDAO;

    public ReportService() {
        this(new DatabaseConnection());
    }

    public ReportService(DatabaseConnection databaseConnection) {
        this(
                new MemberDAO(databaseConnection),
                new MembershipDAO(databaseConnection),
                new AttendanceDAO(databaseConnection),
                new PaymentDAO(databaseConnection)
        );
    }

    public ReportService(MemberDAO memberDAO, MembershipDAO membershipDAO,
                         AttendanceDAO attendanceDAO, PaymentDAO paymentDAO) {
        this.memberDAO = Objects.requireNonNull(memberDAO, "memberDAO");
        this.membershipDAO = Objects.requireNonNull(membershipDAO, "membershipDAO");
        this.attendanceDAO = Objects.requireNonNull(attendanceDAO, "attendanceDAO");
        this.paymentDAO = Objects.requireNonNull(paymentDAO, "paymentDAO");
    }

    public ReportData generateReport() throws SQLException {
        return generateReport(LocalDate.now().toString());
    }

    public ReportData generateReport(String isoDate) throws SQLException {
        String targetDate = InputValidator.parseIsoDate(isoDate, "Report date").toString();

        List<Member> members = memberDAO.findAll();
        List<Membership> memberships = membershipDAO.findAll();
        List<Attendance> dailyAttendances = attendanceDAO.findByDate(targetDate);
        List<Payment> payments = paymentDAO.findAll();

        ReportData report = new ReportData();
        report.calculateStatistics(members, memberships, dailyAttendances, payments);
        return report;
    }

    public ReportData generateReportForDateRange(String startDate, String endDate) throws SQLException {
        InputValidator.validateDateRange(startDate, endDate);
        String start = startDate.trim();
        String end = endDate.trim();

        List<Member> members = memberDAO.findAll();
        List<Membership> memberships = membershipDAO.findAll();
        List<Payment> payments = paymentDAO.findByPaymentDateRange(start, end);
        List<Attendance> attendancesInRange = attendanceDAO.findAll().stream()
                .filter(attendance -> isWithinDateRange(attendance.getCheckIn(), start, end))
                .toList();

        ReportData report = new ReportData();
        report.calculateStatistics(members, memberships, attendancesInRange, payments);
        return report;
    }

    public String generateSummaryText(String isoDate) throws SQLException {
        return generateReport(isoDate).generateSummary();
    }

    public String generateDetailedReportText(String isoDate) throws SQLException {
        return generateReport(isoDate).getReportDetails();
    }

    private static boolean isWithinDateRange(String timestamp, String startDate, String endDate) {
        if (timestamp == null || timestamp.length() < 10) {
            return false;
        }
        String datePart = timestamp.substring(0, 10);
        return datePart.compareTo(startDate) >= 0 && datePart.compareTo(endDate) <= 0;
    }
}
