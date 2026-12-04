package com.group3.gymsync.controller;

import com.group3.gymsync.config.AppContext;
import com.group3.gymsync.model.Attendance;
import com.group3.gymsync.model.Member;
import com.group3.gymsync.model.Membership;
import com.group3.gymsync.model.MembershipPlan;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * FXML-ready controller for member check-in evaluation, check-out recording, and attendance history.
 */
public class AttendanceController extends BaseController {
    private final ObservableList<Attendance> attendanceRecords = FXCollections.observableArrayList();
    private final Map<Integer, Member> membersById = new HashMap<>();
    private final Map<Integer, Membership> membershipsById = new HashMap<>();
    private final Map<Integer, MembershipPlan> plansById = new HashMap<>();
    private Attendance selectedAttendance;

    // Legacy controls
    @FXML
    private TextField memberCodeField;
    @FXML
    private DatePicker filterDatePicker;
    @FXML
    private Label accessResultLabel;
    @FXML
    private Label denialReasonLabel;
    @FXML
    private TableView<Attendance> attendanceTable;
    @FXML
    private TableColumn<Attendance, Integer> attendanceIdColumn;
    @FXML
    private TableColumn<Attendance, Integer> memberIdColumn;
    @FXML
    private TableColumn<Attendance, Integer> membershipIdColumn;
    @FXML
    private TableColumn<Attendance, String> checkInColumn;
    @FXML
    private TableColumn<Attendance, String> checkOutColumn;
    @FXML
    private TableColumn<Attendance, String> accessResultColumn;
    @FXML
    private TableColumn<Attendance, String> denialReasonColumn;
    @FXML
    private Label feedbackLabel;

    // Attendance.fxml controls
    @FXML
    private Label checkInsTodayLabel;
    @FXML
    private Label accessGrantedLabel;
    @FXML
    private Label accessDeniedLabel;
    @FXML
    private TextField lookupField;
    @FXML
    private VBox memberPreviewBox;
    @FXML
    private Label previewNameLabel;
    @FXML
    private Label previewPlanLabel;
    @FXML
    private Label previewValidityLabel;
    @FXML
    private Label previewLastVisitLabel;
    @FXML
    private Label verifyFeedbackLabel;
    @FXML
    private TableColumn<Attendance, String> colMember;
    @FXML
    private TableColumn<Attendance, String> colCheckIn;
    @FXML
    private TableColumn<Attendance, String> colPlan;
    @FXML
    private TableColumn<Attendance, String> colAccess;
    @FXML
    private TableColumn<Attendance, Void> colAction;
    @FXML
    private Label attendanceLogDateLabel;
    @FXML
    private Label recentFooterLabel;

    public AttendanceController(AppContext appContext) {
        super(appContext);
    }

    @FXML
    public void initialize() {
        populateTopBarContext();
        if (attendanceLogDateLabel != null) {
            attendanceLogDateLabel.setText(LocalDate.now().toString());
        }
        if (filterDatePicker != null) {
            filterDatePicker.setValue(LocalDate.now());
        }
        configureLegacyColumns();
        configureAttendanceViewColumns();
        if (lookupField != null) {
            lookupField.textProperty().addListener((obs, oldVal, newVal) -> updateMemberPreview(newVal));
            updateMemberPreview(lookupField.getText());
        }
        handleRefresh();
    }

    public ObservableList<Attendance> getAttendanceRecords() {
        return attendanceRecords;
    }

    public List<Attendance> loadAttendanceForDate(String isoDate) throws SQLException {
        refreshLookupCaches();
        List<Attendance> records = appContext.getAttendanceService().getAttendanceByDate(isoDate);
        attendanceRecords.setAll(records);
        updateAttendanceViewMetrics();
        return records;
    }

    public List<Attendance> loadAllAttendance() throws SQLException {
        refreshLookupCaches();
        List<Attendance> records = appContext.getAttendanceService().getAllAttendance();
        attendanceRecords.setAll(records);
        updateAttendanceViewMetrics();
        return records;
    }

    public Attendance checkInByMemberCode(String memberCode) throws SQLException {
        Attendance record = appContext.getAttendanceService().checkInByMemberCode(memberCode);
        loadAllAttendance();
        return record;
    }

    public Attendance checkOutAttendance(int attendanceId) throws SQLException {
        Attendance updated = appContext.getAttendanceService().checkOutAttendance(attendanceId);
        loadAllAttendance();
        return updated;
    }

    @FXML
    public void handleVerifyAndCheckIn() {
        Label targetFeedback = verifyFeedbackLabel != null ? verifyFeedbackLabel : feedbackLabel;
        try {
            String query = readText(lookupField != null ? lookupField : memberCodeField);
            if (query.isBlank()) {
                throw new IllegalArgumentException("Enter a member ID, name, or contact number.");
            }
            Member member = resolveMemberByQuery(query)
                    .orElseThrow(() -> new IllegalArgumentException("No member found matching '" + query + "'."));

            Attendance record = appContext.getAttendanceService().checkInByMemberId(member.getMemberId());
            loadAllAttendance();
            renderMemberPreview(member);
            if (Attendance.ACCESS_GRANTED.equals(record.getAccessResult())) {
                showInfo(targetFeedback, "Access granted for " + member.getFullName() + " at " + record.getCheckIn());
            } else {
                showError(targetFeedback, new IllegalStateException("Access denied: " + record.getDenialReason()));
            }
        } catch (IllegalArgumentException | SQLException e) {
            showError(targetFeedback, e);
        }
    }

    @FXML
    public void handlePreviewExpired() {
        try {
            refreshLookupCaches();
            Member expiredMember = null;
            for (Membership m : membershipsById.values()) {
                if (m.checkExpiration() || Membership.STATUS_EXPIRED.equals(m.getStatus())) {
                    expiredMember = membersById.get(m.getMemberId());
                    if (expiredMember != null) {
                        break;
                    }
                }
            }
            if (expiredMember != null) {
                if (lookupField != null) {
                    lookupField.setText(expiredMember.getMemberCode());
                } else {
                    renderMemberPreview(expiredMember);
                }
                showError(verifyFeedbackLabel, new IllegalStateException(
                        "Expired membership preview: check-in will be denied."));
            } else {
                setLabel(previewNameLabel, "Sample Expired Member");
                setLabel(previewPlanLabel, "MEM-EXPIRED  ·  Monthly plan");
                setLabel(previewValidityLabel, "Expired");
                if (previewValidityLabel != null) {
                    previewValidityLabel.getStyleClass().removeAll("preview-valid", "preview-expired");
                    previewValidityLabel.getStyleClass().add("preview-expired");
                }
                setLabel(previewLastVisitLabel, "No active membership in database");
                showError(verifyFeedbackLabel, new IllegalStateException(
                        "Denied access generates a warning. No granted check-in is created."));
            }
        } catch (SQLException e) {
            showError(verifyFeedbackLabel, e);
        }
    }

    @FXML
    public void handleCheckIn() {
        try {
            Attendance record = checkInByMemberCode(readText(memberCodeField));
            setLabel(accessResultLabel, record.getAccessResult());
            setLabel(denialReasonLabel, record.getDenialReason() != null ? record.getDenialReason() : "");
            if (Attendance.ACCESS_GRANTED.equals(record.getAccessResult())) {
                showInfo(feedbackLabel, "Access Granted at " + record.getCheckIn());
            } else {
                showError(feedbackLabel, new IllegalStateException("Access Denied: " + record.getDenialReason()));
            }
            setText(memberCodeField, "");
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleCheckOut() {
        Label targetFeedback = verifyFeedbackLabel != null ? verifyFeedbackLabel : feedbackLabel;
        try {
            Attendance target = attendanceTable != null
                    ? attendanceTable.getSelectionModel().getSelectedItem()
                    : selectedAttendance;
            if (target == null) {
                throw new IllegalArgumentException("Please select an open attendance record first.");
            }
            Attendance updated = checkOutAttendance(target.getAttendanceId());
            showInfo(targetFeedback, "Checked out at " + updated.getCheckOut());
        } catch (IllegalArgumentException | SQLException e) {
            showError(targetFeedback, e);
        }
    }

    @FXML
    public void handleFilterByDate() {
        try {
            if (filterDatePicker == null || filterDatePicker.getValue() == null) {
                throw new IllegalArgumentException("Please select a date to filter.");
            }
            loadAttendanceForDate(filterDatePicker.getValue().toString());
            setLabel(feedbackLabel, "");
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleShowAll() {
        if (filterDatePicker != null) {
            filterDatePicker.setValue(null);
        }
        handleRefresh();
    }

    @FXML
    public void handleRefresh() {
        populateTopBarContext();
        try {
            if (filterDatePicker != null && filterDatePicker.getValue() != null) {
                loadAttendanceForDate(filterDatePicker.getValue().toString());
            } else {
                loadAllAttendance();
            }
            setLabel(feedbackLabel, "");
        } catch (SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    private void refreshLookupCaches() throws SQLException {
        membersById.clear();
        for (Member m : appContext.getMemberService().getAllMembers()) {
            membersById.put(m.getMemberId(), m);
        }
        membershipsById.clear();
        for (Membership ms : appContext.getMembershipService().getAllMemberships()) {
            membershipsById.put(ms.getMembershipId(), ms);
        }
        plansById.clear();
        for (MembershipPlan p : appContext.getMembershipService().getAllPlans()) {
            plansById.put(p.getPlanId(), p);
        }
    }

    private Optional<Member> resolveMemberByQuery(String rawQuery) throws SQLException {
        String query = rawQuery.trim();
        Optional<Member> byCode = appContext.getMemberService().getMemberByCode(query);
        if (byCode.isPresent()) {
            return byCode;
        }
        List<Member> allMembers = appContext.getMemberService().getAllMembers();
        String lower = query.toLowerCase(Locale.ROOT);
        for (Member member : allMembers) {
            if (member.getContactNumber() != null && member.getContactNumber().trim().equalsIgnoreCase(query)) {
                return Optional.of(member);
            }
        }
        for (Member member : allMembers) {
            if (member.getFullName() != null && member.getFullName().trim().equalsIgnoreCase(query)) {
                return Optional.of(member);
            }
        }
        for (Member member : allMembers) {
            if (member.getMemberCode() != null && member.getMemberCode().toLowerCase(Locale.ROOT).contains(lower)) {
                return Optional.of(member);
            }
            if (member.getFullName() != null && member.getFullName().toLowerCase(Locale.ROOT).contains(lower)) {
                return Optional.of(member);
            }
            if (member.getContactNumber() != null
                    && member.getContactNumber().toLowerCase(Locale.ROOT).contains(lower)) {
                return Optional.of(member);
            }
        }
        return Optional.empty();
    }

    private void updateMemberPreview(String query) {
        if (previewNameLabel == null) {
            return;
        }
        if (query == null || query.isBlank()) {
            setLabel(previewNameLabel, "No member selected");
            setLabel(previewPlanLabel, "Enter Member ID, name, or contact number");
            setLabel(previewValidityLabel, "Ready to verify");
            if (previewValidityLabel != null) {
                previewValidityLabel.getStyleClass().removeAll("preview-valid", "preview-expired");
                previewValidityLabel.getStyleClass().add("preview-valid");
            }
            setLabel(previewLastVisitLabel, "Last visit: —");
            return;
        }
        try {
            Optional<Member> match = resolveMemberByQuery(query);
            if (match.isPresent()) {
                renderMemberPreview(match.get());
            } else {
                setLabel(previewNameLabel, "No matching member");
                setLabel(previewPlanLabel, "Query: " + query.trim());
                setLabel(previewValidityLabel, "Not found");
                if (previewValidityLabel != null) {
                    previewValidityLabel.getStyleClass().removeAll("preview-valid", "preview-expired");
                    previewValidityLabel.getStyleClass().add("preview-expired");
                }
                setLabel(previewLastVisitLabel, "Last visit: —");
            }
        } catch (SQLException e) {
            showError(verifyFeedbackLabel, e);
        }
    }

    private void renderMemberPreview(Member member) throws SQLException {
        setLabel(previewNameLabel, member.getFullName());
        List<Membership> subs = appContext.getMembershipService().getMembershipsByMember(member.getMemberId());
        Membership latest = subs.isEmpty() ? null : subs.getFirst();
        if (latest != null) {
            MembershipPlan plan = plansById.get(latest.getPlanId());
            if (plan == null) {
                plan = appContext.getMembershipService().getPlanById(latest.getPlanId()).orElse(null);
            }
            String planName = plan != null ? plan.getPlanName() : "Plan #" + latest.getPlanId();
            setLabel(previewPlanLabel, member.getMemberCode() + "  ·  " + planName);
            boolean valid = !latest.checkExpiration()
                    && Membership.STATUS_ACTIVE.equals(latest.getStatus())
                    && Member.STATUS_ACTIVE.equals(member.getStatus());
            setLabel(previewValidityLabel, valid
                    ? "Valid through " + latest.getEndDate()
                    : "Status: " + latest.getStatus() + " (ended " + latest.getEndDate() + ")");
            if (previewValidityLabel != null) {
                previewValidityLabel.getStyleClass().removeAll("preview-valid", "preview-expired");
                previewValidityLabel.getStyleClass().add(valid ? "preview-valid" : "preview-expired");
            }
        } else {
            setLabel(previewPlanLabel, member.getMemberCode() + "  ·  No membership");
            setLabel(previewValidityLabel, "No active membership found");
            if (previewValidityLabel != null) {
                previewValidityLabel.getStyleClass().removeAll("preview-valid", "preview-expired");
                previewValidityLabel.getStyleClass().add("preview-expired");
            }
        }

        List<Attendance> visits = appContext.getAttendanceService().getAttendanceByMember(member.getMemberId());
        if (visits.isEmpty()) {
            setLabel(previewLastVisitLabel, "Last visit: None recorded");
        } else {
            Attendance latestVisit = visits.getFirst();
            setLabel(previewLastVisitLabel, "Last visit: " + latestVisit.getCheckIn()
                    + " (" + latestVisit.getAccessResult() + ")");
        }
    }

    private void updateAttendanceViewMetrics() {
        if (checkInsTodayLabel == null) {
            return;
        }
        String todayPrefix = LocalDate.now().toString();
        int totalToday = 0;
        int grantedToday = 0;
        int deniedToday = 0;
        for (Attendance a : attendanceRecords) {
            if (a.getCheckIn() != null && a.getCheckIn().startsWith(todayPrefix)) {
                totalToday++;
                if (Attendance.ACCESS_GRANTED.equals(a.getAccessResult())) {
                    grantedToday++;
                } else {
                    deniedToday++;
                }
            }
        }
        setLabel(checkInsTodayLabel, String.valueOf(totalToday));
        setLabel(accessGrantedLabel, String.valueOf(grantedToday));
        setLabel(accessDeniedLabel, String.valueOf(deniedToday));
        setLabel(recentFooterLabel, "Showing " + attendanceRecords.size()
                + (attendanceRecords.size() == 1 ? " access attempt" : " access attempts"));
    }

    private void configureLegacyColumns() {
        if (attendanceIdColumn != null) {
            attendanceIdColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getAttendanceId()));
        }
        if (memberIdColumn != null) {
            memberIdColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getMemberId()));
        }
        if (membershipIdColumn != null) {
            membershipIdColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getMembershipId()));
        }
        if (checkInColumn != null) {
            checkInColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getCheckIn()));
        }
        if (checkOutColumn != null) {
            checkOutColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getCheckOut()));
        }
        if (accessResultColumn != null) {
            accessResultColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getAccessResult()));
        }
        if (denialReasonColumn != null) {
            denialReasonColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getDenialReason()));
        }
        if (attendanceTable != null) {
            attendanceTable.setItems(attendanceRecords);
            attendanceTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) ->
                    selectedAttendance = newVal);
        }
    }

    private void configureAttendanceViewColumns() {
        if (colMember == null || attendanceTable == null) {
            return;
        }
        colMember.setCellValueFactory(cell -> {
            Member m = membersById.get(cell.getValue().getMemberId());
            String label = m != null ? m.getFullName() + " (" + m.getMemberCode() + ")"
                    : "Member #" + cell.getValue().getMemberId();
            return new ReadOnlyStringWrapper(label);
        });
        if (colCheckIn != null) {
            colCheckIn.setCellValueFactory(cell -> {
                Attendance a = cell.getValue();
                String text = a.getCheckOut() != null ? a.getCheckIn() + " → " + a.getCheckOut() : a.getCheckIn();
                return new ReadOnlyStringWrapper(text);
            });
        }
        if (colPlan != null) {
            colPlan.setCellValueFactory(cell -> {
                Integer msId = cell.getValue().getMembershipId();
                if (msId == null) {
                    return new ReadOnlyStringWrapper("—");
                }
                Membership ms = membershipsById.get(msId);
                if (ms == null) {
                    return new ReadOnlyStringWrapper("Membership #" + msId);
                }
                MembershipPlan p = plansById.get(ms.getPlanId());
                return new ReadOnlyStringWrapper(p != null ? p.getPlanName() : ms.getMembershipCode());
            });
        }
        if (colAccess != null) {
            colAccess.setCellValueFactory(cell -> {
                Attendance a = cell.getValue();
                String text = Attendance.ACCESS_GRANTED.equals(a.getAccessResult())
                        ? "Access granted"
                        : "Denied (" + (a.getDenialReason() != null ? a.getDenialReason() : "N/A") + ")";
                return new ReadOnlyStringWrapper(text);
            });
            colAccess.setCellFactory(col -> new TableCell<>() {
                @Override
                protected void updateItem(String text, boolean empty) {
                    super.updateItem(text, empty);
                    getStyleClass().removeAll("access-granted-cell", "access-denied-cell");
                    if (empty || text == null) {
                        setText(null);
                        return;
                    }
                    setText(text);
                    getStyleClass().add(text.startsWith("Access granted")
                            ? "access-granted-cell"
                            : "access-denied-cell");
                }
            });
        }
        if (colAction != null) {
            colAction.setCellFactory(col -> new TableCell<>() {
                private final Button checkOutBtn = new Button("Check out");

                {
                    checkOutBtn.getStyleClass().add("row-action-link");
                    checkOutBtn.setOnAction(e -> {
                        Attendance a = getTableRow() != null ? getTableRow().getItem() : null;
                        if (a == null) {
                            return;
                        }
                        Label targetFeedback = verifyFeedbackLabel != null ? verifyFeedbackLabel : feedbackLabel;
                        try {
                            Attendance updated = checkOutAttendance(a.getAttendanceId());
                            showInfo(targetFeedback, "Checked out at " + updated.getCheckOut());
                        } catch (IllegalArgumentException | SQLException ex) {
                            showError(targetFeedback, ex);
                        }
                    });
                }

                @Override
                protected void updateItem(Void item, boolean empty) {
                    super.updateItem(item, empty);
                    Attendance a = getTableRow() != null ? getTableRow().getItem() : null;
                    if (empty || a == null) {
                        setGraphic(null);
                        return;
                    }
                    boolean canCheckOut = Attendance.ACCESS_GRANTED.equals(a.getAccessResult())
                            && (a.getCheckOut() == null || a.getCheckOut().isBlank());
                    checkOutBtn.setDisable(!canCheckOut);
                    setGraphic(checkOutBtn);
                }
            });
        }

        ContextMenu menu = new ContextMenu();
        MenuItem checkOutItem = new MenuItem("Check Out Selected Visit");
        checkOutItem.setOnAction(e -> handleCheckOut());
        menu.getItems().add(checkOutItem);
        attendanceTable.setContextMenu(menu);
        attendanceTable.setPlaceholder(new Label("No attendance records recorded yet."));
    }
}
