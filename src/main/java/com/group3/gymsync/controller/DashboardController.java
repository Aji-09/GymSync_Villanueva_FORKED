package com.group3.gymsync.controller;

import com.group3.gymsync.config.AppContext;
import com.group3.gymsync.model.Admin;
import com.group3.gymsync.model.ReportData;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

import java.sql.SQLException;

/**
 * FXML-ready controller for the main dashboard overview and navigation shell.
 */
public class DashboardController extends BaseController {
    @FXML
    private Label welcomeLabel;
    @FXML
    private Label totalMembersLabel;
    @FXML
    private Label activeMembershipsLabel;
    @FXML
    private Label expiredMembershipsLabel;
    @FXML
    private Label dailyAttendanceLabel;
    @FXML
    private Label totalPaymentsLabel;
    @FXML
    private Label outstandingBalanceLabel;
    @FXML
    private Label statusLabel;
    @FXML
    private StackPane contentPane;

    public DashboardController(AppContext appContext) {
        super(appContext);
    }

    @FXML
    public void initialize() {
        Admin currentAdmin = appContext.getCurrentAdmin();
        setLabel(welcomeLabel, currentAdmin != null
                ? "Welcome, " + currentAdmin.getUsername()
                : "Welcome");
        handleRefresh();
    }

    public ReportData refreshDashboardStats() throws SQLException {
        appContext.getMembershipService().refreshExpiredMemberships();
        ReportData report = appContext.getReportService().generateReport();

        setLabel(totalMembersLabel, String.valueOf(report.getTotalMembers()));
        setLabel(activeMembershipsLabel, String.valueOf(report.getActiveMemberships()));
        setLabel(expiredMembershipsLabel, String.valueOf(report.getExpiredMemberships()));
        setLabel(dailyAttendanceLabel, String.valueOf(report.getDailyAttendance()));
        setLabel(totalPaymentsLabel, report.getTotalPayments().toPlainString());
        setLabel(outstandingBalanceLabel, report.getOutstandingBalance().toPlainString());
        return report;
    }

    public StackPane getContentPane() {
        return contentPane;
    }

    @FXML
    public void handleRefresh() {
        try {
            refreshDashboardStats();
            showInfo(statusLabel, "Dashboard updated.");
        } catch (SQLException e) {
            showError(statusLabel, e);
        }
    }

    @FXML
    public void handleShowDashboard() {
        navigate(ViewRoute.DASHBOARD);
    }

    @FXML
    public void handleShowMembers() {
        navigate(ViewRoute.MEMBERS);
    }

    @FXML
    public void handleShowMemberships() {
        navigate(ViewRoute.MEMBERSHIPS);
    }

    @FXML
    public void handleShowPayments() {
        navigate(ViewRoute.PAYMENTS);
    }

    @FXML
    public void handleShowAttendance() {
        navigate(ViewRoute.ATTENDANCE);
    }

    @FXML
    public void handleShowReports() {
        navigate(ViewRoute.REPORTS);
    }

    @FXML
    public void handleLogout() {
        appContext.clearSession();
        navigate(ViewRoute.LOGIN);
    }
}
