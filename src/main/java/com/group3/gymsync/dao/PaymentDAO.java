package com.group3.gymsync.dao;

import com.group3.gymsync.config.DatabaseConnection;
import com.group3.gymsync.model.Payment;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Data Access Object for CRUD operations on the {@code payments} table.
 */
public class PaymentDAO extends BaseDAO {
    private static final String SELECT_COLUMNS =
            "SELECT payment_id, payment_code, membership_id, amount, payment_method, "
                    + "amount_received, change_amount, payment_date, status FROM payments";

    public PaymentDAO() {
        super();
    }

    public PaymentDAO(DatabaseConnection databaseConnection) {
        super(databaseConnection);
    }

    public Payment create(Payment payment) throws SQLException {
        Objects.requireNonNull(payment, "payment");
        String sql = "INSERT INTO payments "
                + "(payment_code, membership_id, amount, payment_method, amount_received, change_amount, payment_date, status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        int id = executeInsertWithGeneratedKey(sql, ps -> {
            ps.setString(1, payment.getPaymentCode());
            ps.setInt(2, payment.getMembershipId());
            ps.setInt(3, payment.getAmount());
            ps.setString(4, payment.getPaymentMethod());
            setNullableInt(ps, 5, payment.getAmountReceived());
            setNullableInt(ps, 6, payment.getChangeAmount());
            ps.setString(7, payment.getPaymentDate());
            ps.setString(8, payment.getStatus());
        });
        payment.setPaymentId(id);
        return payment;
    }

    public Optional<Payment> findById(int paymentId) throws SQLException {
        String sql = SELECT_COLUMNS + " WHERE payment_id = ?";
        return queryForObject(sql, ps -> ps.setInt(1, paymentId), PaymentDAO::mapRow);
    }

    public Optional<Payment> findByPaymentCode(String paymentCode) throws SQLException {
        Objects.requireNonNull(paymentCode, "paymentCode");
        String sql = SELECT_COLUMNS + " WHERE payment_code = ?";
        return queryForObject(sql, ps -> ps.setString(1, paymentCode), PaymentDAO::mapRow);
    }

    public List<Payment> findAll() throws SQLException {
        String sql = SELECT_COLUMNS + " ORDER BY payment_id";
        return queryForList(sql, null, PaymentDAO::mapRow);
    }

    public List<Payment> findByMembershipId(int membershipId) throws SQLException {
        String sql = SELECT_COLUMNS + " WHERE membership_id = ? ORDER BY payment_id DESC";
        return queryForList(sql, ps -> ps.setInt(1, membershipId), PaymentDAO::mapRow);
    }

    public List<Payment> findByStatus(String status) throws SQLException {
        Objects.requireNonNull(status, "status");
        String sql = SELECT_COLUMNS + " WHERE status = ? ORDER BY payment_id";
        return queryForList(sql, ps -> ps.setString(1, status), PaymentDAO::mapRow);
    }

    public List<Payment> findByPaymentDateRange(String startDate, String endDate) throws SQLException {
        Objects.requireNonNull(startDate, "startDate");
        Objects.requireNonNull(endDate, "endDate");
        String sql = SELECT_COLUMNS + " WHERE payment_date >= ? AND payment_date <= ? ORDER BY payment_date, payment_id";
        return queryForList(sql, ps -> {
            ps.setString(1, startDate);
            ps.setString(2, endDate);
        }, PaymentDAO::mapRow);
    }

    public boolean update(Payment payment) throws SQLException {
        Objects.requireNonNull(payment, "payment");
        String sql = "UPDATE payments SET payment_code = ?, membership_id = ?, amount = ?, "
                + "payment_method = ?, amount_received = ?, change_amount = ?, payment_date = ?, status = ? "
                + "WHERE payment_id = ?";
        return executeUpdate(sql, ps -> {
            ps.setString(1, payment.getPaymentCode());
            ps.setInt(2, payment.getMembershipId());
            ps.setInt(3, payment.getAmount());
            ps.setString(4, payment.getPaymentMethod());
            setNullableInt(ps, 5, payment.getAmountReceived());
            setNullableInt(ps, 6, payment.getChangeAmount());
            ps.setString(7, payment.getPaymentDate());
            ps.setString(8, payment.getStatus());
            ps.setInt(9, payment.getPaymentId());
        }) > 0;
    }

    public boolean updateStatus(int paymentId, String status) throws SQLException {
        Objects.requireNonNull(status, "status");
        String sql = "UPDATE payments SET status = ? WHERE payment_id = ?";
        return executeUpdate(sql, ps -> {
            ps.setString(1, status);
            ps.setInt(2, paymentId);
        }) > 0;
    }

    public boolean delete(int paymentId) throws SQLException {
        String sql = "DELETE FROM payments WHERE payment_id = ?";
        return executeUpdate(sql, ps -> ps.setInt(1, paymentId)) > 0;
    }

    private static Payment mapRow(ResultSet rs) throws SQLException {
        return new Payment(
                rs.getInt("payment_id"),
                rs.getString("payment_code"),
                rs.getInt("membership_id"),
                rs.getInt("amount"),
                rs.getString("payment_method"),
                getNullableInt(rs, "amount_received"),
                getNullableInt(rs, "change_amount"),
                rs.getString("payment_date"),
                rs.getString("status")
        );
    }
}
