package com.group3.gymsync.controller;

import com.group3.gymsync.config.AppContext;
import com.group3.gymsync.model.Membership;
import com.group3.gymsync.model.Payment;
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
import java.util.List;

/**
 * FXML-ready controller for recording cash/card/pending payments, refunds, voids, and balances.
 */
public class PaymentController extends BaseController {
    private final ObservableList<Payment> payments = FXCollections.observableArrayList();
    private final ObservableList<Membership> memberships = FXCollections.observableArrayList();
    private Payment selectedPayment;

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

    public PaymentController(AppContext appContext) {
        super(appContext);
    }

    @FXML
    public void initialize() {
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

        configureTableColumns();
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
        try {
            loadAll();
            refreshSelectedMembershipBalance();
            setLabel(feedbackLabel, "");
        } catch (SQLException e) {
            showError(feedbackLabel, e);
        }
    }

    @FXML
    public void handleRecordPayment() {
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

    private void configureTableColumns() {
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
        Payment target = paymentTable != null ? paymentTable.getSelectionModel().getSelectedItem() : selectedPayment;
        if (target == null) {
            throw new IllegalArgumentException("Please select a payment first.");
        }
        return target;
    }
}
