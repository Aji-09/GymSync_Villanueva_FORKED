package com.group3.gymsync.service;

import com.group3.gymsync.config.DatabaseConnection;
import com.group3.gymsync.dao.MembershipDAO;
import com.group3.gymsync.dao.PaymentDAO;
import com.group3.gymsync.model.Membership;
import com.group3.gymsync.model.Payment;
import com.group3.gymsync.util.IDGenerator;
import com.group3.gymsync.util.InputValidator;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Service handling cash/card payments, pending payments, refunds, voids, and balance calculations.
 */
public class PaymentService {
    private static final Set<String> VALID_METHODS = Set.of(
            Payment.METHOD_CASH, Payment.METHOD_CARD
    );

    private final PaymentDAO paymentDAO;
    private final MembershipDAO membershipDAO;

    public PaymentService() {
        this(new DatabaseConnection());
    }

    public PaymentService(DatabaseConnection databaseConnection) {
        this(new PaymentDAO(databaseConnection), new MembershipDAO(databaseConnection));
    }

    public PaymentService(PaymentDAO paymentDAO, MembershipDAO membershipDAO) {
        this.paymentDAO = Objects.requireNonNull(paymentDAO, "paymentDAO");
        this.membershipDAO = Objects.requireNonNull(membershipDAO, "membershipDAO");
    }

    public Payment recordCashPayment(int membershipId, int amount, int amountReceived) throws SQLException {
        return recordCashPayment(membershipId, amount, amountReceived, LocalDate.now().toString());
    }

    public Payment recordCashPayment(int membershipId, int amount, int amountReceived, String paymentDate)
            throws SQLException {
        requireExistingMembership(membershipId);
        InputValidator.requirePositive(amount, "Payment amount");
        String resolvedDate = resolvePaymentDate(paymentDate);

        Payment payment = new Payment();
        payment.setPaymentCode(generateUniquePaymentCode());
        payment.setMembershipId(membershipId);
        payment.setAmount(amount);
        payment.setPaymentDate(resolvedDate);
        payment.recordCashPayment(amountReceived);

        return paymentDAO.create(payment);
    }

    public Payment recordCardPayment(int membershipId, int amount) throws SQLException {
        return recordCardPayment(membershipId, amount, LocalDate.now().toString());
    }

    public Payment recordCardPayment(int membershipId, int amount, String paymentDate) throws SQLException {
        requireExistingMembership(membershipId);
        InputValidator.requirePositive(amount, "Payment amount");
        String resolvedDate = resolvePaymentDate(paymentDate);

        Payment payment = new Payment(
                0,
                generateUniquePaymentCode(),
                membershipId,
                amount,
                Payment.METHOD_CARD,
                null,
                null,
                resolvedDate,
                Payment.STATUS_PAID
        );
        return paymentDAO.create(payment);
    }

    public Payment recordPendingPayment(int membershipId, int amount, String paymentMethod, String paymentDate)
            throws SQLException {
        requireExistingMembership(membershipId);
        InputValidator.requirePositive(amount, "Payment amount");
        String normalizedMethod = InputValidator.requireOneOf(paymentMethod, VALID_METHODS, "Payment method");
        String resolvedDate = resolvePaymentDate(paymentDate);

        Payment payment = new Payment(
                0,
                generateUniquePaymentCode(),
                membershipId,
                amount,
                normalizedMethod,
                null,
                null,
                resolvedDate,
                Payment.STATUS_PENDING
        );
        return paymentDAO.create(payment);
    }

    public boolean markAsPaid(int paymentId) throws SQLException {
        Payment payment = paymentDAO.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found."));

        if (!Payment.STATUS_PENDING.equals(payment.getStatus())) {
            throw new IllegalArgumentException("Only pending payments can be marked as paid.");
        }

        if (Payment.METHOD_CASH.equals(payment.getPaymentMethod()) && payment.getAmountReceived() == null) {
            payment.recordCashPayment(payment.getAmount());
            return paymentDAO.update(payment);
        }

        return paymentDAO.updateStatus(paymentId, Payment.STATUS_PAID);
    }

    public boolean voidPayment(int paymentId) throws SQLException {
        Payment payment = paymentDAO.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found."));

        if (Payment.STATUS_VOIDED.equals(payment.getStatus())
                || Payment.STATUS_REFUNDED.equals(payment.getStatus())) {
            throw new IllegalArgumentException("Payment is already " + payment.getStatus() + ".");
        }

        return paymentDAO.updateStatus(paymentId, Payment.STATUS_VOIDED);
    }

    public boolean refundPayment(int paymentId) throws SQLException {
        Payment payment = paymentDAO.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found."));

        if (!Payment.STATUS_PAID.equals(payment.getStatus())) {
            throw new IllegalArgumentException("Only paid payments can be refunded.");
        }

        return paymentDAO.updateStatus(paymentId, Payment.STATUS_REFUNDED);
    }

    public int getTotalPaidForMembership(int membershipId) throws SQLException {
        requireExistingMembership(membershipId);
        return paymentDAO.findByMembershipId(membershipId).stream()
                .filter(payment -> Payment.STATUS_PAID.equals(payment.getStatus()))
                .mapToInt(Payment::getAmount)
                .sum();
    }

    public int getRemainingBalanceForMembership(int membershipId) throws SQLException {
        Membership membership = requireExistingMembership(membershipId);
        int totalPaid = getTotalPaidForMembership(membershipId);
        return Math.max(0, membership.getTotalFee() - totalPaid);
    }

    public Optional<Payment> getPaymentById(int paymentId) throws SQLException {
        return paymentDAO.findById(paymentId);
    }

    public Optional<Payment> getPaymentByCode(String paymentCode) throws SQLException {
        String normalizedCode = InputValidator.requireNonBlank(paymentCode, "Payment code");
        return paymentDAO.findByPaymentCode(normalizedCode);
    }

    public List<Payment> getPaymentsByMembership(int membershipId) throws SQLException {
        return paymentDAO.findByMembershipId(membershipId);
    }

    public List<Payment> getPaymentsByDateRange(String startDate, String endDate) throws SQLException {
        InputValidator.validateDateRange(startDate, endDate);
        return paymentDAO.findByPaymentDateRange(startDate.trim(), endDate.trim());
    }

    public List<Payment> getAllPayments() throws SQLException {
        return paymentDAO.findAll();
    }

    private Membership requireExistingMembership(int membershipId) throws SQLException {
        return membershipDAO.findById(membershipId)
                .orElseThrow(() -> new IllegalArgumentException("Membership not found."));
    }

    private static String resolvePaymentDate(String paymentDate) {
        return InputValidator.isBlank(paymentDate)
                ? LocalDate.now().toString()
                : InputValidator.parseIsoDate(paymentDate, "Payment date").toString();
    }

    private String generateUniquePaymentCode() throws SQLException {
        String code;
        do {
            code = IDGenerator.generatePaymentCode();
        } while (paymentDAO.findByPaymentCode(code).isPresent());
        return code;
    }
}
