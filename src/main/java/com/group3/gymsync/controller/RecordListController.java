package com.group3.gymsync.controller;

import com.group3.gymsync.config.AppContext;
import com.group3.gymsync.model.Attendance;
import com.group3.gymsync.model.Member;
import com.group3.gymsync.model.Membership;
import com.group3.gymsync.model.MembershipPlan;
import com.group3.gymsync.model.Payment;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * FXML controller for the unified cross-entity record index (members, memberships, payments, and attendance).
 */
public class RecordListController extends BaseController {

    public static class IndexRecord {
        private final String recordId;
        private final String recordType;
        private final String memberName;
        private final String memberCode;
        private final String summary;
        private final String dateMain;
        private final String dateSub;
        private final String isoDate;
        private final String status;
        private final ViewRoute targetRoute;
        private final Member linkedMember;

        public IndexRecord(String recordId, String recordType, String memberName, String memberCode,
                           String summary, String dateMain, String dateSub, String isoDate,
                           String status, ViewRoute targetRoute, Member linkedMember) {
            this.recordId = recordId;
            this.recordType = recordType;
            this.memberName = memberName;
            this.memberCode = memberCode;
            this.summary = summary;
            this.dateMain = dateMain;
            this.dateSub = dateSub;
            this.isoDate = isoDate;
            this.status = status;
            this.targetRoute = targetRoute;
            this.linkedMember = linkedMember;
        }

        public String getRecordId() {
            return recordId;
        }

        public String getRecordType() {
            return recordType;
        }

        public String getMemberName() {
            return memberName;
        }

        public String getMemberCode() {
            return memberCode;
        }

        public String getSummary() {
            return summary;
        }

        public String getDateMain() {
            return dateMain;
        }

        public String getDateSub() {
            return dateSub;
        }

        public String getIsoDate() {
            return isoDate;
        }

        public String getStatus() {
            return status;
        }

        public ViewRoute getTargetRoute() {
            return targetRoute;
        }

        public Member getLinkedMember() {
            return linkedMember;
        }
    }

    @FXML
    private Button tabAllBtn;
    @FXML
    private Button tabMembersBtn;
    @FXML
    private Button tabMembershipsBtn;
    @FXML
    private Button tabPaymentsBtn;
    @FXML
    private Button tabAttendanceBtn;

    @FXML
    private Label countAllLabel;
    @FXML
    private Label countMembersLabel;
    @FXML
    private Label countMembershipsLabel;
    @FXML
    private Label countPaymentsLabel;
    @FXML
    private Label countAttendanceLabel;

    @FXML
    private TextField searchField;
    @FXML
    private ComboBox<String> dateRangeFilter;
    @FXML
    private ComboBox<String> statusFilter;

    @FXML
    private Label tableSectionTitle;
    @FXML
    private Label recordCountLabel;
    @FXML
    private Label registerFooterLabel;
    @FXML
    private Label pageCounterLabel;
    @FXML
    private Label feedbackLabel;

    @FXML
    private TableView<IndexRecord> recordsTable;
    @FXML
    private TableColumn<IndexRecord, String> colRecordId;
    @FXML
    private TableColumn<IndexRecord, String> colRecordType;
    @FXML
    private TableColumn<IndexRecord, String> colMember;
    @FXML
    private TableColumn<IndexRecord, String> colSummary;
    @FXML
    private TableColumn<IndexRecord, String> colDate;
    @FXML
    private TableColumn<IndexRecord, String> colStatus;
    @FXML
    private TableColumn<IndexRecord, String> colSource;

    private final ObservableList<IndexRecord> masterRecords = FXCollections.observableArrayList();
    private FilteredList<IndexRecord> filteredRecords;
    private String activeTypeFilter = "All";

    public RecordListController(AppContext appContext) {
        super(appContext);
    }

    @FXML
    public void initialize() {
        populateTopBarContext();
        configureFilters();
        configureTableColumns();

        filteredRecords = new FilteredList<>(masterRecords, r -> true);
        if (recordsTable != null) {
            recordsTable.setItems(filteredRecords);
            recordsTable.setPlaceholder(new Label("No records match the current filter."));
        }

        if (searchField != null) {
            searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilters());
        }
        if (dateRangeFilter != null) {
            dateRangeFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters());
        }
        if (statusFilter != null) {
            statusFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters());
        }

        handleRefresh();
    }

    public ObservableList<IndexRecord> getMasterRecords() {
        return masterRecords;
    }

    public List<IndexRecord> loadAllRecords() throws SQLException {
        appContext.getMembershipService().refreshExpiredMemberships();

        List<Member> members = appContext.getMemberService().getAllMembers();
        List<MembershipPlan> plans = appContext.getMembershipService().getAllPlans();
        List<Membership> memberships = appContext.getMembershipService().getAllMemberships();
        List<Payment> payments = appContext.getPaymentService().getAllPayments();
        List<Attendance> attendances = appContext.getAttendanceService().getAllAttendance();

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

        List<IndexRecord> rows = new ArrayList<>();

        for (Attendance a : attendances) {
            Member member = membersById.get(a.getMemberId());
            String memberName = member != null ? member.getFullName() : "Member #" + a.getMemberId();
            String memberCode = member != null ? member.getMemberCode() : "ID " + a.getMemberId();

            String planLabel = "Check-in";
            if (a.getMembershipId() != null) {
                Membership ms = membershipsById.get(a.getMembershipId());
                if (ms != null) {
                    MembershipPlan plan = plansById.get(ms.getPlanId());
                    planLabel = (plan != null ? plan.getPlanName() : ms.getMembershipCode()) + " check-in";
                }
            }
            if (!Attendance.ACCESS_GRANTED.equals(a.getAccessResult()) && a.getDenialReason() != null) {
                planLabel = a.getDenialReason();
            }

            String timestamp = a.getCheckIn() != null ? a.getCheckIn() : "";
            String datePart = timestamp.length() >= 10 ? timestamp.substring(0, 10) : timestamp;
            String timePart = timestamp.length() > 11 ? timestamp.substring(11) : "Check-in";

            rows.add(new IndexRecord(
                    "ATT-" + a.getAttendanceId(),
                    "Attendance",
                    memberName,
                    memberCode,
                    planLabel,
                    datePart,
                    timePart,
                    datePart,
                    a.getAccessResult(),
                    ViewRoute.ATTENDANCE,
                    member
            ));
        }

        for (Payment p : payments) {
            Membership ms = membershipsById.get(p.getMembershipId());
            Member member = ms != null ? membersById.get(ms.getMemberId()) : null;
            String memberName = member != null ? member.getFullName() : "Membership #" + p.getMembershipId();
            String memberCode = member != null ? member.getMemberCode() : (ms != null ? ms.getMembershipCode() : "—");
            String planName = "Membership";
            if (ms != null) {
                MembershipPlan plan = plansById.get(ms.getPlanId());
                if (plan != null) {
                    planName = plan.getPlanName();
                }
            }

            rows.add(new IndexRecord(
                    p.getPaymentCode(),
                    "Payment",
                    memberName,
                    memberCode,
                    planName + " · " + p.getPaymentMethod() + " · ₱" + p.getAmount(),
                    p.getPaymentDate(),
                    ms != null ? ms.getMembershipCode() : "Payment",
                    p.getPaymentDate(),
                    p.getStatus(),
                    ViewRoute.PAYMENTS,
                    member
            ));
        }

        for (Membership ms : memberships) {
            Member member = membersById.get(ms.getMemberId());
            MembershipPlan plan = plansById.get(ms.getPlanId());
            String memberName = member != null ? member.getFullName() : "Member #" + ms.getMemberId();
            String memberCode = member != null ? member.getMemberCode() : "ID " + ms.getMemberId();
            String planName = plan != null ? plan.getPlanName() : "Plan #" + ms.getPlanId();
            String status = ms.checkExpiration() ? Membership.STATUS_EXPIRED : ms.getStatus();

            rows.add(new IndexRecord(
                    ms.getMembershipCode(),
                    "Membership",
                    memberName,
                    memberCode,
                    planName + " · valid to " + ms.getEndDate() + " · ₱" + ms.getTotalFee(),
                    ms.getStartDate(),
                    "Ends " + ms.getEndDate(),
                    ms.getStartDate(),
                    status,
                    ViewRoute.MEMBERSHIPS,
                    member
            ));
        }

        for (Member m : members) {
            rows.add(new IndexRecord(
                    m.getMemberCode(),
                    "Member",
                    m.getFullName(),
                    m.getMemberCode(),
                    m.getContactNumber() != null ? m.getContactNumber() : "Member record",
                    m.getDateRegistered(),
                    "Joined the gym",
                    m.getDateRegistered(),
                    m.getStatus(),
                    ViewRoute.MEMBER_PROFILE,
                    m
            ));
        }

        rows.sort(Comparator.comparing(
                (IndexRecord r) -> r.getIsoDate() != null ? r.getIsoDate() : "",
                Comparator.reverseOrder()
        ));

        masterRecords.setAll(rows);
        updatePillCounts();
        applyFilters();
        return rows;
    }

    @FXML
    public void handleRefresh() {
        populateTopBarContext();
        try {
            loadAllRecords();
            setLabel(feedbackLabel, "");
        } catch (SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    private void handleFilterAll() {
        setActiveTab(tabAllBtn, "All", "All records");
    }

    @FXML
    private void handleFilterMembers() {
        setActiveTab(tabMembersBtn, "Member", "Member records");
    }

    @FXML
    private void handleFilterMemberships() {
        setActiveTab(tabMembershipsBtn, "Membership", "Membership records");
    }

    @FXML
    private void handleFilterPayments() {
        setActiveTab(tabPaymentsBtn, "Payment", "Payment records");
    }

    @FXML
    private void handleFilterAttendance() {
        setActiveTab(tabAttendanceBtn, "Attendance", "Attendance records");
    }

    private void configureFilters() {
        if (dateRangeFilter != null) {
            dateRangeFilter.setItems(FXCollections.observableArrayList(
                    "All dates", "Today", "This month"
            ));
            dateRangeFilter.getSelectionModel().selectFirst();
        }
        if (statusFilter != null) {
            statusFilter.setItems(FXCollections.observableArrayList(
                    "All statuses",
                    "Active",
                    "Granted",
                    "Paid",
                    "Pending",
                    "Denied",
                    "Expired",
                    "Suspended",
                    "Cancelled",
                    "Refunded",
                    "Voided",
                    "Inactive"
            ));
            statusFilter.getSelectionModel().selectFirst();
        }
    }

    private void configureTableColumns() {
        if (colRecordId != null) {
            colRecordId.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getRecordId()));
            colRecordId.setCellFactory(c -> new TableCell<>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    getStyleClass().remove("record-id-cell");
                    if (empty || item == null) {
                        setText(null);
                    } else {
                        setText(item);
                        getStyleClass().add("record-id-cell");
                    }
                }
            });
        }
        if (colRecordType != null) {
            colRecordType.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getRecordType()));
            colRecordType.setCellFactory(c -> mutedCell());
        }
        if (colMember != null) {
            colMember.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getMemberName()));
            colMember.setCellFactory(c -> new TableCell<>() {
                private final VBox box = new VBox(1);
                private final Label nameLbl = new Label();
                private final Label codeLbl = new Label();

                {
                    nameLbl.getStyleClass().add("member-name-label");
                    codeLbl.getStyleClass().add("member-sub-label");
                    box.getChildren().addAll(nameLbl, codeLbl);
                }

                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null || getTableRow() == null || getTableRow().getItem() == null) {
                        setGraphic(null);
                    } else {
                        IndexRecord row = getTableRow().getItem();
                        nameLbl.setText(row.getMemberName());
                        codeLbl.setText(row.getMemberCode());
                        setGraphic(box);
                    }
                }
            });
        }
        if (colSummary != null) {
            colSummary.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getSummary()));
            colSummary.setCellFactory(c -> mutedCell());
        }
        if (colDate != null) {
            colDate.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDateMain()));
            colDate.setCellFactory(c -> new TableCell<>() {
                private final VBox box = new VBox(1);
                private final Label mainLbl = new Label();
                private final Label subLbl = new Label();

                {
                    mainLbl.getStyleClass().add("date-main-label");
                    subLbl.getStyleClass().add("date-sub-label");
                    box.getChildren().addAll(mainLbl, subLbl);
                }

                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null || getTableRow() == null || getTableRow().getItem() == null) {
                        setGraphic(null);
                    } else {
                        IndexRecord row = getTableRow().getItem();
                        mainLbl.setText(row.getDateMain());
                        subLbl.setText(row.getDateSub());
                        setGraphic(box);
                    }
                }
            });
        }
        if (colStatus != null) {
            colStatus.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus()));
            colStatus.setCellFactory(c -> new TableCell<>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    getStyleClass().removeAll("status-ok", "status-warn", "status-danger");
                    if (empty || item == null) {
                        setText(null);
                    } else {
                        setText(item);
                        if ("Denied".equalsIgnoreCase(item) || "Expired".equalsIgnoreCase(item)
                                || "Cancelled".equalsIgnoreCase(item) || "Voided".equalsIgnoreCase(item)
                                || "Inactive".equalsIgnoreCase(item)) {
                            getStyleClass().add("status-danger");
                        } else if ("Pending".equalsIgnoreCase(item) || "Suspended".equalsIgnoreCase(item)
                                || "Refunded".equalsIgnoreCase(item)) {
                            getStyleClass().add("status-warn");
                        } else {
                            getStyleClass().add("status-ok");
                        }
                    }
                }
            });
        }
        if (colSource != null) {
            colSource.setCellValueFactory(d -> new SimpleStringProperty("Open  ↗"));
            colSource.setCellFactory(c -> new TableCell<>() {
                private final Button btn = new Button("Open  ↗");

                {
                    btn.getStyleClass().add("row-action-link");
                    btn.setOnAction(e -> {
                        IndexRecord row = getTableRow() != null ? getTableRow().getItem() : null;
                        if (row != null) {
                            openSource(row);
                        }
                    });
                }

                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    setGraphic(empty ? null : btn);
                }
            });
        }
    }

    private void openSource(IndexRecord row) {
        if (row.getLinkedMember() != null) {
            appContext.setSelectedMember(row.getLinkedMember());
        }
        navigate(row.getTargetRoute() != null ? row.getTargetRoute() : ViewRoute.DASHBOARD);
    }

    private void updatePillCounts() {
        long memberCount = masterRecords.stream().filter(r -> "Member".equals(r.getRecordType())).count();
        long membershipCount = masterRecords.stream().filter(r -> "Membership".equals(r.getRecordType())).count();
        long paymentCount = masterRecords.stream().filter(r -> "Payment".equals(r.getRecordType())).count();
        long attendanceCount = masterRecords.stream().filter(r -> "Attendance".equals(r.getRecordType())).count();

        setLabel(countAllLabel, String.valueOf(masterRecords.size()));
        setLabel(countMembersLabel, String.valueOf(memberCount));
        setLabel(countMembershipsLabel, String.valueOf(membershipCount));
        setLabel(countPaymentsLabel, String.valueOf(paymentCount));
        setLabel(countAttendanceLabel, String.valueOf(attendanceCount));
    }

    private void setActiveTab(Button selected, String type, String heading) {
        activeTypeFilter = type;
        setLabel(tableSectionTitle, heading);
        for (Button btn : List.of(tabAllBtn, tabMembersBtn, tabMembershipsBtn, tabPaymentsBtn, tabAttendanceBtn)) {
            if (btn != null) {
                btn.getStyleClass().remove("filter-pill-active");
            }
        }
        if (selected != null && !selected.getStyleClass().contains("filter-pill-active")) {
            selected.getStyleClass().add("filter-pill-active");
        }
        applyFilters();
    }

    private void applyFilters() {
        if (filteredRecords == null) {
            return;
        }
        String query = readText(searchField).toLowerCase(Locale.ROOT);
        String selectedDate = dateRangeFilter != null ? dateRangeFilter.getValue() : "All dates";
        String selectedStatus = statusFilter != null ? statusFilter.getValue() : "All statuses";
        String todayStr = LocalDate.now().toString();
        String monthPrefix = todayStr.substring(0, 7);

        filteredRecords.setPredicate(r -> {
            boolean matchesType = "All".equals(activeTypeFilter) || activeTypeFilter.equals(r.getRecordType());
            boolean matchesQuery = query.isEmpty()
                    || containsIgnoreCase(r.getRecordId(), query)
                    || containsIgnoreCase(r.getMemberName(), query)
                    || containsIgnoreCase(r.getMemberCode(), query)
                    || containsIgnoreCase(r.getSummary(), query);

            boolean matchesDate = true;
            if ("Today".equals(selectedDate)) {
                matchesDate = todayStr.equals(r.getIsoDate());
            } else if ("This month".equals(selectedDate)) {
                matchesDate = r.getIsoDate() != null && r.getIsoDate().startsWith(monthPrefix);
            }

            boolean matchesStatus = selectedStatus == null
                    || "All statuses".equals(selectedStatus)
                    || selectedStatus.equalsIgnoreCase(r.getStatus());

            return matchesType && matchesQuery && matchesDate && matchesStatus;
        });

        int count = filteredRecords.size();
        setLabel(recordCountLabel, count + (count == 1 ? " record" : " records"));
        setLabel(registerFooterLabel, "Showing " + count + (count == 1 ? " record" : " records")
                + " across 4 sources");
        setLabel(pageCounterLabel, count == 0 ? "0 / 0" : "1 / 1");
    }

    private static boolean containsIgnoreCase(String value, String lowerQuery) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(lowerQuery);
    }

    private static TableCell<IndexRecord, String> mutedCell() {
        return new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().remove("muted-cell");
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    getStyleClass().add("muted-cell");
                }
            }
        };
    }
}
