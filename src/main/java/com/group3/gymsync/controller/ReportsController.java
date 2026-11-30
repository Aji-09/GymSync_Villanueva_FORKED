package com.group3.gymsync.controller;

import com.group3.gymsync.config.AppContext;
import com.group3.gymsync.model.ReportData;
import javafx.fxml.FXML;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;

import java.sql.SQLException;
import java.time.LocalDate;

/**
 * FXML-ready controller for administrative summary and date-range reports.
 */
public class ReportsController extends BaseController {
    private ReportData currentReport;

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

    public ReportsController(AppContext appContext) {
        super(appContext);
    }

    @FXML
    public void initialize() {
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
        return report;
    }

    public ReportData loadRangeReport(String startDate, String endDate) throws SQLException {
        ReportData report = appContext.getReportService().generateReportForDateRange(startDate, endDate);
        applyReport(report);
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
    public void handleRefresh() {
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
}
