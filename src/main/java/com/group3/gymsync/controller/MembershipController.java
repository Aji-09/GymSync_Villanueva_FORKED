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
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

import java.sql.SQLException;
import java.time.LocalDate;

/**
 * FXML-ready controller for managing membership plans and member subscriptions.
 */
public class MembershipController extends BaseController {
    private final ObservableList<MembershipPlan> plans = FXCollections.observableArrayList();
    private final ObservableList<Membership> memberships = FXCollections.observableArrayList();
    private final ObservableList<Member> activeMembers = FXCollections.observableArrayList();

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

    public MembershipController(AppContext appContext) {
        super(appContext);
    }

    @FXML
    public void initialize() {
        configurePlanControls();
        configureMembershipControls();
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
        plans.setAll(appContext.getMembershipService().getAllPlans());
        memberships.setAll(appContext.getMembershipService().getAllMemberships());
        activeMembers.setAll(appContext.getMemberService().getActiveMembers());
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
        try {
            loadAll();
            setLabel(feedbackLabel, "");
        } catch (SQLException e) {
            showError(feedbackLabel, e);
        }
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
            memberComboBox.setConverter(new StringConverter<>() {
                @Override
                public String toString(Member m) {
                    return m == null ? "" : m.getMemberCode() + " - " + m.getFullName();
                }

                @Override
                public Member fromString(String s) {
                    return null;
                }
            });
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
                : selectedMembership;
        if (target == null) {
            throw new IllegalArgumentException("Please select a membership first.");
        }
        return target;
    }
}
