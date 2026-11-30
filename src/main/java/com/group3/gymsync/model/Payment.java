package com.group3.gymsync.model;

import java.time.LocalDate;
import java.util.Set;

public class Payment {
    public static final String METHOD_CASH = "Cash";
    public static final String METHOD_CARD = "Card";

    public static final String STATUS_PAID = "Paid";
    public static final String STATUS_PENDING = "Pending";
    public static final String STATUS_VOIDED = "Voided";
    public static final String STATUS_REFUNDED = "Refunded";

    private static final Set<String> VALID_METHODS = Set.of(METHOD_CASH, METHOD_CARD);
    private static final Set<String> VALID_STATUSES = Set.of(
            STATUS_PAID, STATUS_PENDING, STATUS_VOIDED, STATUS_REFUNDED
    );

    private int paymentId;
    private String paymentCode;
    private int membershipId;
    private int amount;
    private String paymentMethod;
    private Integer amountReceived;
    private Integer changeAmount;
    private String paymentDate;
    private String status;

    public Payment() {
        this.status = STATUS_PAID;
    }

    public Payment(int paymentId, String paymentCode, int membershipId, int amount, String paymentMethod,
                   Integer amountReceived, Integer changeAmount, String paymentDate, String status) {
        this.paymentId = paymentId;
        this.paymentCode = paymentCode;
        this.membershipId = membershipId;
        setAmount(amount);
        setPaymentMethod(paymentMethod);
        this.amountReceived = amountReceived;
        this.changeAmount = changeAmount;
        this.paymentDate = paymentDate;
        setStatus(status != null ? status : STATUS_PAID);
    }

    public void recordCashPayment(int amountReceived) {
        if (this.amount <= 0) {
            throw new IllegalArgumentException("Payment amount must be greater than zero.");
        }
        if (amountReceived < this.amount) {
            throw new IllegalArgumentException("Amount received cannot be less than payment amount.");
        }
        this.paymentMethod = METHOD_CASH;
        this.amountReceived = amountReceived;
        this.changeAmount = amountReceived - this.amount;
        if (this.paymentDate == null || this.paymentDate.isBlank()) {
            this.paymentDate = LocalDate.now().toString();
        }
        this.status = STATUS_PAID;
    }

    public int getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(int paymentId) {
        this.paymentId = paymentId;
    }

    public String getPaymentCode() {
        return paymentCode;
    }

    public void setPaymentCode(String paymentCode) {
        this.paymentCode = paymentCode;
    }

    public int getMembershipId() {
        return membershipId;
    }

    public void setMembershipId(int membershipId) {
        this.membershipId = membershipId;
    }

    public int getAmount() {
        return amount;
    }

    public void setAmount(int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }
        this.amount = amount;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        if (!VALID_METHODS.contains(paymentMethod)) {
            throw new IllegalArgumentException("Payment method must be 'Cash' or 'Card'.");
        }
        this.paymentMethod = paymentMethod;
    }

    public Integer getAmountReceived() {
        return amountReceived;
    }

    public void setAmountReceived(Integer amountReceived) {
        this.amountReceived = amountReceived;
    }

    public Integer getChangeAmount() {
        return changeAmount;
    }

    public void setChangeAmount(Integer changeAmount) {
        this.changeAmount = changeAmount;
    }

    public String getPaymentDate() {
        return paymentDate;
    }

    public void setPaymentDate(String paymentDate) {
        this.paymentDate = paymentDate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        if (!VALID_STATUSES.contains(status)) {
            throw new IllegalArgumentException("Invalid payment status: " + status);
        }
        this.status = status;
    }
}
