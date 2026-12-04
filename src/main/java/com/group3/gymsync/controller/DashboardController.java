package com.group3.gymsync.controller;

import com.group3.gymsync.config.AppContext;
import com.group3.gymsync.model.Attendance;
import com.group3.gymsync.model.Member;
import com.group3.gymsync.model.Membership;
import com.group3.gymsync.model.MembershipPlan;
import com.group3.gymsync.model.ReportData;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * FXML-ready controller for the main dashboard overview and navigation shell.
 */
public class DashboardController extends BaseController {
    private static final DateTimeFormatter SHORT_DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH);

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

    @FXML
    private Label checkInsWeekSubLabel;
    @FXML
    private Label dashBarVal1;
    @FXML
    private Label dashBarVal2;
    @FXML
    private Label dashBarVal3;
    @FXML
    private Label dashBarVal4;
    @FXML
    private Label dashBarVal5;
    @FXML
    private Label dashBarVal6;
    @FXML
    private Label dashBarVal7;
    @FXML
    private Region dashBar1;
    @FXML
    private Region dashBar2;
    @FXML
    private Region dashBar3;
    @FXML
    private Region dashBar4;
    @FXML
    private Region dashBar5;
    @FXML
    private Region dashBar6;
    @FXML
    private Region dashBar7;
    @FXML
    private Label dashBarDay1;
    @FXML
    private Label dashBarDay2;
    @FXML
    private Label dashBarDay3;
    @FXML
    private Label dashBarDay4;
    @FXML
    private Label dashBarDay5;
    @FXML
    private Label dashBarDay6;
    @FXML
    private Label dashBarDay7;

    @FXML
    private VBox expiringListBox;
    @FXML
    private GridPane onFloorGrid;

    public DashboardController(AppContext appContext) {
        super(appContext);
    }

    @FXML
    public void initialize() {
        populateTopBarContext();
        handleRefresh();
    }

    public ReportData refreshDashboardStats() throws SQLException {
        appContext.getMembershipService().refreshExpiredMemberships();
        ReportData report = appContext.getReportService().generateReport();

        setLabel(totalMembersLabel, String.valueOf(report.getTotalMembers()));
        setLabel(activeMembershipsLabel, String.valueOf(report.getActiveMemberships()));
        setLabel(expiredMembershipsLabel, String.valueOf(report.getExpiredMemberships()));
        setLabel(dailyAttendanceLabel, String.valueOf(report.getDailyAttendance()));
        setLabel(totalPaymentsLabel, "₱" + report.getTotalPayments().toPlainString());
        setLabel(outstandingBalanceLabel, "₱" + report.getOutstandingBalance().toPlainString());

        populateDashboardWidgets();
        return report;
    }

    private void populateDashboardWidgets() throws SQLException {
        if (checkInsWeekSubLabel == null && expiringListBox == null && onFloorGrid == null) {
            return;
        }

        List<Member> members = appContext.getMemberService().getAllMembers();
        List<MembershipPlan> plans = appContext.getMembershipService().getAllPlans();
        List<Membership> memberships = appContext.getMembershipService().getAllMemberships();
        List<Attendance> allAttendance = appContext.getAttendanceService().getAllAttendance();

        Map<Integer, Member> membersById = new HashMap<>();
        for (Member m : members) {
            membersById.put(m.getMemberId(), m);
        }
        Map<Integer, MembershipPlan> plansById = new HashMap<>();
        for (MembershipPlan p : plans) {
            plansById.put(p.getPlanId(), p);
        }
        Map<Integer, Membership> membershipsById = new HashMap<>();
        for (Membership ms : memberships) {
            membershipsById.put(ms.getMembershipId(), ms);
        }

        populateWeeklyChart(allAttendance);
        populateExpiringList(memberships, membersById);
        populateOnFloorGrid(allAttendance, membersById, membershipsById, plansById);
    }

    private void populateWeeklyChart(List<Attendance> allAttendance) {
        if (checkInsWeekSubLabel == null) {
            return;
        }
        LocalDate today = LocalDate.now();
        LocalDate start = today.minusDays(6);

        Label[] valLabels = {dashBarVal1, dashBarVal2, dashBarVal3, dashBarVal4, dashBarVal5, dashBarVal6, dashBarVal7};
        Region[] bars = {dashBar1, dashBar2, dashBar3, dashBar4, dashBar5, dashBar6, dashBar7};
        Label[] dayLabels = {dashBarDay1, dashBarDay2, dashBarDay3, dashBarDay4, dashBarDay5, dashBarDay6, dashBarDay7};

        int[] counts = new int[7];
        int maxCount = 1;
        int totalVisits = 0;

        for (int i = 0; i < 7; i++) {
            LocalDate day = start.plusDays(i);
            String prefix = day.toString();
            int count = (int) allAttendance.stream()
                    .filter(a -> Attendance.ACCESS_GRANTED.equals(a.getAccessResult()))
                    .filter(a -> a.getCheckIn() != null && a.getCheckIn().startsWith(prefix))
                    .count();
            counts[i] = count;
            totalVisits += count;
            if (count > maxCount) {
                maxCount = count;
            }
            setLabel(dayLabels[i], day.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH));
        }

        for (int i = 0; i < 7; i++) {
            setLabel(valLabels[i], String.valueOf(counts[i]));
            if (bars[i] != null) {
                double height = counts[i] == 0 ? 18 : 26 + (counts[i] * 86.0 / maxCount);
                bars[i].setPrefHeight(height);
            }
        }

        setLabel(checkInsWeekSubLabel, start.format(SHORT_DATE_FORMAT) + " – "
                + today.format(SHORT_DATE_FORMAT) + "  ·  "
                + totalVisits + (totalVisits == 1 ? " visit" : " visits"));
    }

    private void populateExpiringList(List<Membership> memberships, Map<Integer, Member> membersById) {
        if (expiringListBox == null) {
            return;
        }
        expiringListBox.getChildren().clear();

        List<Membership> expiringSoon = new ArrayList<>();
        for (Membership ms : memberships) {
            if (Membership.STATUS_ACTIVE.equals(ms.getStatus()) && !ms.checkExpiration() && ms.getEndDate() != null) {
                expiringSoon.add(ms);
            }
        }
        expiringSoon.sort(Comparator.comparing(Membership::getEndDate));

        if (expiringSoon.isEmpty()) {
            Label empty = new Label("No active memberships expiring soon.");
            empty.getStyleClass().add("row-muted");
            HBox row = new HBox(empty);
            row.getStyleClass().add("list-row");
            expiringListBox.getChildren().add(row);
            return;
        }

        int limit = Math.min(3, expiringSoon.size());
        for (int i = 0; i < limit; i++) {
            Membership ms = expiringSoon.get(i);
            Member m = membersById.get(ms.getMemberId());
            String name = m != null ? m.getFullName() : "Member #" + ms.getMemberId();
            String formattedDate = ms.getEndDate();
            try {
                formattedDate = LocalDate.parse(ms.getEndDate()).format(SHORT_DATE_FORMAT);
            } catch (Exception ignored) {
            }

            Label nameLbl = new Label(name);
            nameLbl.getStyleClass().add("row-name");
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            Label dateLbl = new Label(formattedDate);
            dateLbl.getStyleClass().add("row-date-amber");

            HBox row = new HBox(nameLbl, spacer, dateLbl);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("list-row");
            expiringListBox.getChildren().add(row);
        }
    }

    private void populateOnFloorGrid(List<Attendance> allAttendance,
                                     Map<Integer, Member> membersById,
                                     Map<Integer, Membership> membershipsById,
                                     Map<Integer, MembershipPlan> plansById) {
        if (onFloorGrid == null) {
            return;
        }
        onFloorGrid.getChildren().clear();

        if (allAttendance.isEmpty()) {
            Label empty = new Label("No recent check-ins recorded yet.");
            empty.getStyleClass().add("row-muted");
            onFloorGrid.add(empty, 0, 0, 5, 1);
            return;
        }

        int limit = Math.min(4, allAttendance.size());
        for (int rowIdx = 0; rowIdx < limit; rowIdx++) {
            Attendance a = allAttendance.get(rowIdx);
            Member member = membersById.get(a.getMemberId());
            String name = member != null ? member.getFullName() : "Member #" + a.getMemberId();
            String code = member != null ? member.getMemberCode() : "—";

            String planName = "—";
            if (a.getMembershipId() != null) {
                Membership ms = membershipsById.get(a.getMembershipId());
                if (ms != null) {
                    MembershipPlan plan = plansById.get(ms.getPlanId());
                    planName = plan != null ? plan.getPlanName() : ms.getMembershipCode();
                }
            }

            String timestamp = a.getCheckIn() != null ? a.getCheckIn() : "—";
            boolean granted = Attendance.ACCESS_GRANTED.equals(a.getAccessResult());
            String accessText = granted
                    ? "Access granted"
                    : "Denied (" + (a.getDenialReason() != null ? a.getDenialReason() : "N/A") + ")";

            Label nameLbl = new Label(name);
            nameLbl.getStyleClass().add("row-name");
            Label codeLbl = new Label(code);
            codeLbl.getStyleClass().add("row-muted");
            Label planLbl = new Label(planName);
            planLbl.getStyleClass().add("row-muted");
            Label timeLbl = new Label(timestamp);
            timeLbl.getStyleClass().add("row-muted");
            Label accessLbl = new Label(accessText);
            accessLbl.getStyleClass().add(granted ? "row-ok" : "row-date-amber");

            onFloorGrid.add(nameLbl, 0, rowIdx);
            onFloorGrid.add(codeLbl, 1, rowIdx);
            onFloorGrid.add(planLbl, 2, rowIdx);
            onFloorGrid.add(timeLbl, 3, rowIdx);
            onFloorGrid.add(accessLbl, 4, rowIdx);
        }
    }

    public StackPane getContentPane() {
        return contentPane;
    }

    @FXML
    public void handleRefresh() {
        populateTopBarContext();
        try {
            refreshDashboardStats();
            showInfo(statusLabel, "Dashboard updated.");
        } catch (SQLException e) {
            showError(statusLabel, e);
        }
    }

    @FXML
    public void handleAddMember() {
        appContext.setSelectedMember(null);
        navigate(ViewRoute.ADD_MEMBER);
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
