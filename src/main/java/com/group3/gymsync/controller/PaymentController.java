package com.group3.gymsync.controller;

import com.group3.gymsync.config.AppContext;
import com.group3.gymsync.model.Member;
import com.group3.gymsync.model.Membership;
import com.group3.gymsync.model.MembershipPlan;
import com.group3.gymsync.model.Payment;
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
import javafx.scene.control.ContextMenu;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.util.StringConverter;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * FXML-ready controller for recording cash/card/pending payments, refunds, voids, and balances.
 */
public class PaymentController extends BaseController {
    private final ObservableList<Payment> payments = FXCollections.observableArrayList();
    private final ObservableList<Payment> filteredPayments = FXCollections.observableArrayList();
    private final ObservableList<Membership> memberships = FXCollections.observableArrayList();
    private final Map<Integer, Membership> membershipsById = new HashMap<>();
    private final Map<Integer, Member> membersById = new HashMap<>();
    private final Map<Integer, MembershipPlan> plansById = new HashMap<>();
    private Payment selectedPayment;

    // Legacy form fields
    @FXML
    private ComboBox<Membership> membershipComboBox;
    @FXML
    private TextField amountField;
    @FXML
    private ComboBox<String> paymentMethodComboBox;
    @FXML
    private TextField amountReceivedField;
    @FXML
    private Label changeAmountLabel;
    @FXML
    private Label remainingBalanceLabel;
    @FXML
    private DatePicker paymentDatePicker;
    @FXML
    private DatePicker filterStartDatePicker;
    @FXML
    private DatePicker filterEndDatePicker;
    @FXML
    private TableView<Payment> paymentTable;
    @FXML
    private TableColumn<Payment, String> paymentCodeColumn;
    @FXML
    private TableColumn<Payment, Integer> membershipIdColumn;
    @FXML
    private TableColumn<Payment, Integer> amountColumn;
    @FXML
    private TableColumn<Payment, String> methodColumn;
    @FXML
    private TableColumn<Payment, Integer> amountReceivedColumn;
    @FXML
    private TableColumn<Payment, Integer> changeAmountColumn;
    @FXML
    private TableColumn<Payment, String> paymentDateColumn;
    @FXML
    private TableColumn<Payment, String> statusColumn;
    @FXML
    private Label feedbackLabel;

    // Payments.fxml fields
    @FXML
    private Label collectedTodayLabel;
    @FXML
    private Label collectedSubLabel;
    @FXML
    private Label revenueMonthLabel;
    @FXML
    private Label pendingPaymentsLabel;
    @FXML
    private Label paymentSuccessLabel;
    @FXML
    private TextField searchField;
    @FXML
    private ComboBox<String> dateFilter;
    @FXML
    private ComboBox<String> statusFilter;
    @FXML
    private TableView<Payment> paymentsTable;
    @FXML
    private TableColumn<Payment, String> colPaymentId;
    @FXML
    private TableColumn<Payment, String> colMember;
    @FXML
    private TableColumn<Payment, String> colMembership;
    @FXML
    private TableColumn<Payment, String> colAmount;
    @FXML
    private TableColumn<Payment, String> colMethod;
    @FXML
    private TableColumn<Payment, String> colStatus;
    @FXML
    private TableColumn<Payment, String> colTime;
    @FXML
    private TableColumn<Payment, Void> colAction;
    @FXML
    private Label tableSummaryLabel;
    @FXML
    private Label awaitingLabel;

    public PaymentController(AppContext appContext) {
        super(appContext);
    }

    @FXML
    public void initialize() {
        populateTopBarContext();
        configureLegacyControls();
        configurePaymentsViewControls();
        handleRefresh();
    }

    public ObservableList<Payment> getPayments() {
        return payments;
    }

    public ObservableList<Membership> getMemberships() {
        return memberships;
    }

    public void loadAll() throws SQLException {
        payments.setAll(appContext.getPaymentService().getAllPayments());
        memberships.setAll(appContext.getMembershipService().getAllMemberships());

        membershipsById.clear();
        for (Membership m : memberships) {
            membershipsById.put(m.getMembershipId(), m);
        }
        membersById.clear();
        for (Member m : appContext.getMemberService().getAllMembers()) {
            membersById.put(m.getMemberId(), m);
        }
        plansById.clear();
        for (MembershipPlan p : appContext.getMembershipService().getAllPlans()) {
            plansById.put(p.getPlanId(), p);
        }

        if (paymentsTable != null) {
            applyPaymentFilters();
            updatePaymentStats();
        }
    }

    public Payment recordPayment(int membershipId, int amount, String method,
                                 Integer amountReceived, String paymentDate) throws SQLException {
        Payment recorded;
        if (Payment.METHOD_CASH.equals(method)) {
            if (amountReceived == null) {
                throw new IllegalArgumentException("Amount received is required for cash payments.");
            }
            recorded = appContext.getPaymentService().recordCashPayment(
                    membershipId, amount, amountReceived, paymentDate
            );
        } else if (Payment.METHOD_CARD.equals(method)) {
            recorded = appContext.getPaymentService().recordCardPayment(membershipId, amount, paymentDate);
        } else {
            throw new IllegalArgumentException("Payment method must be 'Cash' or 'Card'.");
        }
        loadAll();
        return recorded;
    }

    public Payment recordPendingPayment(int membershipId, int amount, String method, String paymentDate)
            throws SQLException {
        Payment pending = appContext.getPaymentService().recordPendingPayment(
                membershipId, amount, method, paymentDate
        );
        loadAll();
        return pending;
    }

    public boolean markAsPaid(int paymentId) throws SQLException {
        boolean updated = appContext.getPaymentService().markAsPaid(paymentId);
        loadAll();
        return updated;
    }

    public boolean voidPayment(int paymentId) throws SQLException {
        boolean updated = appContext.getPaymentService().voidPayment(paymentId);
        loadAll();
        return updated;
    }

    public boolean refundPayment(int paymentId) throws SQLException {
        boolean updated = appContext.getPaymentService().refundPayment(paymentId);
        loadAll();
        return updated;
    }

    public int getRemainingBalance(int membershipId) throws SQLException {
        return appContext.getPaymentService().getRemainingBalanceForMembership(membershipId);
    }

    public List<Payment> filterByDateRange(String startDate, String endDate) throws SQLException {
        List<Payment> filtered = appContext.getPaymentService().getPaymentsByDateRange(startDate, endDate);
        payments.setAll(filtered);
        return filtered;
    }

    @FXML
    public void handleRefresh() {
        populateTopBarContext();
        try {
            loadAll();
            refreshSelectedMembershipBalance();
            setLabel(feedbackLabel, "");
        } catch (SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleStartTransaction() {
        openRecordPaymentDialog();
    }

    @FXML
    public void handleRecordPayment() {
        if (membershipComboBox == null) {
            openRecordPaymentDialog();
            return;
        }
        try {
            Membership membership = requireSelectedMembership();
            int amount = parseRequiredInt(readText(amountField), "Amount");
            String method = requirePaymentMethod();
            String date = paymentDatePicker != null && paymentDatePicker.getValue() != null
                    ? paymentDatePicker.getValue().toString()
                    : LocalDate.now().toString();
            Integer received = Payment.METHOD_CASH.equals(method)
                    ? parseRequiredInt(readText(amountReceivedField), "Amount received")
                    : null;

            Payment recorded = recordPayment(membership.getMembershipId(), amount, method, received, date);
            refreshSelectedMembershipBalance();
            showInfo(feedbackLabel, "Recorded payment: " + recorded.getPaymentCode());
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleRecordPendingPayment() {
        try {
            Membership membership = requireSelectedMembership();
            int amount = parseRequiredInt(readText(amountField), "Amount");
            String method = requirePaymentMethod();
            String date = paymentDatePicker != null && paymentDatePicker.getValue() != null
                    ? paymentDatePicker.getValue().toString()
                    : LocalDate.now().toString();

            Payment recorded = recordPendingPayment(membership.getMembershipId(), amount, method, date);
            showInfo(feedbackLabel, "Recorded pending payment: " + recorded.getPaymentCode());
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleMarkAsPaid() {
        try {
            Payment target = requireSelectedPayment();
            markAsPaid(target.getPaymentId());
            refreshSelectedMembershipBalance();
            showInfo(feedbackLabel, "Marked payment paid: " + target.getPaymentCode());
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleVoidPayment() {
        try {
            Payment target = requireSelectedPayment();
            voidPayment(target.getPaymentId());
            refreshSelectedMembershipBalance();
            showInfo(feedbackLabel, "Voided payment: " + target.getPaymentCode());
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleRefundPayment() {
        try {
            Payment target = requireSelectedPayment();
            refundPayment(target.getPaymentId());
            refreshSelectedMembershipBalance();
            showInfo(feedbackLabel, "Refunded payment: " + target.getPaymentCode());
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleFilterByDateRange() {
        try {
            if (filterStartDatePicker == null || filterStartDatePicker.getValue() == null
                    || filterEndDatePicker == null || filterEndDatePicker.getValue() == null) {
                throw new IllegalArgumentException("Both start and end dates are required.");
            }
            filterByDateRange(
                    filterStartDatePicker.getValue().toString(),
                    filterEndDatePicker.getValue().toString()
            );
            setLabel(feedbackLabel, "");
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleClearFilter() {
        if (filterStartDatePicker != null) {
            filterStartDatePicker.setValue(null);
        }
        if (filterEndDatePicker != null) {
            filterEndDatePicker.setValue(null);
        }
        handleRefresh();
    }

    @FXML
    public void handleClearForm() {
        selectedPayment = null;
        if (paymentTable != null) {
            paymentTable.getSelectionModel().clearSelection();
        }
        setText(amountField, "");
        setText(amountReceivedField, "");
        setLabel(changeAmountLabel, "0");
        if (paymentDatePicker != null) {
            paymentDatePicker.setValue(LocalDate.now());
        }
    }

    private void openRecordPaymentDialog() {
        try {
            loadAll();
            if (memberships.isEmpty()) {
                showAlert(Alert.AlertType.INFORMATION, "No Memberships",
                        "No memberships available",
                        "Assign a membership to a member before recording a payment.");
                return;
            }

            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle("Record Payment");
            dialog.setHeaderText("Record a cash, card, or pending payment");

            ButtonType saveBtn = new ButtonType("Save Payment", ButtonBar.ButtonData.OK_DONE);
            dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

            ComboBox<Membership> dialogMembershipCombo = new ComboBox<>(memberships);
            dialogMembershipCombo.setConverter(new StringConverter<>() {
                @Override
                public String toString(Membership m) {
                    if (m == null) {
                        return "";
                    }
                    return m.getMembershipCode() + " · " + resolveMemberName(m.getMemberId())
                            + " (Fee: ₱" + m.getTotalFee() + ")";
                }

                @Override
                public Membership fromString(String s) {
                    return null;
                }
            });
            dialogMembershipCombo.setMaxWidth(Double.MAX_VALUE);
            dialogMembershipCombo.getSelectionModel().selectFirst();

            TextField dialogAmountField = new TextField();
            ComboBox<String> dialogMethodCombo = new ComboBox<>(FXCollections.observableArrayList(
                    Payment.METHOD_CASH, Payment.METHOD_CARD
            ));
            dialogMethodCombo.setMaxWidth(Double.MAX_VALUE);
            dialogMethodCombo.getSelectionModel().select(Payment.METHOD_CASH);

            ComboBox<String> dialogStatusCombo = new ComboBox<>(FXCollections.observableArrayList(
                    Payment.STATUS_PAID, Payment.STATUS_PENDING
            ));
            dialogStatusCombo.setMaxWidth(Double.MAX_VALUE);
            dialogStatusCombo.getSelectionModel().select(Payment.STATUS_PAID);

            TextField dialogReceivedField = new TextField();
            Label dialogChangeLabel = new Label("₱0");
            dialogChangeLabel.getStyleClass().add("dialog-highlight-value");
            Label dialogBalanceLabel = new Label("₱0");
            dialogBalanceLabel.getStyleClass().add("dialog-amber-value");
            DatePicker dialogDatePicker = new DatePicker(LocalDate.now());
            dialogDatePicker.setMaxWidth(Double.MAX_VALUE);
            Node saveBtnNode = dialog.getDialogPane().lookupButton(saveBtn);

            Runnable updateBalanceAndPrefill = () -> {
                Membership selected = dialogMembershipCombo.getValue();
                if (selected == null) {
                    return;
                }
                try {
                    int balance = getRemainingBalance(selected.getMembershipId());
                    dialogBalanceLabel.setText("₱" + balance);
                    if (balance > 0) {
                        dialogAmountField.setText(String.valueOf(balance));
                        dialogReceivedField.setText(String.valueOf(balance));
                    } else {
                        dialogAmountField.setText(String.valueOf(selected.getTotalFee()));
                        dialogReceivedField.setText(String.valueOf(selected.getTotalFee()));
                    }
                } catch (SQLException ignored) {
                    dialogBalanceLabel.setText("—");
                }
            };

            Runnable updateDialogChange = () -> {
                boolean isCashPaid = Payment.METHOD_CASH.equals(dialogMethodCombo.getValue())
                        && Payment.STATUS_PAID.equals(dialogStatusCombo.getValue());
                dialogReceivedField.setDisable(!isCashPaid);
                boolean valid = false;
                try {
                    int amt = parseRequiredInt(dialogAmountField.getText(), "Amount");
                    if (amt <= 0) {
                        dialogChangeLabel.setText("Amount must be > 0");
                    } else if (!isCashPaid) {
                        dialogChangeLabel.setText("—");
                        valid = true;
                    } else {
                        int rec = parseRequiredInt(dialogReceivedField.getText(), "Amount received");
                        if (rec < amt) {
                            dialogChangeLabel.setText("Insufficient cash");
                        } else {
                            dialogChangeLabel.setText("₱" + (rec - amt));
                            valid = true;
                        }
                    }
                } catch (IllegalArgumentException ex) {
                    dialogChangeLabel.setText("—");
                }
                if (saveBtnNode != null) {
                    saveBtnNode.setDisable(!valid);
                }
            };

            dialogMembershipCombo.valueProperty().addListener((obs, o, n) -> updateBalanceAndPrefill.run());
            dialogMethodCombo.valueProperty().addListener((obs, o, n) -> updateDialogChange.run());
            dialogStatusCombo.valueProperty().addListener((obs, o, n) -> updateDialogChange.run());
            dialogAmountField.textProperty().addListener((obs, o, n) -> updateDialogChange.run());
            dialogReceivedField.textProperty().addListener((obs, o, n) -> updateDialogChange.run());

            updateBalanceAndPrefill.run();
            updateDialogChange.run();

            GridPane grid = createDialogGrid(148);
            grid.add(dialogFieldLabel("Membership:"), 0, 0);
            grid.add(dialogMembershipCombo, 1, 0);
            grid.add(dialogFieldLabel("Remaining balance:"), 0, 1);
            grid.add(dialogBalanceLabel, 1, 1);
            grid.add(dialogFieldLabel("Amount (₱):"), 0, 2);
            grid.add(dialogAmountField, 1, 2);
            grid.add(dialogFieldLabel("Method:"), 0, 3);
            grid.add(dialogMethodCombo, 1, 3);
            grid.add(dialogFieldLabel("Payment status:"), 0, 4);
            grid.add(dialogStatusCombo, 1, 4);
            grid.add(dialogFieldLabel("Amount received (₱):"), 0, 5);
            grid.add(dialogReceivedField, 1, 5);
            grid.add(dialogFieldLabel("Change:"), 0, 6);
            grid.add(dialogChangeLabel, 1, 6);
            grid.add(dialogFieldLabel("Date:"), 0, 7);
            grid.add(dialogDatePicker, 1, 7);
            dialog.getDialogPane().setContent(grid);
            dialog.getDialogPane().setPrefWidth(460);
            styleDialog(dialog);

            Optional<ButtonType> result = dialog.showAndWait();
            if (result.isPresent() && result.get() == saveBtn) {
                Membership chosen = dialogMembershipCombo.getValue();
                if (chosen == null) {
                    throw new IllegalArgumentException("Please select a membership.");
                }
                int amt = parseRequiredInt(dialogAmountField.getText(), "Amount");
                String method = dialogMethodCombo.getValue();
                String status = dialogStatusCombo.getValue();
                String date = dialogDatePicker.getValue() != null
                        ? dialogDatePicker.getValue().toString()
                        : LocalDate.now().toString();

                Payment created;
                if (Payment.STATUS_PENDING.equals(status)) {
                    created = recordPendingPayment(chosen.getMembershipId(), amt, method, date);
                } else {
                    Integer received = Payment.METHOD_CASH.equals(method)
                            ? parseRequiredInt(dialogReceivedField.getText(), "Amount received")
                            : null;
                    created = recordPayment(chosen.getMembershipId(), amt, method, received, date);
                }
                showInfo(feedbackLabel, "Recorded " + created.getStatus().toLowerCase(Locale.ROOT)
                        + " payment: " + created.getPaymentCode());
            }
        } catch (IllegalArgumentException | SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    private void configurePaymentsViewControls() {
        if (paymentsTable == null) {
            return;
        }
        if (dateFilter != null) {
            dateFilter.setItems(FXCollections.observableArrayList(
                    "All dates", "Today", "This month"
            ));
            dateFilter.getSelectionModel().selectFirst();
            dateFilter.valueProperty().addListener((obs, o, n) -> applyPaymentFilters());
        }
        if (statusFilter != null) {
            statusFilter.setItems(FXCollections.observableArrayList(
                    "All statuses",
                    Payment.STATUS_PAID,
                    Payment.STATUS_PENDING,
                    Payment.STATUS_VOIDED,
                    Payment.STATUS_REFUNDED
            ));
            statusFilter.getSelectionModel().selectFirst();
            statusFilter.valueProperty().addListener((obs, o, n) -> applyPaymentFilters());
        }
        if (searchField != null) {
            searchField.textProperty().addListener((obs, o, n) -> applyPaymentFilters());
        }

        if (colPaymentId != null) {
            colPaymentId.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getPaymentCode()));
            colPaymentId.setCellFactory(col -> styledCell("payment-id-cell"));
        }
        if (colMember != null) {
            colMember.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                    resolveMemberNameForPayment(cell.getValue())
            ));
            colMember.setCellFactory(col -> styledCell("member-name-cell"));
        }
        if (colMembership != null) {
            colMembership.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                    resolvePlanLabelForPayment(cell.getValue())
            ));
            colMembership.setCellFactory(col -> styledCell("muted-cell"));
        }
        if (colAmount != null) {
            colAmount.setCellValueFactory(cell -> new ReadOnlyStringWrapper("₱" + cell.getValue().getAmount()));
        }
        if (colMethod != null) {
            colMethod.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getPaymentMethod()));
        }
        if (colStatus != null) {
            colStatus.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getStatus()));
            colStatus.setCellFactory(col -> new TableCell<>() {
                @Override
                protected void updateItem(String status, boolean empty) {
                    super.updateItem(status, empty);
                    getStyleClass().removeAll("status-paid-cell", "status-pending-cell", "muted-cell");
                    if (empty || status == null) {
                        setText(null);
                        return;
                    }
                    setText(status);
                    if (Payment.STATUS_PAID.equalsIgnoreCase(status)) {
                        getStyleClass().add("status-paid-cell");
                    } else if (Payment.STATUS_PENDING.equalsIgnoreCase(status)) {
                        getStyleClass().add("status-pending-cell");
                    } else {
                        getStyleClass().add("muted-cell");
                    }
                }
            });
        }
        if (colTime != null) {
            colTime.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getPaymentDate()));
            colTime.setCellFactory(col -> styledCell("muted-cell"));
        }
        if (colAction != null) {
            colAction.setCellFactory(col -> new TableCell<>() {
                private final Button payBtn = new Button("Pay");
                private final Button refundBtn = new Button("Refund");
                private final Button voidBtn = new Button("Void");
                private final HBox box = new HBox(4);

                {
                    payBtn.getStyleClass().add("row-action-link");
                    refundBtn.getStyleClass().add("row-action-link");
                    voidBtn.getStyleClass().add("row-action-link");
                    payBtn.setOnAction(e -> {
                        Payment p = getTableRow() != null ? getTableRow().getItem() : null;
                        if (p == null) {
                            return;
                        }
                        try {
                            markAsPaid(p.getPaymentId());
                            showInfo(feedbackLabel, "Marked payment paid: " + p.getPaymentCode());
                        } catch (IllegalArgumentException | SQLException ex) {
                            showError(feedbackLabel, ex);
                        }
                    });
                    refundBtn.setOnAction(e -> {
                        Payment p = getTableRow() != null ? getTableRow().getItem() : null;
                        if (p == null) {
                            return;
                        }
                        try {
                            refundPayment(p.getPaymentId());
                            showInfo(feedbackLabel, "Refunded payment: " + p.getPaymentCode());
                        } catch (IllegalArgumentException | SQLException ex) {
                            showError(feedbackLabel, ex);
                        }
                    });
                    voidBtn.setOnAction(e -> {
                        Payment p = getTableRow() != null ? getTableRow().getItem() : null;
                        if (p == null) {
                            return;
                        }
                        try {
                            voidPayment(p.getPaymentId());
                            showInfo(feedbackLabel, "Voided payment: " + p.getPaymentCode());
                        } catch (IllegalArgumentException | SQLException ex) {
                            showError(feedbackLabel, ex);
                        }
                    });
                }

                @Override
                protected void updateItem(Void item, boolean empty) {
                    super.updateItem(item, empty);
                    Payment p = getTableRow() != null ? getTableRow().getItem() : null;
                    if (empty || p == null) {
                        setGraphic(null);
                        return;
                    }
                    box.getChildren().clear();
                    if (Payment.STATUS_PENDING.equals(p.getStatus())) {
                        box.getChildren().addAll(payBtn, voidBtn);
                    } else if (Payment.STATUS_PAID.equals(p.getStatus())) {
                        box.getChildren().addAll(refundBtn, voidBtn);
                    }
                    setGraphic(box.getChildren().isEmpty() ? null : box);
                }
            });
        }

        ContextMenu rowMenu = new ContextMenu();
        MenuItem markPaidItem = new MenuItem("Mark as Paid");
        markPaidItem.setOnAction(e -> handleMarkAsPaid());
        MenuItem refundItem = new MenuItem("Refund Payment");
        refundItem.setOnAction(e -> handleRefundPayment());
        MenuItem voidItem = new MenuItem("Void Payment");
        voidItem.setOnAction(e -> handleVoidPayment());
        rowMenu.getItems().addAll(markPaidItem, refundItem, voidItem);
        paymentsTable.setContextMenu(rowMenu);
        paymentsTable.setItems(filteredPayments);
        paymentsTable.setPlaceholder(new Label("No payments match the current filter."));
        paymentsTable.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> selectedPayment = n);
    }

    private static TableCell<Payment, String> styledCell(String styleClass) {
        return new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().remove(styleClass);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    getStyleClass().add(styleClass);
                }
            }
        };
    }

    private void applyPaymentFilters() {
        String query = readText(searchField).toLowerCase(Locale.ROOT);
        String selectedDate = dateFilter != null ? dateFilter.getValue() : "All dates";
        String selectedStatus = statusFilter != null ? statusFilter.getValue() : "All statuses";
        String todayStr = LocalDate.now().toString();
        String monthPrefix = todayStr.substring(0, 7);

        List<Payment> matches = new ArrayList<>();
        long collected = 0;
        for (Payment p : payments) {
            if (!query.isEmpty()) {
                String code = p.getPaymentCode() != null ? p.getPaymentCode().toLowerCase(Locale.ROOT) : "";
                String memberName = resolveMemberNameForPayment(p).toLowerCase(Locale.ROOT);
                if (!code.contains(query) && !memberName.contains(query)) {
                    continue;
                }
            }
            if ("Today".equals(selectedDate) && !todayStr.equals(p.getPaymentDate())) {
                continue;
            }
            if ("This month".equals(selectedDate)
                    && (p.getPaymentDate() == null || !p.getPaymentDate().startsWith(monthPrefix))) {
                continue;
            }
            if (selectedStatus != null && !"All statuses".equals(selectedStatus)
                    && !selectedStatus.equalsIgnoreCase(p.getStatus())) {
                continue;
            }
            matches.add(p);
            if (Payment.STATUS_PAID.equals(p.getStatus())) {
                collected += p.getAmount();
            }
        }
        filteredPayments.setAll(matches);
        setLabel(tableSummaryLabel, matches.size() + (matches.size() == 1 ? " payment" : " payments")
                + "  ·  Total collected ₱" + collected);
    }

    private void updatePaymentStats() {
        String todayStr = LocalDate.now().toString();
        String monthPrefix = todayStr.substring(0, 7);

        long collectedToday = 0;
        int paidTodayCount = 0;
        int processedTodayCount = 0;
        long revenueMonth = 0;
        long pendingTotal = 0;
        List<String> awaitingParts = new ArrayList<>();

        for (Payment p : payments) {
            boolean isToday = todayStr.equals(p.getPaymentDate());
            boolean isThisMonth = p.getPaymentDate() != null && p.getPaymentDate().startsWith(monthPrefix);

            if (Payment.STATUS_PAID.equals(p.getStatus())) {
                if (isToday) {
                    collectedToday += p.getAmount();
                    paidTodayCount++;
                    processedTodayCount++;
                }
                if (isThisMonth) {
                    revenueMonth += p.getAmount();
                }
            } else if (Payment.STATUS_PENDING.equals(p.getStatus())) {
                pendingTotal += p.getAmount();
                awaitingParts.add(resolveMemberNameForPayment(p) + " · ₱" + p.getAmount());
            } else if (isToday) {
                processedTodayCount++;
            }
        }

        setLabel(collectedTodayLabel, "₱" + collectedToday);
        setLabel(collectedSubLabel, paidTodayCount + " completed " + (paidTodayCount == 1 ? "payment" : "payments"));
        setLabel(revenueMonthLabel, "₱" + revenueMonth);
        setLabel(pendingPaymentsLabel, "₱" + pendingTotal);
        int successPct = processedTodayCount == 0 ? 100 : (int) Math.round(paidTodayCount * 100.0 / processedTodayCount);
        setLabel(paymentSuccessLabel, successPct + "%");
        setLabel(awaitingLabel, awaitingParts.isEmpty()
                ? "No pending payments awaiting collection."
                : "Awaiting collection: " + String.join("  /  ", awaitingParts));
    }

    private String resolveMemberNameForPayment(Payment payment) {
        Membership m = membershipsById.get(payment.getMembershipId());
        if (m == null) {
            return "Membership #" + payment.getMembershipId();
        }
        return resolveMemberName(m.getMemberId());
    }

    private String resolveMemberName(int memberId) {
        Member member = membersById.get(memberId);
        return member != null ? member.getFullName() : "Member #" + memberId;
    }

    private String resolvePlanLabelForPayment(Payment payment) {
        Membership m = membershipsById.get(payment.getMembershipId());
        if (m == null) {
            return "—";
        }
        MembershipPlan p = plansById.get(m.getPlanId());
        return p != null ? p.getPlanName() + " (" + m.getMembershipCode() + ")" : m.getMembershipCode();
    }

    private void configureLegacyControls() {
        if (paymentMethodComboBox != null) {
            paymentMethodComboBox.setItems(FXCollections.observableArrayList(
                    Payment.METHOD_CASH, Payment.METHOD_CARD
            ));
            paymentMethodComboBox.getSelectionModel().select(Payment.METHOD_CASH);
            paymentMethodComboBox.valueProperty().addListener((obs, oldVal, newVal) -> updateCashFieldState());
        }
        if (membershipComboBox != null) {
            membershipComboBox.setItems(memberships);
            membershipComboBox.setConverter(new StringConverter<>() {
                @Override
                public String toString(Membership m) {
                    return m == null ? "" : m.getMembershipCode() + " (Fee: " + m.getTotalFee() + ")";
                }

                @Override
                public Membership fromString(String s) {
                    return null;
                }
            });
            membershipComboBox.valueProperty().addListener((obs, oldVal, newVal) -> refreshSelectedMembershipBalance());
        }
        if (paymentDatePicker != null) {
            paymentDatePicker.setValue(LocalDate.now());
        }
        if (amountField != null) {
            amountField.textProperty().addListener((obs, oldVal, newVal) -> updateChangePreview());
        }
        if (amountReceivedField != null) {
            amountReceivedField.textProperty().addListener((obs, oldVal, newVal) -> updateChangePreview());
        }

        if (paymentCodeColumn != null) {
            paymentCodeColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getPaymentCode()));
        }
        if (membershipIdColumn != null) {
            membershipIdColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getMembershipId()));
        }
        if (amountColumn != null) {
            amountColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getAmount()));
        }
        if (methodColumn != null) {
            methodColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getPaymentMethod()));
        }
        if (amountReceivedColumn != null) {
            amountReceivedColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getAmountReceived()));
        }
        if (changeAmountColumn != null) {
            changeAmountColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getChangeAmount()));
        }
        if (paymentDateColumn != null) {
            paymentDateColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getPaymentDate()));
        }
        if (statusColumn != null) {
            statusColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getStatus()));
        }
        if (paymentTable != null) {
            paymentTable.setItems(payments);
            paymentTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) ->
                    selectedPayment = newVal);
        }
    }

    private void updateCashFieldState() {
        boolean isCash = paymentMethodComboBox != null
                && Payment.METHOD_CASH.equals(paymentMethodComboBox.getValue());
        if (amountReceivedField != null) {
            amountReceivedField.setDisable(!isCash);
            if (!isCash) {
                amountReceivedField.clear();
            }
        }
        updateChangePreview();
    }

    private void updateChangePreview() {
        if (changeAmountLabel == null) {
            return;
        }
        try {
            int amount = parseRequiredInt(readText(amountField), "Amount");
            int received = parseRequiredInt(readText(amountReceivedField), "Amount received");
            changeAmountLabel.setText(String.valueOf(Math.max(0, received - amount)));
        } catch (IllegalArgumentException e) {
            changeAmountLabel.setText("-");
        }
    }

    private void refreshSelectedMembershipBalance() {
        if (remainingBalanceLabel == null || membershipComboBox == null || membershipComboBox.getValue() == null) {
            return;
        }
        try {
            int balance = getRemainingBalance(membershipComboBox.getValue().getMembershipId());
            remainingBalanceLabel.setText(String.valueOf(balance));
        } catch (SQLException e) {
            remainingBalanceLabel.setText("-");
        }
    }

    private Membership requireSelectedMembership() {
        Membership membership = membershipComboBox != null ? membershipComboBox.getValue() : null;
        if (membership == null) {
            throw new IllegalArgumentException("Please select a membership.");
        }
        return membership;
    }

    private String requirePaymentMethod() {
        String method = paymentMethodComboBox != null ? paymentMethodComboBox.getValue() : null;
        if (method == null || method.isBlank()) {
            throw new IllegalArgumentException("Please select a payment method.");
        }
        return method;
    }

    private Payment requireSelectedPayment() {
        Payment target = paymentTable != null
                ? paymentTable.getSelectionModel().getSelectedItem()
                : (paymentsTable != null ? paymentsTable.getSelectionModel().getSelectedItem() : selectedPayment);
        if (target == null) {
            throw new IllegalArgumentException("Please select a payment first.");
        }
        return target;
    }
}
