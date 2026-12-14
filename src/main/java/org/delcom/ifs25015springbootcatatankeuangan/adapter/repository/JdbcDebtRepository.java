package org.delcom.ifs25015springbootcatatankeuangan.adapter.repository;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Debt;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.DebtType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.IDebtRepository;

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
 * JDBC implementation of {@link IDebtRepository}.
 */
public class JdbcDebtRepository implements IDebtRepository {

    private static final String COLUMNS =
            "id, user_id, person_name, amount, type, due_date, note, settled, settled_at, created_at";

    private final DataSource dataSource;

    public JdbcDebtRepository(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource tidak boleh null");
    }

    @Override
    public Debt save(Debt entity) {
        if (entity.getId() > 0 && findById(entity.getId()).isPresent()) {
            return update(entity);
        }
        String sql = "INSERT INTO debts (user_id, person_name, amount, type, due_date, note, settled, settled_at, created_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, entity.getUserId());
            ps.setString(2, entity.getPersonName());
            ps.setLong(3, entity.getAmount());
            ps.setString(4, entity.getType().name());
            ps.setDate(5, Date.valueOf(entity.getDueDate()));
            ps.setString(6, entity.getNote());
            ps.setBoolean(7, entity.isSettled());
            ps.setTimestamp(8, toTimestamp(entity.getSettledAt()));
            ps.setTimestamp(9, Timestamp.valueOf(entity.getCreatedAt()));
            ps.executeUpdate();
            int generatedId = readGeneratedId(ps);
            return new Debt(
                    generatedId,
                    entity.getUserId(),
                    entity.getPersonName(),
                    entity.getAmount(),
                    entity.getType(),
                    entity.getDueDate(),
                    entity.getNote(),
                    entity.isSettled(),
                    entity.getSettledAt(),
                    entity.getCreatedAt()
            );
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal menyimpan catatan hutang/piutang ke database.", ex);
        }
    }

    @Override
    public Debt create(
            int userId,
            String personName,
            long amount,
            DebtType type,
            LocalDate dueDate,
            String note
    ) {
        return save(new Debt(0, userId, personName, amount, type, dueDate, note, false, null, LocalDateTime.now()));
    }

    @Override
    public Debt update(Debt debt) {
        String sql = "UPDATE debts SET settled = ?, settled_at = ? WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, debt.isSettled());
            ps.setTimestamp(2, toTimestamp(debt.getSettledAt()));
            ps.setInt(3, debt.getId());
            ps.executeUpdate();
            return debt;
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal memperbarui catatan hutang/piutang di database.", ex);
        }
    }

    @Override
    public Optional<Debt> findById(Integer id) {
        if (id == null) {
            return Optional.empty();
        }
        String sql = "SELECT " + COLUMNS + " FROM debts WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal membaca catatan hutang/piutang berdasarkan ID.", ex);
        }
    }

    @Override
    public List<Debt> findByUserId(int userId) {
        String sql = "SELECT " + COLUMNS + " FROM debts WHERE user_id = ? ORDER BY due_date ASC, id ASC";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Debt> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
                return list;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal membaca catatan hutang/piutang milik user.", ex);
        }
    }

    @Override
    public List<Debt> findAll() {
        String sql = "SELECT " + COLUMNS + " FROM debts ORDER BY due_date ASC, id ASC";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Debt> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal membaca seluruh catatan hutang/piutang.", ex);
        }
    }

    @Override
    public List<Debt> findBy(Predicate<Debt> predicate) {
        return findAll().stream().filter(predicate).toList();
    }

    @Override
    public boolean deleteById(Integer id) {
        if (id == null) {
            return false;
        }
        String sql = "DELETE FROM debts WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal menghapus catatan hutang/piutang.", ex);
        }
    }

    private static Timestamp toTimestamp(LocalDateTime value) {
        return value == null ? null : Timestamp.valueOf(value);
    }

    private static int readGeneratedId(PreparedStatement ps) throws SQLException {
        try (ResultSet keys = ps.getGeneratedKeys()) {
            if (!keys.next()) {
                throw new SQLException("ID catatan hutang/piutang tidak dihasilkan oleh database.");
            }
            return keys.getInt(1);
        }
    }

    private static Debt mapRow(ResultSet rs) throws SQLException {
        Timestamp settledAt = rs.getTimestamp("settled_at");
        return new Debt(
                rs.getInt("id"),
                rs.getInt("user_id"),
                rs.getString("person_name"),
                rs.getLong("amount"),
                DebtType.valueOf(rs.getString("type")),
                rs.getDate("due_date").toLocalDate(),
                rs.getString("note"),
                rs.getBoolean("settled"),
                settledAt == null ? null : settledAt.toLocalDateTime(),
                rs.getTimestamp("created_at").toLocalDateTime()
        );
    }
}
