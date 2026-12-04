package com.group3.gymsync.controller;

import com.group3.gymsync.config.AppContext;
import com.group3.gymsync.model.Member;
import com.group3.gymsync.model.Membership;
import com.group3.gymsync.model.MembershipPlan;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.util.StringConverter;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * FXML-ready controller for managing membership plans and member subscriptions.
 */
public class MembershipController extends BaseController {
    private final ObservableList<MembershipPlan> plans = FXCollections.observableArrayList();
    private final ObservableList<Membership> memberships = FXCollections.observableArrayList();
    private final ObservableList<Member> activeMembers = FXCollections.observableArrayList();
    private final Map<Integer, Member> membersById = new HashMap<>();
    private final Map<Integer, MembershipPlan> plansById = new HashMap<>();

    private MembershipPlan selectedPlan;
    private Membership selectedMembership;

    @FXML
    private TextField planNameField;
    @FXML
    private TextField durationDaysField;
    @FXML
    private TextField standardFeeField;
    @FXML
    private TextField planDescriptionField;
    @FXML
    private ComboBox<String> planStatusComboBox;
    @FXML
    private TableView<MembershipPlan> planTable;
    @FXML
    private TableColumn<MembershipPlan, String> planNameColumn;
    @FXML
    private TableColumn<MembershipPlan, Integer> planDurationColumn;
    @FXML
    private TableColumn<MembershipPlan, Integer> planFeeColumn;
    @FXML
    private TableColumn<MembershipPlan, String> planStatusColumn;

    @FXML
    private ComboBox<Member> memberComboBox;
    @FXML
    private ComboBox<MembershipPlan> planComboBox;
    @FXML
    private DatePicker startDatePicker;
    @FXML
    private TextField customFeeField;
    @FXML
    private Label computedTotalFeeLabel;
    @FXML
    private TableView<Membership> membershipTable;
    @FXML
    private TableColumn<Membership, String> membershipCodeColumn;
    @FXML
    private TableColumn<Membership, Integer> membershipMemberIdColumn;
    @FXML
    private TableColumn<Membership, Integer> membershipPlanIdColumn;
    @FXML
    private TableColumn<Membership, String> startDateColumn;
    @FXML
    private TableColumn<Membership, String> endDateColumn;
    @FXML
    private TableColumn<Membership, Integer> totalFeeColumn;
    @FXML
    private TableColumn<Membership, String> membershipStatusColumn;
    @FXML
    private Label feedbackLabel;

    // Memberships.fxml fields
    @FXML
    private Label renewalsDueLabel;
    @FXML
    private TableView<Membership> registerTable;
    @FXML
    private TableColumn<Membership, String> colMember;
    @FXML
    private TableColumn<Membership, String> colPlan;
    @FXML
    private TableColumn<Membership, String> colStatus;
    @FXML
    private TableColumn<Membership, String> colValidThrough;
    @FXML
    private TableColumn<Membership, String> colFee;
    @FXML
    private TableColumn<Membership, Void> colAction;

    public MembershipController(AppContext appContext) {
        super(appContext);
    }

    @FXML
    public void initialize() {
        populateTopBarContext();
        configurePlanControls();
        configureMembershipControls();
        configureRegisterTable();
        handleRefresh();
    }

    public ObservableList<MembershipPlan> getPlans() {
        return plans;
    }

    public ObservableList<Membership> getMemberships() {
        return memberships;
    }

    public ObservableList<Member> getActiveMembers() {
        return activeMembers;
    }

    public void loadAll() throws SQLException {
        appContext.getMembershipService().refreshExpiredMemberships();
        plans.setAll(appContext.getMembershipService().getAllPlans());
        memberships.setAll(appContext.getMembershipService().getAllMemberships());
        activeMembers.setAll(appContext.getMemberService().getActiveMembers());

        membersById.clear();
        for (Member m : appContext.getMemberService().getAllMembers()) {
            membersById.put(m.getMemberId(), m);
        }
        plansById.clear();
        for (MembershipPlan p : plans) {
            plansById.put(p.getPlanId(), p);
        }
        updateRegisterSummary();
    }

    public MembershipPlan createPlan(String planName, int durationDays, int standardFee, String description)
            throws SQLException {
        MembershipPlan plan = appContext.getMembershipService().createPlan(
                planName, durationDays, standardFee, description
        );
        loadAll();
        return plan;
    }

    public MembershipPlan updatePlan(int planId, String planName, int durationDays, int standardFee,
                                     String description, String status) throws SQLException {
        MembershipPlan plan = appContext.getMembershipService().updatePlan(
                planId, planName, durationDays, standardFee, description, status
        );
        loadAll();
        return plan;
    }

    public Membership assignMembership(int memberId, int planId, String startDate, int customFee)
            throws SQLException {
        Membership created = appContext.getMembershipService().assignMembership(
                memberId, planId, startDate, customFee
        );
        loadAll();
        return created;
    }

    public Membership renewMembership(int membershipId, Integer newPlanId, int customFee) throws SQLException {
        Membership renewed = appContext.getMembershipService().renewMembership(
                membershipId, newPlanId, customFee
        );
        loadAll();
        return renewed;
    }

    public boolean suspendMembership(int membershipId) throws SQLException {
        boolean updated = appContext.getMembershipService().suspendMembership(membershipId);
        loadAll();
        return updated;
    }

    public boolean cancelMembership(int membershipId) throws SQLException {
        boolean updated = appContext.getMembershipService().cancelMembership(membershipId);
        loadAll();
        return updated;
    }

    public int refreshExpiredMemberships() throws SQLException {
        int expired = appContext.getMembershipService().refreshExpiredMemberships();
        loadAll();
        return expired;
    }

    @FXML
    public void handleRefresh() {
        populateTopBarContext();
        try {
            loadAll();
            setLabel(feedbackLabel, "");
        } catch (SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleAssignDailyPass() {
        openAssignPlanDialog("Daily", 1, 100, "Access for one calendar day.");
    }

    @FXML
    public void handleAssignMonthlyPlan() {
        openAssignPlanDialog("Monthly", 30, 1100, "30 consecutive days of gym access.");
    }

    @FXML
    public void handleCreatePlan() {
        try {
            MembershipPlan created = createPlan(
                    readText(planNameField),
                    parseRequiredInt(readText(durationDaysField), "Duration days"),
                    parseRequiredInt(readText(standardFeeField), "Standard fee"),
                    readText(planDescriptionField)
            );
            clearPlanForm();
            showInfo(feedbackLabel, "Created plan: " + created.getPlanName());
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleUpdatePlan() {
        try {
            MembershipPlan target = requireSelectedPlan();
            String status = planStatusComboBox != null && planStatusComboBox.getValue() != null
                    ? planStatusComboBox.getValue()
                    : target.getStatus();
            MembershipPlan updated = updatePlan(
                    target.getPlanId(),
                    readText(planNameField),
                    parseRequiredInt(readText(durationDaysField), "Duration days"),
                    parseRequiredInt(readText(standardFeeField), "Standard fee"),
                    readText(planDescriptionField),
                    status
            );
            showInfo(feedbackLabel, "Updated plan: " + updated.getPlanName());
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleAssignMembership() {
        try {
            Member member = memberComboBox != null ? memberComboBox.getValue() : null;
            MembershipPlan plan = planComboBox != null ? planComboBox.getValue() : null;
            if (member == null) {
                throw new IllegalArgumentException("Please select a member.");
            }
            if (plan == null) {
                throw new IllegalArgumentException("Please select a membership plan.");
            }
            String startDate = startDatePicker != null && startDatePicker.getValue() != null
                    ? startDatePicker.getValue().toString()
                    : LocalDate.now().toString();
            int customFee = parseOptionalIntOrZero(readText(customFeeField), "Custom fee");

            Membership created = assignMembership(member.getMemberId(), plan.getPlanId(), startDate, customFee);
            showInfo(feedbackLabel, "Assigned membership: " + created.getMembershipCode());
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleRenewMembership() {
        try {
            Membership target = requireSelectedMembership();
            MembershipPlan selectedComboPlan = planComboBox != null ? planComboBox.getValue() : null;
            Integer newPlanId = selectedComboPlan != null ? selectedComboPlan.getPlanId() : null;
            int customFee = parseOptionalIntOrZero(readText(customFeeField), "Custom fee");

            Membership renewed = renewMembership(target.getMembershipId(), newPlanId, customFee);
            showInfo(feedbackLabel, "Renewed membership: " + renewed.getMembershipCode());
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleSuspendMembership() {
        try {
            Membership target = requireSelectedMembership();
            suspendMembership(target.getMembershipId());
            showInfo(feedbackLabel, "Suspended membership: " + target.getMembershipCode());
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleCancelMembership() {
        try {
            Membership target = requireSelectedMembership();
            cancelMembership(target.getMembershipId());
            showInfo(feedbackLabel, "Cancelled membership: " + target.getMembershipCode());
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleRefreshExpired() {
        try {
            int count = refreshExpiredMemberships();
            showInfo(feedbackLabel, "Expired memberships updated: " + count);
        } catch (SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleClearForm() {
        clearPlanForm();
        selectedMembership = null;
        if (membershipTable != null) {
            membershipTable.getSelectionModel().clearSelection();
        }
        setText(customFeeField, "0");
        if (startDatePicker != null) {
            startDatePicker.setValue(LocalDate.now());
        }
        updateComputedTotalPreview();
    }

    private void openAssignPlanDialog(String defaultPlanName, int defaultDays, int defaultFee, String defaultDesc) {
        try {
            loadAll();
            if (activeMembers.isEmpty()) {
                showAlert(Alert.AlertType.INFORMATION, "No Active Members",
                        "No active members found",
                        "Create or activate a member first before assigning a membership.");
                return;
            }
            MembershipPlan plan = findOrCreatePlan(defaultPlanName, defaultDays, defaultFee, defaultDesc);

            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle("Assign " + plan.getPlanName() + " Membership");
            dialog.setHeaderText(plan.getPlanName() + " (" + plan.getDurationDays() + " days · ₱"
                    + plan.getStandardFee() + ")");

            ButtonType assignBtn = new ButtonType("Assign Membership", ButtonBar.ButtonData.OK_DONE);
            dialog.getDialogPane().getButtonTypes().addAll(assignBtn, ButtonType.CANCEL);

            ComboBox<Member> dialogMemberCombo = new ComboBox<>(activeMembers);
            dialogMemberCombo.setConverter(memberConverter());
            dialogMemberCombo.getSelectionModel().selectFirst();
            dialogMemberCombo.setMaxWidth(Double.MAX_VALUE);

            DatePicker dialogStartDate = new DatePicker(LocalDate.now());
            dialogStartDate.setMaxWidth(Double.MAX_VALUE);
            TextField dialogCustomFee = new TextField("0");
            Label totalPreview = new Label("₱" + plan.getStandardFee());
            totalPreview.getStyleClass().add("dialog-highlight-value");
            Node assignBtnNode = dialog.getDialogPane().lookupButton(assignBtn);

            dialogCustomFee.textProperty().addListener((obs, o, n) -> {
                try {
                    int custom = parseOptionalIntOrZero(n, "Custom fee");
                    int total = plan.getStandardFee() + custom;
                    if (total < 0) {
                        totalPreview.setText("Total cannot be negative");
                        if (assignBtnNode != null) {
                            assignBtnNode.setDisable(true);
                        }
                    } else {
                        totalPreview.setText("₱" + total);
                        if (assignBtnNode != null) {
                            assignBtnNode.setDisable(false);
                        }
                    }
                } catch (IllegalArgumentException ex) {
                    totalPreview.setText("Invalid fee");
                    if (assignBtnNode != null) {
                        assignBtnNode.setDisable(true);
                    }
                }
            });

            GridPane grid = createDialogGrid(120);
            grid.add(dialogFieldLabel("Member:"), 0, 0);
            grid.add(dialogMemberCombo, 1, 0);
            grid.add(dialogFieldLabel("Start date:"), 0, 1);
            grid.add(dialogStartDate, 1, 1);
            grid.add(dialogFieldLabel("Custom fee (₱):"), 0, 2);
            grid.add(dialogCustomFee, 1, 2);
            grid.add(dialogFieldLabel("Total due:"), 0, 3);
            grid.add(totalPreview, 1, 3);
            dialog.getDialogPane().setContent(grid);
            dialog.getDialogPane().setPrefWidth(430);
            styleDialog(dialog);

            Optional<ButtonType> result = dialog.showAndWait();
            if (result.isPresent() && result.get() == assignBtn) {
                Member chosenMember = dialogMemberCombo.getValue();
                if (chosenMember == null) {
                    throw new IllegalArgumentException("Please select a member.");
                }
                String start = dialogStartDate.getValue() != null
                        ? dialogStartDate.getValue().toString()
                        : LocalDate.now().toString();
                int custom = parseOptionalIntOrZero(dialogCustomFee.getText(), "Custom fee");
                Membership created = assignMembership(chosenMember.getMemberId(), plan.getPlanId(), start, custom);
                showInfo(feedbackLabel, "Assigned " + plan.getPlanName() + " (" + created.getMembershipCode()
                        + ") to " + chosenMember.getFullName() + ".");
            }
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    private MembershipPlan findOrCreatePlan(String planName, int durationDays, int standardFee, String description)
            throws SQLException {
        for (MembershipPlan plan : plans) {
            if (plan.getPlanName() != null && plan.getPlanName().equalsIgnoreCase(planName)) {
                return plan;
            }
        }
        return createPlan(planName, durationDays, standardFee, description);
    }

    private void configureRegisterTable() {
        if (registerTable == null) {
            return;
        }
        if (colMember != null) {
            colMember.setCellValueFactory(cell -> {
                Member m = membersById.get(cell.getValue().getMemberId());
                String label = m != null ? m.getFullName() + " (" + m.getMemberCode() + ")"
                        : "Member #" + cell.getValue().getMemberId();
                return new ReadOnlyStringWrapper(label);
            });
        }
        if (colPlan != null) {
            colPlan.setCellValueFactory(cell -> {
                MembershipPlan p = plansById.get(cell.getValue().getPlanId());
                return new ReadOnlyStringWrapper(p != null ? p.getPlanName() : "Plan #" + cell.getValue().getPlanId());
            });
        }
        if (colStatus != null) {
            colStatus.setCellValueFactory(cell -> {
                Membership m = cell.getValue();
                String status = m.checkExpiration() ? Membership.STATUS_EXPIRED : m.getStatus();
                return new ReadOnlyStringWrapper(status);
            });
            colStatus.setCellFactory(col -> new TableCell<>() {
                @Override
                protected void updateItem(String status, boolean empty) {
                    super.updateItem(status, empty);
                    getStyleClass().removeAll("status-active", "status-expiring", "status-expired");
                    if (empty || status == null) {
                        setText(null);
                        return;
                    }
                    setText(status);
                    if (Membership.STATUS_ACTIVE.equalsIgnoreCase(status)) {
                        getStyleClass().add("status-active");
                    } else if (Membership.STATUS_SUSPENDED.equalsIgnoreCase(status)) {
                        getStyleClass().add("status-expiring");
                    } else {
                        getStyleClass().add("status-expired");
                    }
                }
            });
        }
        if (colValidThrough != null) {
            colValidThrough.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getEndDate()));
        }
        if (colFee != null) {
            colFee.setCellValueFactory(cell -> new ReadOnlyStringWrapper("₱" + cell.getValue().getTotalFee()));
        }
        if (colAction != null) {
            colAction.setCellFactory(col -> new TableCell<>() {
                private final Button renewBtn = new Button("Renew");
                private final Button cancelBtn = new Button("Cancel");
                private final HBox box = new HBox(4, renewBtn, cancelBtn);

                {
                    renewBtn.getStyleClass().add("row-action-link");
                    cancelBtn.getStyleClass().add("row-action-link");
                    renewBtn.setOnAction(e -> {
                        Membership m = getTableRow() != null ? getTableRow().getItem() : null;
                        if (m == null) {
                            return;
                        }
                        try {
                            Membership renewed = renewMembership(m.getMembershipId(), null, 0);
                            showInfo(feedbackLabel, "Renewed " + renewed.getMembershipCode()
                                    + " through " + renewed.getEndDate() + ".");
                        } catch (IllegalArgumentException | SQLException ex) {
                            showError(feedbackLabel, ex);
                        }
                    });
                    cancelBtn.setOnAction(e -> {
                        Membership m = getTableRow() != null ? getTableRow().getItem() : null;
                        if (m == null) {
                            return;
                        }
                        boolean confirmed = confirmAction(
                                "Cancel Membership",
                                "Cancel " + m.getMembershipCode() + "?",
                                "Cancelled memberships cannot be renewed or used for gym check-in."
                        );
                        if (!confirmed) {
                            return;
                        }
                        try {
                            cancelMembership(m.getMembershipId());
                            showInfo(feedbackLabel, "Cancelled " + m.getMembershipCode() + ".");
                        } catch (IllegalArgumentException | SQLException ex) {
                            showError(feedbackLabel, ex);
                        }
                    });
                }

                @Override
                protected void updateItem(Void item, boolean empty) {
                    super.updateItem(item, empty);
                    Membership m = getTableRow() != null ? getTableRow().getItem() : null;
                    if (empty || m == null) {
                        setGraphic(null);
                    } else {
                        boolean cancelled = Membership.STATUS_CANCELLED.equals(m.getStatus());
                        renewBtn.setDisable(cancelled);
                        cancelBtn.setDisable(cancelled);
                        setGraphic(box);
                    }
                }
            });
        }
        registerTable.setItems(memberships);
        registerTable.setPlaceholder(new Label("No memberships assigned yet."));
        registerTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) ->
                selectedMembership = newVal);
    }

    private void updateRegisterSummary() {
        if (renewalsDueLabel == null) {
            return;
        }
        LocalDate today = LocalDate.now();
        LocalDate nextWeek = today.plusDays(7);
        long dueSoon = memberships.stream()
                .filter(m -> {
                    if (m.checkExpiration() || Membership.STATUS_EXPIRED.equals(m.getStatus())) {
                        return true;
                    }
                    if (!Membership.STATUS_ACTIVE.equals(m.getStatus()) || m.getEndDate() == null) {
                        return false;
                    }
                    try {
                        LocalDate end = LocalDate.parse(m.getEndDate());
                        return !end.isAfter(nextWeek);
                    } catch (Exception e) {
                        return false;
                    }
                })
                .count();
        renewalsDueLabel.setText(dueSoon + (dueSoon == 1 ? " renewal due soon" : " renewals due soon"));
    }

    private void configurePlanControls() {
        if (planStatusComboBox != null) {
            planStatusComboBox.setItems(FXCollections.observableArrayList(
                    MembershipPlan.STATUS_ACTIVE, MembershipPlan.STATUS_INACTIVE
            ));
            planStatusComboBox.getSelectionModel().select(MembershipPlan.STATUS_ACTIVE);
        }
        if (planNameColumn != null) {
            planNameColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getPlanName()));
        }
        if (planDurationColumn != null) {
            planDurationColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getDurationDays()));
        }
        if (planFeeColumn != null) {
            planFeeColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getStandardFee()));
        }
        if (planStatusColumn != null) {
            planStatusColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getStatus()));
        }
        if (planTable != null) {
            planTable.setItems(plans);
            planTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
                selectedPlan = newVal;
                populatePlanForm(newVal);
            });
        }
    }

    private void configureMembershipControls() {
        if (memberComboBox != null) {
            memberComboBox.setItems(activeMembers);
            memberComboBox.setConverter(memberConverter());
        }
        if (planComboBox != null) {
            planComboBox.setItems(plans);
            planComboBox.setConverter(new StringConverter<>() {
                @Override
                public String toString(MembershipPlan p) {
                    return p == null ? "" : p.getPlanName() + " (" + p.getDurationDays() + "d - " + p.getStandardFee() + ")";
                }

                @Override
                public MembershipPlan fromString(String s) {
                    return null;
                }
            });
            planComboBox.valueProperty().addListener((obs, oldVal, newVal) -> updateComputedTotalPreview());
        }
        if (startDatePicker != null) {
            startDatePicker.setValue(LocalDate.now());
        }
        if (customFeeField != null) {
            customFeeField.textProperty().addListener((obs, oldVal, newVal) -> updateComputedTotalPreview());
        }

        if (membershipCodeColumn != null) {
            membershipCodeColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getMembershipCode()));
        }
        if (membershipMemberIdColumn != null) {
            membershipMemberIdColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getMemberId()));
        }
        if (membershipPlanIdColumn != null) {
            membershipPlanIdColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getPlanId()));
        }
        if (startDateColumn != null) {
            startDateColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getStartDate()));
        }
        if (endDateColumn != null) {
            endDateColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getEndDate()));
        }
        if (totalFeeColumn != null) {
            totalFeeColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getTotalFee()));
        }
        if (membershipStatusColumn != null) {
            membershipStatusColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getStatus()));
        }
        if (membershipTable != null) {
            membershipTable.setItems(memberships);
            membershipTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) ->
                    selectedMembership = newVal);
        }
    }

    private static StringConverter<Member> memberConverter() {
        return new StringConverter<>() {
            @Override
            public String toString(Member m) {
                return m == null ? "" : m.getMemberCode() + " - " + m.getFullName();
            }

            @Override
            public Member fromString(String s) {
                return null;
            }
        };
    }

    private void updateComputedTotalPreview() {
        if (computedTotalFeeLabel == null || planComboBox == null || planComboBox.getValue() == null) {
            return;
        }
        try {
            int custom = parseOptionalIntOrZero(readText(customFeeField), "Custom fee");
            int total = planComboBox.getValue().getStandardFee() + custom;
            computedTotalFeeLabel.setText(String.valueOf(total));
        } catch (IllegalArgumentException e) {
            computedTotalFeeLabel.setText("-");
        }
    }

    private void populatePlanForm(MembershipPlan plan) {
        if (plan == null) {
            return;
        }
        setText(planNameField, plan.getPlanName());
        setText(durationDaysField, String.valueOf(plan.getDurationDays()));
        setText(standardFeeField, String.valueOf(plan.getStandardFee()));
        setText(planDescriptionField, plan.getDescription());
        if (planStatusComboBox != null) {
            planStatusComboBox.setValue(plan.getStatus());
        }
    }

    private void clearPlanForm() {
        selectedPlan = null;
        if (planTable != null) {
            planTable.getSelectionModel().clearSelection();
        }
        setText(planNameField, "");
        setText(durationDaysField, "");
        setText(standardFeeField, "");
        setText(planDescriptionField, "");
        if (planStatusComboBox != null) {
            planStatusComboBox.getSelectionModel().select(MembershipPlan.STATUS_ACTIVE);
        }
    }

    private MembershipPlan requireSelectedPlan() {
        MembershipPlan target = planTable != null ? planTable.getSelectionModel().getSelectedItem() : selectedPlan;
        if (target == null) {
            throw new IllegalArgumentException("Please select a membership plan first.");
        }
        return target;
    }

    private Membership requireSelectedMembership() {
        Membership target = membershipTable != null
                ? membershipTable.getSelectionModel().getSelectedItem()
                : (registerTable != null ? registerTable.getSelectionModel().getSelectedItem() : selectedMembership);
        if (target == null) {
            throw new IllegalArgumentException("Please select a membership first.");
        }
        return target;
    }
}
