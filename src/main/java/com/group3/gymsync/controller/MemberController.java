package com.group3.gymsync.controller;

import com.group3.gymsync.config.AppContext;
import com.group3.gymsync.model.Attendance;
import com.group3.gymsync.model.Member;
import com.group3.gymsync.model.Membership;
import com.group3.gymsync.model.MembershipPlan;
import com.group3.gymsync.model.Payment;
import javafx.animation.PauseTransition;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * FXML-ready controller for gym member registration, updates, search, profile, and status management.
 */
public class MemberController extends BaseController {
    private static final int PAGE_SIZE = 8;
    private static final String COPY_ICON_PATH =
            "M9 9h11v11H9z M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1";
    private static final String CHECK_ICON_PATH = "M20 6L9 17l-5-5";

    private final ObservableList<Member> members = FXCollections.observableArrayList();
    private final ObservableList<Member> pagedMembers = FXCollections.observableArrayList();
    private final Map<Integer, Membership> latestMembershipByMember = new HashMap<>();
    private final Map<Integer, MembershipPlan> plansById = new HashMap<>();
    private List<Member> filteredMembers = new ArrayList<>();
    private int currentPage = 1;
    private Member selectedMember;

    // Shared & Add/Edit fields
    @FXML
    private TextField searchField;
    @FXML
    private TextField memberCodeField;
    @FXML
    private TextField fullNameField;
    @FXML
    private TextField contactNumberField;
    @FXML
    private TextField emailField;
    @FXML
    private TextField recordStatusField;
    @FXML
    private ComboBox<String> statusComboBox;
    @FXML
    private Label feedbackLabel;

    // Legacy table fields (kept for programmatic / alternate view compatibility)
    @FXML
    private TableView<Member> memberTable;
    @FXML
    private TableColumn<Member, String> codeColumn;
    @FXML
    private TableColumn<Member, String> fullNameColumn;
    @FXML
    private TableColumn<Member, String> contactColumn;
    @FXML
    private TableColumn<Member, String> emailColumn;
    @FXML
    private TableColumn<Member, String> dateRegisteredColumn;
    @FXML
    private TableColumn<Member, String> statusColumn;

    // Members.fxml fields
    @FXML
    private ComboBox<String> membershipFilter;
    @FXML
    private ComboBox<String> statusFilter;
    @FXML
    private Label totalMembersLabel;
    @FXML
    private Label statusBreakdownLabel;
    @FXML
    private TableView<Member> membersTable;
    @FXML
    private TableColumn<Member, String> colMember;
    @FXML
    private TableColumn<Member, String> colMemberId;
    @FXML
    private TableColumn<Member, String> colContact;
    @FXML
    private TableColumn<Member, String> colMembership;
    @FXML
    private TableColumn<Member, String> colStatus;
    @FXML
    private TableColumn<Member, String> colValidThrough;
    @FXML
    private TableColumn<Member, Void> colAction;
    @FXML
    private Label showingLabel;
    @FXML
    private Button prevPageBtn;
    @FXML
    private Button page1Btn;
    @FXML
    private Button page2Btn;
    @FXML
    private Button page3Btn;
    @FXML
    private Label pageEllipsisLabel;
    @FXML
    private Button lastPageBtn;
    @FXML
    private Button nextPageBtn;

    // EditMember.fxml fields
    @FXML
    private Label pageSubtitleLabel;
    @FXML
    private Label currentPlanLabel;
    @FXML
    private Label currentValidityLabel;
    @FXML
    private Label currentRateLabel;

    // MemberProfile.fxml fields
    @FXML
    private Label headerNameLabel;
    @FXML
    private Label headerSubLabel;
    @FXML
    private Label bannerNameLabel;
    @FXML
    private Label membershipBadgeLabel;
    @FXML
    private Label bannerMetaLabel;
    @FXML
    private Label fullNameValue;
    @FXML
    private Label contactValue;
    @FXML
    private Button copyContactButton;
    @FXML
    private SVGPath copyContactIcon;
    @FXML
    private Label emailValue;
    @FXML
    private Label memberIdValue;
    @FXML
    private Button copyMemberIdButton;
    @FXML
    private SVGPath copyMemberIdIcon;
    @FXML
    private Label membershipPlanEyebrow;
    @FXML
    private Label membershipPriceLabel;
    @FXML
    private Label membershipPeriodLabel;
    @FXML
    private VBox historyListBox;

    public MemberController(AppContext appContext) {
        super(appContext);
    }

    @FXML
    public void initialize() {
        populateTopBarContext();
        configureLegacyControls();
        configureMembersDirectoryControls();
        handleRefresh();
        if (isEditOrProfileView()) {
            loadSelectedMemberDetails();
        }
    }

    public ObservableList<Member> getMembers() {
        return members;
    }

    public List<Member> loadMembers() throws SQLException {
        List<Member> loaded = appContext.getMemberService().getAllMembers();
        members.setAll(loaded);
        if (membersTable != null) {
            refreshMembershipLookupCaches();
            applyDirectoryFilters();
        }
        return loaded;
    }

    public List<Member> searchMembers(String keyword) throws SQLException {
        List<Member> found = appContext.getMemberService().searchMembers(keyword);
        members.setAll(found);
        if (membersTable != null) {
            applyDirectoryFilters();
        }
        return found;
    }

    public Member registerMember(String fullName, String contactNumber, String email) throws SQLException {
        Member created = appContext.getMemberService().registerMember(fullName, contactNumber, email);
        loadMembers();
        return created;
    }

    public Member updateMember(int memberId, String fullName, String contactNumber, String email) throws SQLException {
        Member updated = appContext.getMemberService().updateMember(memberId, fullName, contactNumber, email);
        loadMembers();
        return updated;
    }

    public boolean setMemberStatus(int memberId, String status) throws SQLException {
        boolean updated = appContext.getMemberService().setMemberStatus(memberId, status);
        loadMembers();
        return updated;
    }

    public boolean deleteMember(int memberId) throws SQLException {
        boolean deleted = appContext.getMemberService().deleteMember(memberId);
        loadMembers();
        return deleted;
    }

    @FXML
    public void handleRefresh() {
        populateTopBarContext();
        try {
            loadMembers();
            if (isEditOrProfileView()) {
                loadSelectedMemberDetails();
            }
            setLabel(feedbackLabel, "");
        } catch (SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleSearch() {
        try {
            if (membersTable != null) {
                currentPage = 1;
                applyDirectoryFilters();
            } else {
                searchMembers(readText(searchField));
            }
        } catch (SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleRegister() {
        try {
            Member created = registerMember(
                    readText(fullNameField),
                    readText(contactNumberField),
                    readText(emailField)
            );
            handleClearForm();
            appContext.setSelectedMember(created);
            showInfo(feedbackLabel, "Registered member: " + created.getMemberCode());
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleCreateMember() {
        handleRegister();
    }

    @FXML
    public void handleAddMember() {
        appContext.setSelectedMember(null);
        navigate(ViewRoute.ADD_MEMBER);
    }

    @FXML
    public void handleAddCreateWireframe() {
        handleAddMember();
    }

    @FXML
    public void handleCancel() {
        handleClearForm();
        setLabel(feedbackLabel, "");
        navigate(ViewRoute.MEMBERS);
    }

    @FXML
    public void handleSaveChanges() {
        try {
            Member target = resolveActiveMember();
            if (target == null) {
                throw new IllegalArgumentException("No member selected to edit.");
            }
            Member updated = updateMember(
                    target.getMemberId(),
                    readText(fullNameField),
                    readText(contactNumberField),
                    readText(emailField)
            );
            if (statusComboBox != null && statusComboBox.getValue() != null) {
                setMemberStatus(updated.getMemberId(), statusComboBox.getValue());
                updated.setStatus(statusComboBox.getValue());
            }
            appContext.setSelectedMember(updated);
            showInfo(feedbackLabel, "Saved changes for " + updated.getFullName() + ".");
            navigate(ViewRoute.MEMBER_PROFILE);
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleEditMember() {
        Member target = resolveActiveMember();
        if (target != null) {
            appContext.setSelectedMember(target);
            navigate(ViewRoute.EDIT_MEMBER);
        } else {
            showError(feedbackLabel, new IllegalArgumentException("No member selected."));
        }
    }

    @FXML
    public void handleCheckIn() {
        try {
            Member target = resolveActiveMember();
            if (target == null) {
                throw new IllegalArgumentException("No member selected.");
            }
            Attendance record = appContext.getAttendanceService().checkInByMemberId(target.getMemberId());
            loadSelectedMemberDetails();
            if (Attendance.ACCESS_GRANTED.equals(record.getAccessResult())) {
                showInfo(feedbackLabel, "Checked in at " + record.getCheckIn() + " (Access granted).");
            } else {
                showError(feedbackLabel, new IllegalStateException("Access denied: " + record.getDenialReason()));
            }
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleRenewMembership() {
        try {
            Member target = resolveActiveMember();
            if (target == null) {
                throw new IllegalArgumentException("No member selected.");
            }
            List<Membership> memberSubs = appContext.getMembershipService().getMembershipsByMember(target.getMemberId());
            if (memberSubs.isEmpty()) {
                navigate(ViewRoute.MEMBERSHIPS);
                return;
            }
            Membership latest = memberSubs.getFirst();
            Membership renewed = appContext.getMembershipService().renewMembership(latest.getMembershipId(), null, 0);
            loadSelectedMemberDetails();
            showInfo(feedbackLabel, "Renewed membership " + renewed.getMembershipCode()
                    + " through " + renewed.getEndDate() + ".");
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleDeleteMember() {
        try {
            Member target = resolveActiveMember();
            if (target == null) {
                throw new IllegalArgumentException("No member selected.");
            }
            boolean confirmed = confirmAction(
                    "Delete Member",
                    "Delete " + target.getFullName() + " (" + target.getMemberCode() + ")?",
                    "This action permanently removes the member record and cannot be undone."
            );
            if (!confirmed) {
                return;
            }
            deleteMember(target.getMemberId());
            appContext.setSelectedMember(null);
            navigate(ViewRoute.MEMBERS);
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().toLowerCase(Locale.ROOT).contains("foreign key")) {
                showError(feedbackLabel, new IllegalStateException(
                        "Cannot delete member with existing memberships or attendance records."));
            } else {
                showError(feedbackLabel, e);
            }
        } catch (IllegalArgumentException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handlePrevPage() {
        if (currentPage > 1) {
            currentPage--;
            updatePaginationView();
        }
    }

    @FXML
    public void handleNextPage() {
        int totalPages = computeTotalPages();
        if (currentPage < totalPages) {
            currentPage++;
            updatePaginationView();
        }
    }

    @FXML
    public void handlePage1() {
        goToPage(1);
    }

    @FXML
    public void handlePage2() {
        goToPage(2);
    }

    @FXML
    public void handlePage3() {
        goToPage(3);
    }

    @FXML
    public void handleLastPage() {
        goToPage(computeTotalPages());
    }

    @FXML
    public void handleUpdate() {
        try {
            Member target = requireSelectedMember();
            Member updated = updateMember(
                    target.getMemberId(),
                    readText(fullNameField),
                    readText(contactNumberField),
                    readText(emailField)
            );
            if (statusComboBox != null && statusComboBox.getValue() != null) {
                setMemberStatus(updated.getMemberId(), statusComboBox.getValue());
            }
            showInfo(feedbackLabel, "Updated member: " + updated.getMemberCode());
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleActivate() {
        updateStatusFromSelection(Member.STATUS_ACTIVE);
    }

    @FXML
    public void handleDeactivate() {
        updateStatusFromSelection(Member.STATUS_INACTIVE);
    }

    @FXML
    public void handleDelete() {
        try {
            Member target = requireSelectedMember();
            deleteMember(target.getMemberId());
            handleClearForm();
            showInfo(feedbackLabel, "Deleted member: " + target.getMemberCode());
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleClearForm() {
        selectedMember = null;
        if (memberTable != null) {
            memberTable.getSelectionModel().clearSelection();
        }
        setText(memberCodeField, "");
        setText(fullNameField, "");
        setText(contactNumberField, "");
        setText(emailField, "");
        if (statusComboBox != null) {
            statusComboBox.getSelectionModel().select(Member.STATUS_ACTIVE);
        }
    }

    private void configureLegacyControls() {
        if (statusComboBox != null) {
            statusComboBox.setItems(FXCollections.observableArrayList(
                    Member.STATUS_ACTIVE, Member.STATUS_INACTIVE
            ));
            statusComboBox.getSelectionModel().select(Member.STATUS_ACTIVE);
        }

        if (codeColumn != null) {
            codeColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getMemberCode()));
        }
        if (fullNameColumn != null) {
            fullNameColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getFullName()));
        }
        if (contactColumn != null) {
            contactColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getContactNumber()));
        }
        if (emailColumn != null) {
            emailColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getEmail()));
        }
        if (dateRegisteredColumn != null) {
            dateRegisteredColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getDateRegistered()));
        }
        if (statusColumn != null) {
            statusColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getStatus()));
        }

        if (memberTable != null) {
            memberTable.setItems(members);
            memberTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
                selectedMember = newVal;
                populateForm(newVal);
            });
        }
    }

    private void configureMembersDirectoryControls() {
        if (membersTable == null) {
            return;
        }
        if (membershipFilter != null) {
            membershipFilter.setItems(FXCollections.observableArrayList(
                    "All memberships", "Active plan", "Expired", "No membership"
            ));
            membershipFilter.getSelectionModel().selectFirst();
            membershipFilter.valueProperty().addListener((obs, oldVal, newVal) -> {
                currentPage = 1;
                applyDirectoryFilters();
            });
        }
        if (statusFilter != null) {
            statusFilter.setItems(FXCollections.observableArrayList(
                    "All statuses", Member.STATUS_ACTIVE, Member.STATUS_INACTIVE
            ));
            statusFilter.getSelectionModel().selectFirst();
            statusFilter.valueProperty().addListener((obs, oldVal, newVal) -> {
                currentPage = 1;
                applyDirectoryFilters();
            });
        }
        if (searchField != null) {
            searchField.textProperty().addListener((obs, oldVal, newVal) -> {
                currentPage = 1;
                applyDirectoryFilters();
            });
        }

        if (colMember != null) {
            colMember.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getFullName()));
        }
        if (colMemberId != null) {
            colMemberId.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getMemberCode()));
            configureCopyableColumn(colMemberId, "Member ID");
        }
        if (colContact != null) {
            colContact.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                    cell.getValue().getContactNumber() != null ? cell.getValue().getContactNumber() : "—"
            ));
            configureCopyableColumn(colContact, "Contact number");
        }
        if (colMembership != null) {
            colMembership.setCellValueFactory(cell -> new ReadOnlyStringWrapper(resolveMembershipPlanLabel(cell.getValue())));
        }
        if (colStatus != null) {
            colStatus.setCellValueFactory(cell -> new ReadOnlyStringWrapper(resolveMembershipOrMemberStatus(cell.getValue())));
            colStatus.setCellFactory(col -> new TableCell<>() {
                @Override
                protected void updateItem(String status, boolean empty) {
                    super.updateItem(status, empty);
                    if (empty || status == null) {
                        setGraphic(null);
                        setText(null);
                        return;
                    }
                    Label badge = new Label(status);
                    badge.getStyleClass().add(
                            Member.STATUS_ACTIVE.equalsIgnoreCase(status) ? "badge-active" : "badge-expired"
                    );
                    setGraphic(badge);
                    setText(null);
                }
            });
        }
        if (colValidThrough != null) {
            colValidThrough.setCellValueFactory(cell -> new ReadOnlyStringWrapper(resolveValidThrough(cell.getValue())));
        }
        if (colAction != null) {
            colAction.setCellFactory(col -> new TableCell<>() {
                private final Button viewBtn = new Button("View");
                private final Button editBtn = new Button("Edit");
                private final HBox box = new HBox(4, viewBtn, editBtn);

                {
                    viewBtn.getStyleClass().add("row-action-btn");
                    editBtn.getStyleClass().add("row-action-btn");
                    viewBtn.setOnAction(e -> {
                        Member m = getTableRow() != null ? getTableRow().getItem() : null;
                        if (m != null) {
                            openProfile(m);
                        }
                    });
                    editBtn.setOnAction(e -> {
                        Member m = getTableRow() != null ? getTableRow().getItem() : null;
                        if (m != null) {
                            appContext.setSelectedMember(m);
                            navigate(ViewRoute.EDIT_MEMBER);
                        }
                    });
                }

                @Override
                protected void updateItem(Void item, boolean empty) {
                    super.updateItem(item, empty);
                    setGraphic(empty ? null : box);
                }
            });
        }

        membersTable.setItems(pagedMembers);
        membersTable.setPlaceholder(new Label("No members match the current filter."));
        membersTable.setRowFactory(tv -> {
            TableRow<Member> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    openProfile(row.getItem());
                }
            });
            return row;
        });
        membersTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            selectedMember = newVal;
            if (newVal != null) {
                appContext.setSelectedMember(newVal);
            }
        });
    }

    private void refreshMembershipLookupCaches() throws SQLException {
        latestMembershipByMember.clear();
        plansById.clear();
        for (MembershipPlan plan : appContext.getMembershipService().getAllPlans()) {
            plansById.put(plan.getPlanId(), plan);
        }
        List<Membership> allMemberships = appContext.getMembershipService().getAllMemberships();
        allMemberships.sort(Comparator.comparingInt(Membership::getMembershipId).reversed());
        for (Membership m : allMemberships) {
            latestMembershipByMember.putIfAbsent(m.getMemberId(), m);
        }
    }

    private void applyDirectoryFilters() {
        String query = readText(searchField).toLowerCase(Locale.ROOT);
        String selectedPlanFilter = membershipFilter != null ? membershipFilter.getValue() : "All memberships";
        String selectedStatusFilter = statusFilter != null ? statusFilter.getValue() : "All statuses";

        List<Member> result = new ArrayList<>();
        int activeCount = 0;
        int expiredCount = 0;
        int pendingCount = 0;

        for (Member member : members) {
            Membership latest = latestMembershipByMember.get(member.getMemberId());
            if (latest == null) {
                pendingCount++;
            } else if (Membership.STATUS_ACTIVE.equals(latest.getStatus()) && !latest.checkExpiration()) {
                activeCount++;
            } else {
                expiredCount++;
            }

            if (!query.isEmpty()) {
                String name = member.getFullName() != null ? member.getFullName().toLowerCase(Locale.ROOT) : "";
                String code = member.getMemberCode() != null ? member.getMemberCode().toLowerCase(Locale.ROOT) : "";
                String contact = member.getContactNumber() != null ? member.getContactNumber().toLowerCase(Locale.ROOT) : "";
                if (!name.contains(query) && !code.contains(query) && !contact.contains(query)) {
                    continue;
                }
            }

            if ("Active plan".equals(selectedPlanFilter)) {
                if (latest == null || !Membership.STATUS_ACTIVE.equals(latest.getStatus()) || latest.checkExpiration()) {
                    continue;
                }
            } else if ("Expired".equals(selectedPlanFilter)) {
                if (latest == null || (!Membership.STATUS_EXPIRED.equals(latest.getStatus()) && !latest.checkExpiration())) {
                    continue;
                }
            } else if ("No membership".equals(selectedPlanFilter)) {
                if (latest != null) {
                    continue;
                }
            }

            if (selectedStatusFilter != null && !"All statuses".equals(selectedStatusFilter)) {
                if (!selectedStatusFilter.equalsIgnoreCase(member.getStatus())) {
                    continue;
                }
            }

            result.add(member);
        }

        filteredMembers = result;
        setLabel(totalMembersLabel, members.size() + (members.size() == 1 ? " member" : " members"));
        setLabel(statusBreakdownLabel, activeCount + " active  ·  " + expiredCount + " expired  ·  " + pendingCount + " no plan");
        updatePaginationView();
    }

    private void updatePaginationView() {
        int total = filteredMembers.size();
        int totalPages = computeTotalPages();
        if (currentPage > totalPages) {
            currentPage = totalPages;
        }
        int fromIndex = (currentPage - 1) * PAGE_SIZE;
        int toIndex = Math.min(fromIndex + PAGE_SIZE, total);
        if (total == 0) {
            pagedMembers.clear();
            setLabel(showingLabel, "Showing 0 of 0 members");
        } else {
            pagedMembers.setAll(filteredMembers.subList(fromIndex, toIndex));
            setLabel(showingLabel, "Showing " + (fromIndex + 1) + "–" + toIndex + " of " + total + " members");
        }

        updatePageButton(page1Btn, 1, totalPages);
        updatePageButton(page2Btn, 2, totalPages);
        updatePageButton(page3Btn, 3, totalPages);
        if (pageEllipsisLabel != null) {
            boolean showEllipsis = totalPages > 4;
            pageEllipsisLabel.setVisible(showEllipsis);
            pageEllipsisLabel.setManaged(showEllipsis);
        }
        if (lastPageBtn != null) {
            lastPageBtn.setText(String.valueOf(totalPages));
            lastPageBtn.setVisible(totalPages > 3);
            lastPageBtn.setManaged(totalPages > 3);
            setActivePageStyle(lastPageBtn, currentPage == totalPages && totalPages > 3);
        }
        if (prevPageBtn != null) {
            prevPageBtn.setDisable(currentPage <= 1);
        }
        if (nextPageBtn != null) {
            nextPageBtn.setDisable(currentPage >= totalPages);
        }
    }

    private void updatePageButton(Button btn, int pageNumber, int totalPages) {
        if (btn == null) {
            return;
        }
        boolean visible = pageNumber <= totalPages;
        btn.setVisible(visible);
        btn.setManaged(visible);
        btn.setText(String.valueOf(pageNumber));
        setActivePageStyle(btn, currentPage == pageNumber);
    }

    private static void setActivePageStyle(Button btn, boolean active) {
        if (btn == null) {
            return;
        }
        btn.getStyleClass().remove("page-btn-active");
        if (active) {
            btn.getStyleClass().add("page-btn-active");
        }
    }

    private int computeTotalPages() {
        return Math.max(1, (int) Math.ceil((double) filteredMembers.size() / PAGE_SIZE));
    }

    private void goToPage(int page) {
        int totalPages = computeTotalPages();
        currentPage = Math.max(1, Math.min(page, totalPages));
        updatePaginationView();
    }

    private String resolveMembershipPlanLabel(Member member) {
        Membership latest = latestMembershipByMember.get(member.getMemberId());
        if (latest == null) {
            return "None";
        }
        MembershipPlan plan = plansById.get(latest.getPlanId());
        return plan != null ? plan.getPlanName() : "Plan #" + latest.getPlanId();
    }

    private String resolveMembershipOrMemberStatus(Member member) {
        Membership latest = latestMembershipByMember.get(member.getMemberId());
        if (latest != null) {
            return latest.checkExpiration() ? Membership.STATUS_EXPIRED : latest.getStatus();
        }
        return member.getStatus();
    }

    private String resolveValidThrough(Member member) {
        Membership latest = latestMembershipByMember.get(member.getMemberId());
        return latest != null && latest.getEndDate() != null ? latest.getEndDate() : "—";
    }

    private void openProfile(Member member) {
        appContext.setSelectedMember(member);
        navigate(ViewRoute.MEMBER_PROFILE);
    }

    private boolean isEditOrProfileView() {
        return pageSubtitleLabel != null || headerNameLabel != null;
    }

    private Member resolveActiveMember() {
        Member candidate = appContext.getSelectedMember();
        if (candidate != null) {
            try {
                return appContext.getMemberService().getMemberById(candidate.getMemberId()).orElse(candidate);
            } catch (SQLException ignored) {
                return candidate;
            }
        }
        if (!members.isEmpty()) {
            Member first = members.getFirst();
            appContext.setSelectedMember(first);
            return first;
        }
        return null;
    }

    private void loadSelectedMemberDetails() {
        Member target = resolveActiveMember();
        if (target == null) {
            setLabel(pageSubtitleLabel, "No members available. Add a member first.");
            setLabel(headerNameLabel, "No member selected");
            setLabel(headerSubLabel, "Create or select a member from the Members directory.");
            setLabel(bannerNameLabel, "No member selected");
            updateCopyButtonVisibility(copyContactButton, null);
            updateCopyButtonVisibility(copyMemberIdButton, null);
            if (historyListBox != null) {
                historyListBox.getChildren().clear();
            }
            return;
        }

        Membership latestMembership = null;
        MembershipPlan latestPlan = null;
        try {
            List<Membership> subs = appContext.getMembershipService().getMembershipsByMember(target.getMemberId());
            if (!subs.isEmpty()) {
                latestMembership = subs.getFirst();
                latestPlan = appContext.getMembershipService().getPlanById(latestMembership.getPlanId()).orElse(null);
            }
        } catch (SQLException e) {
            showError(feedbackLabel, e);
        }

        // Populate EditMember.fxml controls
        if (pageSubtitleLabel != null) {
            setLabel(pageSubtitleLabel, "Update " + target.getFullName() + "'s contact details and member information.");
            populateForm(target);
            setText(recordStatusField, target.getStatus());
            if (latestMembership != null) {
                String planLabel = latestPlan != null ? latestPlan.getPlanName() : "Plan #" + latestMembership.getPlanId();
                String status = latestMembership.checkExpiration() ? Membership.STATUS_EXPIRED : latestMembership.getStatus();
                setLabel(currentPlanLabel, planLabel + " · " + status);
                setLabel(currentValidityLabel, "Valid through " + latestMembership.getEndDate());
                setLabel(currentRateLabel, "₱" + latestMembership.getTotalFee() + " total fee");
            } else {
                setLabel(currentPlanLabel, "No membership assigned");
                setLabel(currentValidityLabel, "Assign a plan in Memberships");
                setLabel(currentRateLabel, "—");
            }
        }

        // Populate MemberProfile.fxml controls
        if (headerNameLabel != null) {
            setLabel(headerNameLabel, target.getFullName());
            setLabel(headerSubLabel, "Member profile / " + target.getMemberCode());
            setLabel(bannerNameLabel, target.getFullName());
            setLabel(bannerMetaLabel, target.getMemberCode() + "  ·  Member since " + target.getDateRegistered());
            setLabel(fullNameValue, target.getFullName());
            String contact = target.getContactNumber();
            setLabel(contactValue, contact != null && !contact.isBlank() ? contact : "—");
            updateCopyButtonVisibility(copyContactButton, contact);
            setLabel(emailValue, target.getEmail() != null ? target.getEmail() : "—");
            String memberCode = target.getMemberCode();
            setLabel(memberIdValue, memberCode != null && !memberCode.isBlank() ? memberCode : "—");
            updateCopyButtonVisibility(copyMemberIdButton, memberCode);

            if (latestMembership != null) {
                boolean expired = latestMembership.checkExpiration();
                String effectiveStatus = expired ? Membership.STATUS_EXPIRED : latestMembership.getStatus();
                boolean isActiveBadge = Membership.STATUS_ACTIVE.equals(effectiveStatus);
                setLabel(membershipBadgeLabel, effectiveStatus + " membership");
                updateBadgeStyle(membershipBadgeLabel, isActiveBadge);
                String eyebrowText = latestPlan != null
                        ? latestPlan.getPlanName().toUpperCase(Locale.ROOT) + " MEMBERSHIP"
                        : "MEMBERSHIP";
                setLabel(membershipPlanEyebrow, eyebrowText);
                setLabel(membershipPriceLabel, "₱" + latestMembership.getTotalFee());
                setLabel(membershipPeriodLabel, latestMembership.getStartDate() + " – " + latestMembership.getEndDate());
            } else {
                setLabel(membershipBadgeLabel, "No membership");
                updateBadgeStyle(membershipBadgeLabel, false);
                setLabel(membershipPlanEyebrow, "MEMBERSHIP");
                setLabel(membershipPriceLabel, "₱0");
                setLabel(membershipPeriodLabel, "No active plan assigned");
            }
            populateProfileHistory(target);
        }
    }

    private static void updateBadgeStyle(Label badge, boolean active) {
        if (badge == null) {
            return;
        }
        badge.getStyleClass().removeAll("badge-active", "badge-expired");
        badge.getStyleClass().add(active ? "badge-active" : "badge-expired");
    }

    private record HistoryEntry(String sortKey, GridPane row) {
    }

    private void populateProfileHistory(Member member) {
        if (historyListBox == null) {
            return;
        }
        historyListBox.getChildren().clear();
        List<HistoryEntry> entries = new ArrayList<>();
        try {
            List<Attendance> attendances = appContext.getAttendanceService().getAttendanceByMember(member.getMemberId());
            for (Attendance a : attendances) {
                String statusText = Attendance.ACCESS_GRANTED.equals(a.getAccessResult())
                        ? "Access granted"
                        : "Denied: " + (a.getDenialReason() != null ? a.getDenialReason() : "");
                String note = a.getCheckOut() != null ? "Checked out " + a.getCheckOut() : "Gym visit";
                String sortKey = a.getCheckIn() != null ? a.getCheckIn() : "";
                entries.add(new HistoryEntry(sortKey, buildHistoryRow(a.getCheckIn(), "Check-in", statusText, note,
                        Attendance.ACCESS_GRANTED.equals(a.getAccessResult()))));
            }

            List<Membership> subs = appContext.getMembershipService().getMembershipsByMember(member.getMemberId());
            for (Membership sub : subs) {
                List<Payment> payments = appContext.getPaymentService().getPaymentsByMembership(sub.getMembershipId());
                for (Payment p : payments) {
                    String sortKey = p.getPaymentDate() != null ? p.getPaymentDate() : "";
                    entries.add(new HistoryEntry(sortKey, buildHistoryRow(p.getPaymentDate(),
                            "Payment · " + p.getPaymentCode(),
                            p.getStatus() + " ₱" + p.getAmount(), p.getPaymentMethod(),
                            Payment.STATUS_PAID.equals(p.getStatus()))));
                }
            }
        } catch (SQLException e) {
            showError(feedbackLabel, e);
        }

        if (entries.isEmpty()) {
            Label emptyLabel = new Label("No payment or attendance history recorded yet.");
            emptyLabel.getStyleClass().add("history-note");
            historyListBox.getChildren().add(emptyLabel);
            return;
        }

        entries.sort(Comparator.comparing(HistoryEntry::sortKey, Comparator.reverseOrder()));
        for (int i = 0; i < entries.size(); i++) {
            GridPane row = entries.get(i).row();
            if (i == entries.size() - 1) {
                row.getStyleClass().add("history-row-last");
            }
            historyListBox.getChildren().add(row);
        }
    }

    private GridPane buildHistoryRow(String time, String event, String status, String note, boolean ok) {
        GridPane grid = new GridPane();
        grid.getStyleClass().add("history-row");
        grid.setPadding(new Insets(12, 4, 12, 4));
        for (double width : new double[]{24, 28, 26, 22}) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(width);
            grid.getColumnConstraints().add(cc);
        }
        grid.getRowConstraints().add(new RowConstraints());

        Label timeLbl = new Label(time != null ? time : "—");
        timeLbl.getStyleClass().add("history-time");
        Label eventLbl = new Label(event);
        eventLbl.getStyleClass().add("history-event");
        Label statusLbl = new Label(status);
        statusLbl.getStyleClass().add(ok ? "history-status-ok" : "history-note");
        Label noteLbl = new Label(note != null ? note : "");
        noteLbl.getStyleClass().add("history-note");
        GridPane.setHalignment(noteLbl, HPos.RIGHT);

        grid.add(timeLbl, 0, 0);
        grid.add(eventLbl, 1, 0);
        grid.add(statusLbl, 2, 0);
        grid.add(noteLbl, 3, 0);
        return grid;
    }

    private void updateStatusFromSelection(String status) {
        try {
            Member target = requireSelectedMember();
            setMemberStatus(target.getMemberId(), status);
            showInfo(feedbackLabel, "Member " + target.getMemberCode() + " marked " + status + ".");
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    private Member requireSelectedMember() {
        Member target = memberTable != null
                ? memberTable.getSelectionModel().getSelectedItem()
                : (membersTable != null ? membersTable.getSelectionModel().getSelectedItem() : selectedMember);
        if (target == null) {
            throw new IllegalArgumentException("Please select a member first.");
        }
        return target;
    }

    private void populateForm(Member member) {
        if (member == null) {
            return;
        }
        setText(memberCodeField, member.getMemberCode());
        setText(fullNameField, member.getFullName());
        setText(contactNumberField, member.getContactNumber());
        setText(emailField, member.getEmail());
        if (statusComboBox != null) {
            statusComboBox.setValue(member.getStatus());
        }
    }

    @FXML
    public void handleCopyContact() {
        String value = contactValue != null ? contactValue.getText() : null;
        copyValueToClipboard("Contact number", value, copyContactButton, copyContactIcon);
    }

    @FXML
    public void handleCopyMemberId() {
        String value = memberIdValue != null ? memberIdValue.getText() : null;
        copyValueToClipboard("Member ID", value, copyMemberIdButton, copyMemberIdIcon);
    }

    private void configureCopyableColumn(TableColumn<Member, String> column, String fieldLabel) {
        column.setCellFactory(col -> new TableCell<>() {
            private final Label valueLabel = new Label();
            private final SVGPath icon = new SVGPath();
            private final Button copyButton = new Button();
            private final HBox box = new HBox(6, valueLabel, copyButton);

            {
                box.setAlignment(Pos.CENTER_LEFT);
                valueLabel.getStyleClass().add("copyable-value-label");
                valueLabel.setMinWidth(0);
                HBox.setHgrow(valueLabel, Priority.SOMETIMES);

                icon.setContent(COPY_ICON_PATH);
                icon.getStyleClass().add("copy-icon");
                icon.setScaleX(0.56);
                icon.setScaleY(0.56);

                copyButton.setGraphic(icon);
                copyButton.setFocusTraversable(false);
                copyButton.getStyleClass().add("copy-icon-btn");
                copyButton.setTooltip(new Tooltip("Copy " + fieldLabel.toLowerCase(Locale.ROOT)));
                copyButton.setOnAction(event -> {
                    copyValueToClipboard(fieldLabel, valueLabel.getText(), copyButton, icon);
                    event.consume();
                });
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                valueLabel.setText(item);
                boolean copyable = isCopyableValue(item);
                copyButton.setVisible(copyable);
                copyButton.setManaged(copyable);
                setGraphic(box);
                setText(null);
            }
        });
    }

    private void copyValueToClipboard(String fieldLabel, String value, Button triggerButton, SVGPath icon) {
        if (!isCopyableValue(value)) {
            return;
        }
        ClipboardContent content = new ClipboardContent();
        content.putString(value);
        Clipboard.getSystemClipboard().setContent(content);
        showInfo(feedbackLabel, "Copied " + fieldLabel + ": " + value);

        if (triggerButton != null && icon != null) {
            Object existing = triggerButton.getProperties().get("copyResetTimer");
            if (existing instanceof PauseTransition previous) {
                previous.stop();
            }
            icon.setContent(CHECK_ICON_PATH);
            if (!triggerButton.getStyleClass().contains("copy-icon-btn-copied")) {
                triggerButton.getStyleClass().add("copy-icon-btn-copied");
            }
            PauseTransition reset = new PauseTransition(Duration.seconds(1.2));
            reset.setOnFinished(e -> {
                icon.setContent(COPY_ICON_PATH);
                triggerButton.getStyleClass().remove("copy-icon-btn-copied");
            });
            triggerButton.getProperties().put("copyResetTimer", reset);
            reset.play();
        }
    }

    private static void updateCopyButtonVisibility(Button button, String value) {
        if (button != null) {
            boolean copyable = isCopyableValue(value);
            button.setVisible(copyable);
            button.setManaged(copyable);
        }
    }

    private static boolean isCopyableValue(String value) {
        return value != null && !value.isBlank() && !"—".equals(value.trim());
    }
}
