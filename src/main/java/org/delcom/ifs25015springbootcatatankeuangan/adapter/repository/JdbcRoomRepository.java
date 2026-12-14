package org.delcom.ifs25015springbootcatatankeuangan.adapter.repository;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Room;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.IRoomRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * JDBC implementation of {@link IRoomRepository}.
 */
public class JdbcRoomRepository implements IRoomRepository {

    private static final String COLUMNS = "id, user_id, name, monthly_rate, note";

    private final DataSource dataSource;

    public JdbcRoomRepository(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource tidak boleh null");
    }

    @Override
    public Room save(Room entity) {
        if (entity.getId() > 0 && findById(entity.getId()).isPresent()) {
            return update(entity);
        }
        String sql = "INSERT INTO rooms (user_id, name, monthly_rate, note) VALUES (?, ?, ?, ?)";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, entity.getUserId());
            ps.setString(2, entity.getName());
            ps.setLong(3, entity.getMonthlyRate());
            ps.setString(4, entity.getNote());
            ps.executeUpdate();
            return new Room(
                    JdbcKeys.generatedId(ps),
                    entity.getUserId(),
                    entity.getName(),
                    entity.getMonthlyRate(),
                    entity.getNote()
            );
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal menyimpan kamar ke database.", ex);
        }
    }

    @Override
    public Room create(int userId, String name, long monthlyRate, String note) {
        return save(new Room(0, userId, name, monthlyRate, note));
    }

    @Override
    public Room update(Room room) {
        String sql = "UPDATE rooms SET name = ?, monthly_rate = ?, note = ? WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, room.getName());
            ps.setLong(2, room.getMonthlyRate());
            ps.setString(3, room.getNote());
            ps.setInt(4, room.getId());
            ps.executeUpdate();
            return room;
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal memperbarui kamar di database.", ex);
        }
    }

    @Override
    public Optional<Room> findById(Integer id) {
        if (id == null) {
            return Optional.empty();
        }
        String sql = "SELECT " + COLUMNS + " FROM rooms WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal membaca kamar berdasarkan ID.", ex);
        }
    }

    @Override
    public List<Room> findByUserId(int userId) {
        String sql = "SELECT " + COLUMNS + " FROM rooms WHERE user_id = ? ORDER BY id ASC";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Room> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
                return list;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal membaca kamar milik user.", ex);
        }
    }

    @Override
    public List<Room> findAll() {
        String sql = "SELECT " + COLUMNS + " FROM rooms ORDER BY id ASC";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Room> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal membaca seluruh kamar.", ex);
        }
    }

    @Override
    public List<Room> findBy(Predicate<Room> predicate) {
        return findAll().stream().filter(predicate).toList();
    }

    @Override
    public boolean deleteById(Integer id) {
        if (id == null) {
            return false;
        }
        String sql = "DELETE FROM rooms WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal menghapus kamar.", ex);
        }
    }

    private static Room mapRow(ResultSet rs) throws SQLException {
        return new Room(
                rs.getInt("id"),
                rs.getInt("user_id"),
                rs.getString("name"),
                rs.getLong("monthly_rate"),
                rs.getString("note")
        );
    }
}
