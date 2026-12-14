package org.delcom.ifs25015springbootcatatankeuangan.adapter.repository;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.RentPayment;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.IRentPaymentRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * JDBC implementation of {@link IRentPaymentRepository}. Payments are immutable once saved.
 */
public class JdbcRentPaymentRepository implements IRentPaymentRepository {

    private static final String COLUMNS = "id, user_id, tenant_id, period, amount, paid_at, transaction_id";

    private final DataSource dataSource;

    public JdbcRentPaymentRepository(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource tidak boleh null");
    }

    @Override
    public RentPayment save(RentPayment entity) {
        if (entity.id() > 0 && findById(entity.id()).isPresent()) {
            return entity;
        }
        String sql = "INSERT INTO rent_payments (user_id, tenant_id, period, amount, paid_at, transaction_id) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, entity.userId());
            ps.setInt(2, entity.tenantId());
            ps.setDate(3, Date.valueOf(entity.period()));
            ps.setLong(4, entity.amount());
            ps.setTimestamp(5, Timestamp.valueOf(entity.paidAt()));
            ps.setInt(6, entity.transactionId());
            ps.executeUpdate();
            return new RentPayment(
                    JdbcKeys.generatedId(ps),
                    entity.userId(),
                    entity.tenantId(),
                    entity.period(),
                    entity.amount(),
                    entity.paidAt(),
                    entity.transactionId()
            );
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal menyimpan pembayaran sewa ke database.", ex);
        }
    }

    @Override
    public RentPayment create(
            int userId,
            int tenantId,
            LocalDate period,
            long amount,
            LocalDateTime paidAt,
            int transactionId
    ) {
        return save(new RentPayment(0, userId, tenantId, period, amount, paidAt, transactionId));
    }

    @Override
    public Optional<RentPayment> findById(Integer id) {
        if (id == null) {
            return Optional.empty();
        }
        String sql = "SELECT " + COLUMNS + " FROM rent_payments WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal membaca pembayaran sewa berdasarkan ID.", ex);
        }
    }

    @Override
    public List<RentPayment> findByUserId(int userId) {
        String sql = "SELECT " + COLUMNS + " FROM rent_payments WHERE user_id = ? ORDER BY id ASC";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                List<RentPayment> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
                return list;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal membaca pembayaran sewa milik user.", ex);
        }
    }

    @Override
    public List<RentPayment> findAll() {
        String sql = "SELECT " + COLUMNS + " FROM rent_payments ORDER BY id ASC";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<RentPayment> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal membaca seluruh pembayaran sewa.", ex);
        }
    }

    @Override
    public List<RentPayment> findBy(Predicate<RentPayment> predicate) {
        return findAll().stream().filter(predicate).toList();
    }

    @Override
    public boolean deleteById(Integer id) {
        if (id == null) {
            return false;
        }
        String sql = "DELETE FROM rent_payments WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal menghapus pembayaran sewa.", ex);
        }
    }

    private static RentPayment mapRow(ResultSet rs) throws SQLException {
        return new RentPayment(
                rs.getInt("id"),
                rs.getInt("user_id"),
                rs.getInt("tenant_id"),
                rs.getDate("period").toLocalDate(),
                rs.getLong("amount"),
                rs.getTimestamp("paid_at").toLocalDateTime(),
                rs.getInt("transaction_id")
        );
    }
}
