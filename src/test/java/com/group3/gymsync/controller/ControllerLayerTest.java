package com.group3.gymsync.controller;

import com.group3.gymsync.config.AppContext;
import com.group3.gymsync.config.DatabaseConnection;
import com.group3.gymsync.model.Admin;
import com.group3.gymsync.model.Attendance;
import com.group3.gymsync.model.Member;
import com.group3.gymsync.model.Membership;
import com.group3.gymsync.model.MembershipPlan;
import com.group3.gymsync.model.Payment;
import com.group3.gymsync.model.ReportData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ControllerLayerTest {

    @TempDir
    Path tempDir;

    private AppContext appContext;

    @BeforeEach
    void setUp() throws SQLException {
        DatabaseConnection connection = new DatabaseConnection(tempDir.resolve("controller-test.db"));
        appContext = AppContext.initialize(connection);
    }

    @Test
    void loginAndDashboardControllersManageSessionStatsAndNavigation() throws SQLException {
        List<ViewRoute> navigatedRoutes = new ArrayList<>();
        LoginController loginController = new LoginController(appContext);
        loginController.initialize();
        loginController.setNavigator(navigatedRoutes::add);

        assertTrue(loginController.authenticate("admin", "wrong").isEmpty());
        assertNull(appContext.getCurrentAdmin());

        Optional<Admin> admin = loginController.authenticate("admin", "adminpasswd123");
        assertTrue(admin.isPresent());
        assertNotNull(appContext.getCurrentAdmin());
        assertEquals("admin", appContext.getCurrentAdmin().getUsername());

        DashboardController dashboardController = new DashboardController(appContext);
        dashboardController.setNavigator(navigatedRoutes::add);
        dashboardController.initialize();

        dashboardController.handleShowMembers();
        dashboardController.handleShowMemberships();
        dashboardController.handleShowPayments();
        dashboardController.handleShowAttendance();
        dashboardController.handleShowReports();
        dashboardController.handleLogout();

        assertNull(appContext.getCurrentAdmin());
        assertEquals(List.of(
                ViewRoute.MEMBERS,
                ViewRoute.MEMBERSHIPS,
                ViewRoute.PAYMENTS,
                ViewRoute.ATTENDANCE,
                ViewRoute.REPORTS,
                ViewRoute.LOGIN
        ), navigatedRoutes);
    }

    @Test
    void memberAndMembershipControllersKeepObservableListsSynchronized() throws SQLException {
        MemberController memberController = new MemberController(appContext);
        memberController.initialize();
        assertTrue(memberController.getMembers().isEmpty());

        Member alice = memberController.registerMember("Alice Cruz", "09171234567", "alice@example.com");
        assertEquals(1, memberController.getMembers().size());
        assertEquals(1, memberController.searchMembers("Alice").size());
        assertEquals(0, memberController.searchMembers("Nobody").size());
        assertEquals(1, memberController.loadMembers().size());

        memberController.updateMember(alice.getMemberId(), "Alice M. Cruz", null, "alice@example.com");
        assertEquals("Alice M. Cruz", memberController.getMembers().getFirst().getFullName());

        MembershipController membershipController = new MembershipController(appContext);
        membershipController.initialize();
        MembershipPlan plan = membershipController.createPlan("Monthly", 30, 1500, "Standard");
        assertEquals(1, membershipController.getPlans().size());
        assertEquals(1, membershipController.getActiveMembers().size());

        Membership msh = membershipController.assignMembership(
                alice.getMemberId(), plan.getPlanId(), LocalDate.now().toString(), 0
        );
        assertEquals(1, membershipController.getMemberships().size());

        Membership renewed = membershipController.renewMembership(msh.getMembershipId(), null, 100);
        assertEquals(1600, renewed.getTotalFee());

        assertTrue(membershipController.suspendMembership(msh.getMembershipId()));
        assertEquals(Membership.STATUS_SUSPENDED, membershipController.getMemberships().getFirst().getStatus());
        assertTrue(membershipController.cancelMembership(msh.getMembershipId()));
        assertEquals(Membership.STATUS_CANCELLED, membershipController.getMemberships().getFirst().getStatus());

        assertTrue(memberController.setMemberStatus(alice.getMemberId(), Member.STATUS_INACTIVE));
        assertEquals(Member.STATUS_INACTIVE, memberController.getMembers().getFirst().getStatus());
    }

    @Test
    void memberControllerNavigationAndLogoutActionsRouteCorrectly() throws SQLException {
        List<ViewRoute> navigatedRoutes = new ArrayList<>();
        LoginController loginController = new LoginController(appContext);
        assertTrue(loginController.authenticate("admin", "adminpasswd123").isPresent());

        MemberController memberController = new MemberController(appContext);
        memberController.setNavigator(navigatedRoutes::add);
        memberController.initialize();

        memberController.handleNavDashboard();
        memberController.handleNavMembers();
        memberController.handleNavMemberships();
        memberController.handleNavPayments();
        memberController.handleNavAttendance();
        memberController.handleNavReports();
        memberController.handleNavRecordList();
        memberController.handleQuickCheckIn();
        memberController.handleMainMenu();
        memberController.handleCancel();
        memberController.handleLogout();

        assertNull(appContext.getCurrentAdmin());
        assertEquals(List.of(
                ViewRoute.DASHBOARD,
                ViewRoute.MEMBERS,
                ViewRoute.MEMBERSHIPS,
                ViewRoute.PAYMENTS,
                ViewRoute.ATTENDANCE,
                ViewRoute.REPORTS,
                ViewRoute.MEMBERS,
                ViewRoute.ATTENDANCE,
                ViewRoute.DASHBOARD,
                ViewRoute.MEMBERS,
                ViewRoute.LOGIN
        ), navigatedRoutes);
    }

    @Test
    void paymentAttendanceAndReportsControllersWorkEndToEnd() throws SQLException {
        MemberController memberController = new MemberController(appContext);
        MembershipController membershipController = new MembershipController(appContext);
        PaymentController paymentController = new PaymentController(appContext);
        AttendanceController attendanceController = new AttendanceController(appContext);
        ReportsController reportsController = new ReportsController(appContext);

        paymentController.initialize();
        attendanceController.initialize();
        reportsController.initialize();

        Member member = memberController.registerMember("Ben Tan", null, null);
        MembershipPlan plan = membershipController.createPlan("Monthly", 30, 2000, null);
        Membership membership = membershipController.assignMembership(
                member.getMemberId(), plan.getPlanId(), LocalDate.now().toString(), 0
        );

        String today = LocalDate.now().toString();
        Payment cash = paymentController.recordPayment(
                membership.getMembershipId(), 1200, Payment.METHOD_CASH, 1500, today
        );
        assertEquals(300, cash.getChangeAmount());
        assertEquals(800, paymentController.getRemainingBalance(membership.getMembershipId()));
        assertEquals(1, paymentController.getPayments().size());

        Payment pending = paymentController.recordPendingPayment(
                membership.getMembershipId(), 800, Payment.METHOD_CARD, today
        );
        assertTrue(paymentController.markAsPaid(pending.getPaymentId()));
        assertEquals(0, paymentController.getRemainingBalance(membership.getMembershipId()));
        assertEquals(2, paymentController.filterByDateRange(today, today).size());

        Attendance checkIn = attendanceController.checkInByMemberCode(member.getMemberCode());
        assertEquals(Attendance.ACCESS_GRANTED, checkIn.getAccessResult());
        assertEquals(1, attendanceController.getAttendanceRecords().size());

        Attendance checkOut = attendanceController.checkOutAttendance(checkIn.getAttendanceId());
        assertNotNull(checkOut.getCheckOut());
        assertEquals(1, attendanceController.loadAttendanceForDate(today).size());

        ReportData report = reportsController.loadDailyReport(today);
        assertEquals(1, report.getTotalMembers());
        assertEquals(1, report.getActiveMemberships());
        assertEquals(1, report.getDailyAttendance());
        assertEquals(BigDecimal.valueOf(2000), report.getTotalPayments());
        assertEquals(BigDecimal.ZERO, report.getOutstandingBalance());
        assertSame(report, reportsController.getCurrentReport());
    }
}
