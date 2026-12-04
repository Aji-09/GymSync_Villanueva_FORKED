package com.group3.gymsync.service;

import com.group3.gymsync.config.DatabaseConnection;
import com.group3.gymsync.config.DatabaseInitializer;
import com.group3.gymsync.model.Admin;
import com.group3.gymsync.model.Attendance;
import com.group3.gymsync.model.Member;
import com.group3.gymsync.model.Membership;
import com.group3.gymsync.model.MembershipPlan;
import com.group3.gymsync.model.Payment;
import com.group3.gymsync.model.ReportData;
import com.group3.gymsync.util.PasswordUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ServiceLayerTest {

    @TempDir
    Path tempDir;

    private AuthenticationService authService;
    private MemberService memberService;
    private MembershipService membershipService;
    private PaymentService paymentService;
    private AttendanceService attendanceService;
    private ReportService reportService;

    @BeforeEach
    void setUp() throws SQLException {
        DatabaseConnection connection = new DatabaseConnection(tempDir.resolve("service-test.db"));
        DatabaseInitializer.initialize(connection);

        authService = new AuthenticationService(connection);
        memberService = new MemberService(connection);
        membershipService = new MembershipService(connection);
        paymentService = new PaymentService(connection);
        attendanceService = new AttendanceService(connection);
        reportService = new ReportService(connection);
    }

    @Test
    void authenticationServiceUpgradesSeedPasswordAndSupportsAccountManagement() throws SQLException {
        Optional<Admin> invalid = authService.login("admin", "wrong");
        assertTrue(invalid.isEmpty());

        Admin loggedIn = authService.login("admin", "adminpasswd123").orElseThrow();
        assertTrue(PasswordUtil.isHashed(loggedIn.getPasswordHash()));
        assertTrue(authService.login("admin", "adminpasswd123").isPresent());

        assertThrows(IllegalArgumentException.class,
                () -> authService.changePassword(loggedIn.getAdminId(), "wrong", "newPass123"));
        authService.changePassword(loggedIn.getAdminId(), "adminpasswd123", "newPass123");
        assertTrue(authService.login("admin", "adminpasswd123").isEmpty());
        assertTrue(authService.login("admin", "newPass123").isPresent());

        Admin staff = authService.createAdmin("frontdesk", "deskPass1");
        assertTrue(PasswordUtil.isHashed(staff.getPasswordHash()));
        assertTrue(authService.login("frontdesk", "deskPass1").isPresent());
        assertThrows(IllegalArgumentException.class, () -> authService.createAdmin("frontdesk", "other"));
    }

    @Test
    void memberServiceValidatesRegistersUpdatesAndTransitionsStatus() throws SQLException {
        Member m1 = memberService.registerMember("  Carla Reyes ", "0917-555-0101", "carla@example.com");
        assertTrue(m1.getMemberCode().startsWith("MEM-"));
        assertEquals("Carla Reyes", m1.getFullName());

        assertThrows(IllegalArgumentException.class,
                () -> memberService.registerMember("Other", null, "carla@example.com"));
        assertThrows(IllegalArgumentException.class,
                () -> memberService.registerMember("Invalid Email", null, "bad-email"));

        Member m2 = memberService.registerMember("Marco Diaz", null, "marco@example.com");
        assertThrows(IllegalArgumentException.class,
                () -> memberService.updateMember(m2.getMemberId(), "Marco Diaz", null, "carla@example.com"));

        Member updated = memberService.updateMember(m2.getMemberId(), "Marco D. Diaz", "+63 918 555 0102", null);
        assertEquals("Marco D. Diaz", updated.getFullName());
        assertNull(updated.getEmail());

        assertTrue(memberService.deactivateMember(m2.getMemberId()));
        assertEquals(1, memberService.getActiveMembers().size());
        assertEquals(1, memberService.searchMembers("Carla").size());
        assertTrue(memberService.activateMember(m2.getMemberId()));
        assertEquals(2, memberService.getActiveMembers().size());
    }

    @Test
    void membershipServiceManagesPlansEnrollmentsRenewalsAndExpiration() throws SQLException {
        MembershipPlan monthly = membershipService.createPlan("Monthly Pro", 30, 2000, "Full access");
        assertThrows(IllegalArgumentException.class,
                () -> membershipService.createPlan("Monthly Pro", 30, 2000, null));

        Member activeMember = memberService.registerMember("Elena Santos", null, null);
        Member inactiveMember = memberService.registerMember("Paused Member", null, null);
        memberService.deactivateMember(inactiveMember.getMemberId());

        assertThrows(IllegalArgumentException.class,
                () -> membershipService.assignMembership(inactiveMember.getMemberId(), monthly.getPlanId()));

        String today = LocalDate.now().toString();
        Membership membership = membershipService.assignMembership(
                activeMember.getMemberId(), monthly.getPlanId(), today, -300
        );
        assertEquals(1700, membership.getTotalFee());
        assertEquals(LocalDate.now().plusDays(30).toString(), membership.getEndDate());

        // Cannot assign a second active membership while one is active
        assertThrows(IllegalArgumentException.class,
                () -> membershipService.assignMembership(activeMember.getMemberId(), monthly.getPlanId()));

        Membership renewed = membershipService.renewMembership(membership.getMembershipId(), null, 0);
        assertEquals(2000, renewed.getTotalFee());
        assertEquals(LocalDate.now().plusDays(60).toString(), renewed.getEndDate());

        // Expired membership detection and refresh
        MembershipPlan daily = membershipService.createPlan("Daily", 1, 150, null);
        Membership oldMembership = membershipService.assignMembership(
                inactiveMember.getMemberId() == 0 ? 1 : activateAndGetId(inactiveMember.getMemberId()),
                daily.getPlanId(),
                LocalDate.now().minusDays(5).toString(),
                0
        );
        assertEquals(1, membershipService.refreshExpiredMemberships());
        assertEquals(Membership.STATUS_EXPIRED,
                membershipService.getMembershipById(oldMembership.getMembershipId()).orElseThrow().getStatus());
    }

    @Test
    void paymentServiceHandlesCashCardPendingVoidRefundAndBalance() throws SQLException {
        MembershipPlan plan = membershipService.createPlan("Quarterly", 90, 5000, null);
        Member member = memberService.registerMember("Liam Tan", null, null);
        Membership membership = membershipService.assignMembership(member.getMemberId(), plan.getPlanId());

        assertThrows(IllegalArgumentException.class,
                () -> paymentService.recordCashPayment(membership.getMembershipId(), 2000, 1500));

        Payment cash = paymentService.recordCashPayment(membership.getMembershipId(), 2000, 2500);
        assertEquals(500, cash.getChangeAmount());
        assertEquals(3000, paymentService.getRemainingBalanceForMembership(membership.getMembershipId()));

        Payment pending = paymentService.recordPendingPayment(
                membership.getMembershipId(), 1500, Payment.METHOD_CARD, LocalDate.now().toString()
        );
        assertEquals(3000, paymentService.getRemainingBalanceForMembership(membership.getMembershipId()));
        assertTrue(paymentService.markAsPaid(pending.getPaymentId()));
        assertEquals(1500, paymentService.getRemainingBalanceForMembership(membership.getMembershipId()));

        Payment card = paymentService.recordCardPayment(membership.getMembershipId(), 1500);
        assertNull(card.getAmountReceived());
        assertEquals(5000, paymentService.getTotalPaidForMembership(membership.getMembershipId()));
        assertEquals(0, paymentService.getRemainingBalanceForMembership(membership.getMembershipId()));

        assertTrue(paymentService.refundPayment(card.getPaymentId()));
        assertEquals(3500, paymentService.getTotalPaidForMembership(membership.getMembershipId()));
        assertTrue(paymentService.voidPayment(cash.getPaymentId()));
        assertEquals(1500, paymentService.getTotalPaidForMembership(membership.getMembershipId()));
    }

    @Test
    void attendanceAndReportServicesTrackAccessAndComputeMetrics() throws SQLException {
        MembershipPlan monthly = membershipService.createPlan("Monthly", 30, 1500, null);
        MembershipPlan daily = membershipService.createPlan("Day Pass", 1, 200, null);

        Member activeMember = memberService.registerMember("Nina Cruz", null, null);
        Member expiredMember = memberService.registerMember("Omar Vega", null, null);
        Member noPlanMember = memberService.registerMember("Paul Lim", null, null);
        Member inactiveMember = memberService.registerMember("Quinn Reyes", null, null);
        memberService.deactivateMember(inactiveMember.getMemberId());

        Membership activeSub = membershipService.assignMembership(activeMember.getMemberId(), monthly.getPlanId());
        membershipService.assignMembership(
                expiredMember.getMemberId(), daily.getPlanId(), LocalDate.now().minusDays(3).toString(), 0
        );

        Attendance granted = attendanceService.checkInByMemberCode(activeMember.getMemberCode());
        assertEquals(Attendance.ACCESS_GRANTED, granted.getAccessResult());
        assertNull(granted.getDenialReason());
        assertThrows(IllegalArgumentException.class,
                () -> attendanceService.checkInByMemberId(activeMember.getMemberId()));

        Attendance checkedOut = attendanceService.checkOutMember(activeMember.getMemberId());
        assertNotNull(checkedOut.getCheckOut());

        Attendance deniedExpired = attendanceService.checkInByMemberId(expiredMember.getMemberId());
        assertEquals(Attendance.ACCESS_DENIED, deniedExpired.getAccessResult());
        assertTrue(deniedExpired.getDenialReason().contains("Expired"));

        Attendance deniedNoPlan = attendanceService.checkInByMemberId(noPlanMember.getMemberId());
        assertEquals(Attendance.ACCESS_DENIED, deniedNoPlan.getAccessResult());
        assertEquals("No active membership found.", deniedNoPlan.getDenialReason());

        paymentService.recordCardPayment(activeSub.getMembershipId(), 1000);

        ReportData report = reportService.generateReport(LocalDate.now().toString());
        assertEquals(4, report.getTotalMembers());
        assertEquals(3, report.getActiveMembers());
        assertEquals(1, report.getActiveMemberships());
        assertEquals(1, report.getExpiredMemberships());
        assertEquals(1, report.getDailyAttendance());
        assertEquals(BigDecimal.valueOf(1000), report.getTotalPayments());
        assertTrue(reportService.generateSummaryText(LocalDate.now().toString()).contains("Total Members: 4"));
        assertTrue(reportService.generateDetailedReportText(LocalDate.now().toString()).contains("GymSync"));
    }

    private int activateAndGetId(int memberId) throws SQLException {
        memberService.activateMember(memberId);
        return memberId;
    }
}
