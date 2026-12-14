package org.delcom.ifs25015springbootcatatankeuangan.adapter.repository;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Tenant;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.ITenantRepository;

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
 * JDBC implementation of {@link ITenantRepository}.
 */
public class JdbcTenantRepository implements ITenantRepository {

    private static final String COLUMNS =
            "id, user_id, full_name, phone, room_id, move_in_date, move_out_date, created_at";

    private final DataSource dataSource;

    public JdbcTenantRepository(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource tidak boleh null");
    }

    @Override
    public Tenant save(Tenant entity) {
        if (entity.getId() > 0 && findById(entity.getId()).isPresent()) {
            return update(entity);
        }
        String sql = "INSERT INTO tenants (user_id, full_name, phone, room_id, move_in_date, move_out_date, created_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, entity.getUserId());
            ps.setString(2, entity.getFullName());
            ps.setString(3, entity.getPhone());
            ps.setInt(4, entity.getRoomId());
            ps.setDate(5, Date.valueOf(entity.getMoveInDate()));
            ps.setDate(6, toSqlDate(entity.getMoveOutDate()));
            ps.setTimestamp(7, Timestamp.valueOf(entity.getCreatedAt()));
            ps.executeUpdate();
            return new Tenant(
                    JdbcKeys.generatedId(ps),
                    entity.getUserId(),
                    entity.getFullName(),
                    entity.getPhone(),
                    entity.getRoomId(),
                    entity.getMoveInDate(),
                    entity.getMoveOutDate(),
                    entity.getCreatedAt()
            );
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal menyimpan penghuni ke database.", ex);
        }
    }

    @Override
    public Tenant create(int userId, String fullName, String phone, int roomId, LocalDate moveInDate) {
        return save(new Tenant(0, userId, fullName, phone, roomId, moveInDate, null, LocalDateTime.now()));
    }

    @Override
    public Tenant update(Tenant tenant) {
        String sql = "UPDATE tenants SET full_name = ?, phone = ?, move_out_date = ? WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tenant.getFullName());
            ps.setString(2, tenant.getPhone());
            ps.setDate(3, toSqlDate(tenant.getMoveOutDate()));
            ps.setInt(4, tenant.getId());
            ps.executeUpdate();
            return tenant;
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal memperbarui penghuni di database.", ex);
        }
    }

    @Override
    public Optional<Tenant> findById(Integer id) {
        if (id == null) {
            return Optional.empty();
        }
        String sql = "SELECT " + COLUMNS + " FROM tenants WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal membaca penghuni berdasarkan ID.", ex);
        }
    }

    @Override
    public List<Tenant> findByUserId(int userId) {
        String sql = "SELECT " + COLUMNS + " FROM tenants WHERE user_id = ? ORDER BY id ASC";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Tenant> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
                return list;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal membaca penghuni milik user.", ex);
        }
    }

    @Override
    public List<Tenant> findAll() {
        String sql = "SELECT " + COLUMNS + " FROM tenants ORDER BY id ASC";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Tenant> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal membaca seluruh penghuni.", ex);
        }
    }

    @Override
    public List<Tenant> findBy(Predicate<Tenant> predicate) {
        return findAll().stream().filter(predicate).toList();
    }

    @Override
    public boolean deleteById(Integer id) {
        if (id == null) {
            return false;
        }
        String sql = "DELETE FROM tenants WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal menghapus penghuni.", ex);
        }
    }

    private static Date toSqlDate(LocalDate value) {
        return value == null ? null : Date.valueOf(value);
    }

    private static Tenant mapRow(ResultSet rs) throws SQLException {
        Date moveOut = rs.getDate("move_out_date");
        return new Tenant(
                rs.getInt("id"),
                rs.getInt("user_id"),
                rs.getString("full_name"),
                rs.getString("phone"),
                rs.getInt("room_id"),
                rs.getDate("move_in_date").toLocalDate(),
                moveOut == null ? null : moveOut.toLocalDate(),
                rs.getTimestamp("created_at").toLocalDateTime()
        );
    }
}
