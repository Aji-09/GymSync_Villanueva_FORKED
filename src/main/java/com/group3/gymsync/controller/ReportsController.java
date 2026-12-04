package com.group3.gymsync.controller;

import com.group3.gymsync.config.AppContext;
import com.group3.gymsync.model.Attendance;
import com.group3.gymsync.model.Payment;
import com.group3.gymsync.model.ReportData;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.Region;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

/**
 * FXML-ready controller for administrative summary and date-range reports.
 */
public class ReportsController extends BaseController {
    private ReportData currentReport;

    // Legacy controls
    @FXML
    private DatePicker reportDatePicker;
    @FXML
    private DatePicker startDatePicker;
    @FXML
    private DatePicker endDatePicker;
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
    private TextArea reportDetailsArea;
    @FXML
    private Label feedbackLabel;

    // Reports.fxml controls
    @FXML
    private Region barWed;
    @FXML
    private Region barThu1;
    @FXML
    private Region barFri;
    @FXML
    private Region barSat;
    @FXML
    private Region barSun;
    @FXML
    private Region barMon;
    @FXML
    private Region barTue;
    @FXML
    private Label revBlock1Label;
    @FXML
    private Region revBlock1;
    @FXML
    private Label revBlock2Label;
    @FXML
    private Region revBlock2;
    @FXML
    private Label revBlock3Label;
    @FXML
    private Region revBlock3;
    @FXML
    private Label reportsPeriodLabel;
    @FXML
    private Label barDay1;
    @FXML
    private Label barDay2;
    @FXML
    private Label barDay3;
    @FXML
    private Label barDay4;
    @FXML
    private Label barDay5;
    @FXML
    private Label barDay6;
    @FXML
    private Label barDay7;
    @FXML
    private Label weeklyVisitsLabel;
    @FXML
    private Label avgDailyVisitsLabel;
    @FXML
    private Label paidRevenueLabel;
    @FXML
    private Label pendingTodayLabel;

    public ReportsController(AppContext appContext) {
        super(appContext);
    }

    @FXML
    public void initialize() {
        populateTopBarContext();
        if (reportDatePicker != null) {
            reportDatePicker.setValue(LocalDate.now());
        }
        handleRefresh();
    }

    public ReportData getCurrentReport() {
        return currentReport;
    }

    public ReportData loadDailyReport(String isoDate) throws SQLException {
        ReportData report = appContext.getReportService().generateReport(isoDate);
        applyReport(report);
        refreshAnalyticsCards();
        return report;
    }

    public ReportData loadRangeReport(String startDate, String endDate) throws SQLException {
        ReportData report = appContext.getReportService().generateReportForDateRange(startDate, endDate);
        applyReport(report);
        refreshAnalyticsCards();
        return report;
    }

    @FXML
    public void handleGenerateDailyReport() {
        try {
            String targetDate = reportDatePicker != null && reportDatePicker.getValue() != null
                    ? reportDatePicker.getValue().toString()
                    : LocalDate.now().toString();
            loadDailyReport(targetDate);
            showInfo(feedbackLabel, "Generated report for " + targetDate + ".");
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleGenerateRangeReport() {
        try {
            if (startDatePicker == null || startDatePicker.getValue() == null
                    || endDatePicker == null || endDatePicker.getValue() == null) {
                throw new IllegalArgumentException("Both start and end dates are required.");
            }
            String start = startDatePicker.getValue().toString();
            String end = endDatePicker.getValue().toString();
            loadRangeReport(start, end);
            showInfo(feedbackLabel, "Generated report for " + start + " to " + end + ".");
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleGenerateAttendanceReport() {
        try {
            LocalDate today = LocalDate.now();
            LocalDate weekAgo = today.minusDays(6);
            ReportData rangeReport = appContext.getReportService()
                    .generateReportForDateRange(weekAgo.toString(), today.toString());
            List<Attendance> allAttendance = appContext.getAttendanceService().getAllAttendance();
            long grantedToday = allAttendance.stream()
                    .filter(a -> a.getCheckIn() != null && a.getCheckIn().startsWith(today.toString()))
                    .filter(a -> Attendance.ACCESS_GRANTED.equals(a.getAccessResult()))
                    .count();
            long deniedToday = allAttendance.stream()
                    .filter(a -> a.getCheckIn() != null && a.getCheckIn().startsWith(today.toString()))
                    .filter(a -> Attendance.ACCESS_DENIED.equals(a.getAccessResult()))
                    .count();

            String reportText = "=== Attendance Report (" + weekAgo + " to " + today + ") ===\n"
                    + "Total Members        : " + rangeReport.getTotalMembers() + "\n"
                    + "Active Memberships   : " + rangeReport.getActiveMemberships() + "\n"
                    + "7-Day Granted Visits : " + rangeReport.getDailyAttendance() + "\n"
                    + "Today Granted        : " + grantedToday + "\n"
                    + "Today Denied         : " + deniedToday + "\n"
                    + "Total Records Logged : " + allAttendance.size();
            showReportDialog("Attendance Report", "GymSync Attendance Summary", reportText);
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Report Error", "Failed to generate attendance report", e.getMessage());
        }
    }

    @FXML
    public void handleGeneratePaymentReport() {
        try {
            LocalDate today = LocalDate.now();
            ReportData report = appContext.getReportService().generateReport(today.toString());
            List<Payment> allPayments = appContext.getPaymentService().getAllPayments();
            long pendingTotal = allPayments.stream()
                    .filter(p -> Payment.STATUS_PENDING.equals(p.getStatus()))
                    .mapToInt(Payment::getAmount)
                    .sum();
            long refundedOrVoided = allPayments.stream()
                    .filter(p -> Payment.STATUS_REFUNDED.equals(p.getStatus())
                            || Payment.STATUS_VOIDED.equals(p.getStatus()))
                    .mapToInt(Payment::getAmount)
                    .sum();

            String reportText = report.getReportDetails() + "\n"
                    + "Pending Payments     : ₱" + pendingTotal + "\n"
                    + "Refunded / Voided    : ₱" + refundedOrVoided + "\n"
                    + "Total Transactions   : " + allPayments.size();
            showReportDialog("Payment Report", "GymSync Revenue & Payment Summary", reportText);
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Report Error", "Failed to generate payment report", e.getMessage());
        }
    }

    @FXML
    public void handleRefresh() {
        populateTopBarContext();
        handleGenerateDailyReport();
    }

    private void applyReport(ReportData report) {
        this.currentReport = report;
        setLabel(totalMembersLabel, String.valueOf(report.getTotalMembers()));
        setLabel(activeMembershipsLabel, String.valueOf(report.getActiveMemberships()));
        setLabel(expiredMembershipsLabel, String.valueOf(report.getExpiredMemberships()));
        setLabel(dailyAttendanceLabel, String.valueOf(report.getDailyAttendance()));
        setLabel(totalPaymentsLabel, report.getTotalPayments().toPlainString());
        setLabel(outstandingBalanceLabel, report.getOutstandingBalance().toPlainString());
        if (reportDetailsArea != null) {
            reportDetailsArea.setText(report.getReportDetails());
        }
    }

    private void refreshAnalyticsCards() throws SQLException {
        if (weeklyVisitsLabel == null) {
            return;
        }
        LocalDate today = LocalDate.now();
        setLabel(reportsPeriodLabel, "Live records  ·  "
                + today.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)));

        List<Attendance> allAttendance = appContext.getAttendanceService().getAllAttendance();
        Region[] bars = {barWed, barThu1, barFri, barSat, barSun, barMon, barTue};
        Label[] dayLabels = {barDay1, barDay2, barDay3, barDay4, barDay5, barDay6, barDay7};
        int[] dailyCounts = new int[7];
        int maxCount = 1;
        int weeklySum = 0;

        for (int i = 0; i < 7; i++) {
            LocalDate day = today.minusDays(6 - i);
            String dayPrefix = day.toString();
            int count = (int) allAttendance.stream()
                    .filter(a -> Attendance.ACCESS_GRANTED.equals(a.getAccessResult()))
                    .filter(a -> a.getCheckIn() != null && a.getCheckIn().startsWith(dayPrefix))
                    .count();
            dailyCounts[i] = count;
            weeklySum += count;
            if (count > maxCount) {
                maxCount = count;
            }
            setLabel(dayLabels[i], day.getDayOfWeek().getDisplayName(TextStyle.NARROW, Locale.ENGLISH));
        }

        for (int i = 0; i < bars.length; i++) {
            if (bars[i] != null) {
                double height = dailyCounts[i] == 0 ? 18 : 24 + (dailyCounts[i] * 84.0 / maxCount);
                bars[i].setPrefHeight(height);
            }
        }

        setLabel(weeklyVisitsLabel, String.valueOf(weeklySum));
        setLabel(avgDailyVisitsLabel, String.valueOf(Math.round(weeklySum / 7.0)));

        List<Payment> allPayments = appContext.getPaymentService().getAllPayments();
        long p1 = 0;
        long p2 = 0;
        long p3 = 0;
        long totalPaid = 0;
        long pendingTotal = 0;
        String monthPrefix = today.toString().substring(0, 7);

        for (Payment p : allPayments) {
            if (Payment.STATUS_PENDING.equals(p.getStatus())) {
                pendingTotal += p.getAmount();
            } else if (Payment.STATUS_PAID.equals(p.getStatus())) {
                totalPaid += p.getAmount();
                if (p.getPaymentDate() != null && p.getPaymentDate().startsWith(monthPrefix)) {
                    try {
                        int day = LocalDate.parse(p.getPaymentDate()).getDayOfMonth();
                        if (day <= 10) {
                            p1 += p.getAmount();
                        } else if (day <= 20) {
                            p2 += p.getAmount();
                        } else {
                            p3 += p.getAmount();
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
        }

        long maxRev = Math.max(1L, Math.max(p1, Math.max(p2, p3)));
        setRevenueBlock(revBlock1Label, revBlock1, p1, maxRev);
        setRevenueBlock(revBlock2Label, revBlock2, p2, maxRev);
        setRevenueBlock(revBlock3Label, revBlock3, p3, maxRev);
        setLabel(paidRevenueLabel, "₱" + totalPaid);
        setLabel(pendingTodayLabel, "₱" + pendingTotal);
    }

    private static void setRevenueBlock(Label label, Region block, long amount, long maxRev) {
        setLabel(label, "₱" + amount);
        if (block != null) {
            double height = amount == 0 ? 22 : 30 + (amount * 68.0 / maxRev);
            block.setPrefHeight(height);
        }
    }

    private static void showReportDialog(String title, String header, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(header);
        TextArea area = new TextArea(content);
        area.setEditable(false);
        area.setWrapText(true);
        area.setPrefWidth(460);
        area.setPrefHeight(240);
        alert.getDialogPane().setContent(area);
        alert.showAndWait();
    }
}
