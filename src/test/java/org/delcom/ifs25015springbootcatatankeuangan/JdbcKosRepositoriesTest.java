package org.delcom.ifs25015springbootcatatankeuangan;

import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.JdbcRentPaymentRepository;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.JdbcRoomRepository;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.JdbcTenantRepository;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.SchemaInitializer;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.RentPayment;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Role;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Room;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Tenant;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JdbcKosRepositoriesTest {

    private static final LocalDate DAY = LocalDate.of(2026, 5, 1);

    private DataSource freshDataSource(String name) {
        JdbcDataSource ds = new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:" + name + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
        ds.setUser("sa");
        ds.setPassword("");
        SchemaInitializer.initialize(ds);
        return ds;
    }

    private static DataSource failingDataSource() {
        return (DataSource) Proxy.newProxyInstance(
                DataSource.class.getClassLoader(),
                new Class<?>[]{DataSource.class},
                (proxy, method, args) -> {
                    throw new SQLException("boom");
                }
        );
    }

    @Test
    void roomsRoundTrip() {
        DataSource ds = freshDataSource("keuangan_jdbc_rooms");
        int owner = new JdbcUserRepository(ds).create("alice", "h", "Alice", Role.USER).getId();
        JdbcRoomRepository repo = new JdbcRoomRepository(ds);

        Room a1 = repo.create(owner, "A1", 900_000L, "balkon");
        Room a2 = repo.create(owner, "A2", 800_000L, null);

        Room loaded = repo.findById(a1.getId()).orElseThrow();
        assertEquals("A1", loaded.getName());
        assertEquals(900_000L, loaded.getMonthlyRate());
        assertEquals("balkon", loaded.getNote());
        assertNull(repo.findById(a2.getId()).orElseThrow().getNote());
        assertEquals(List.of(a1.getId(), a2.getId()), repo.findByUserId(owner).stream().map(Room::getId).toList());
        assertEquals(2, repo.findAll().size());
        assertEquals(1, repo.findBy(room -> room.getMonthlyRate() > 850_000L).size());

        loaded.setName("A1b");
        loaded.setMonthlyRate(950_000L);
        loaded.setNote(null);
        repo.update(loaded);
        Room updated = repo.save(repo.findById(a1.getId()).orElseThrow());
        assertEquals("A1b", updated.getName());
        assertEquals(950_000L, repo.findById(a1.getId()).orElseThrow().getMonthlyRate());
        assertNull(repo.findById(a1.getId()).orElseThrow().getNote());

        Room inserted = repo.save(new Room(999, owner, "C1", 1L, null));
        assertTrue(inserted.getId() != 999);
        assertEquals(3, repo.findAll().size());

        assertTrue(repo.deleteById(a2.getId()));
        assertFalse(repo.deleteById(a2.getId()));
        assertFalse(repo.deleteById(null));
        assertTrue(repo.findById(null).isEmpty());
        assertTrue(repo.findById(12_345).isEmpty());
    }

    @Test
    void tenantsRoundTrip() {
        DataSource ds = freshDataSource("keuangan_jdbc_tenants");
        int owner = new JdbcUserRepository(ds).create("alice", "h", "Alice", Role.USER).getId();
        JdbcRoomRepository rooms = new JdbcRoomRepository(ds);
        int room1 = rooms.create(owner, "A1", 1L, null).getId();
        int room2 = rooms.create(owner, "A2", 1L, null).getId();
        JdbcTenantRepository repo = new JdbcTenantRepository(ds);

        Tenant siti = repo.create(owner, "Siti", "0812345678", room1, DAY);
        Tenant dewi = repo.create(owner, "Dewi", null, room2, DAY.plusDays(2));

        Tenant loaded = repo.findById(siti.getId()).orElseThrow();
        assertEquals("Siti", loaded.getFullName());
        assertEquals("0812345678", loaded.getPhone());
        assertEquals(room1, loaded.getRoomId());
        assertEquals(DAY, loaded.getMoveInDate());
        assertNull(loaded.getMoveOutDate());
        assertTrue(loaded.isActive());
        assertNull(repo.findById(dewi.getId()).orElseThrow().getPhone());
        assertEquals(List.of(siti.getId(), dewi.getId()), repo.findByUserId(owner).stream().map(Tenant::getId).toList());
        assertEquals(2, repo.findAll().size());
        assertEquals(1, repo.findBy(Tenant::isActive).size() - 1);

        loaded.setFullName("Siti R");
        loaded.moveOut(DAY.plusDays(40));
        repo.update(loaded);
        Tenant left = repo.save(repo.findById(siti.getId()).orElseThrow());
        assertEquals("Siti R", left.getFullName());
        assertEquals(DAY.plusDays(40), repo.findById(siti.getId()).orElseThrow().getMoveOutDate());

        Tenant inserted = repo.save(new Tenant(999, owner, "Putri", null, room1, DAY, DAY.plusDays(9),
                LocalDateTime.of(2026, 5, 1, 8, 0)));
        assertTrue(inserted.getId() != 999);
        assertEquals(DAY.plusDays(9), repo.findById(inserted.getId()).orElseThrow().getMoveOutDate());

        assertTrue(repo.deleteById(dewi.getId()));
        assertFalse(repo.deleteById(dewi.getId()));
        assertFalse(repo.deleteById(null));
        assertTrue(repo.findById(null).isEmpty());
        assertTrue(repo.findById(12_345).isEmpty());
    }

    @Test
    void rentPaymentsRoundTripAndAreImmutable() {
        DataSource ds = freshDataSource("keuangan_jdbc_rent");
        int owner = new JdbcUserRepository(ds).create("alice", "h", "Alice", Role.USER).getId();
        int room = new JdbcRoomRepository(ds).create(owner, "A1", 1L, null).getId();
        int tenant = new JdbcTenantRepository(ds).create(owner, "Siti", null, room, DAY).getId();
        JdbcRentPaymentRepository repo = new JdbcRentPaymentRepository(ds);
        LocalDateTime paidAt = LocalDateTime.of(2026, 5, 5, 9, 0);

        RentPayment may = repo.create(owner, tenant, DAY, 900_000L, paidAt, 11);
        RentPayment june = repo.create(owner, tenant, DAY.plusMonths(1), 900_000L, paidAt.plusMonths(1), 12);

        RentPayment loaded = repo.findById(may.id()).orElseThrow();
        assertEquals(tenant, loaded.tenantId());
        assertEquals(DAY, loaded.period());
        assertEquals(900_000L, loaded.amount());
        assertEquals(paidAt, loaded.paidAt());
        assertEquals(11, loaded.transactionId());
        assertEquals(List.of(may.id(), june.id()), repo.findByUserId(owner).stream().map(RentPayment::id).toList());
        assertEquals(2, repo.findAll().size());
        assertEquals(1, repo.findBy(p -> p.transactionId() == 12).size());

        assertEquals(may.id(), repo.save(may).id());
        assertEquals(2, repo.findAll().size());
        RentPayment inserted = repo.save(new RentPayment(999, owner, tenant, DAY.plusMonths(2), 1L, paidAt, 13));
        assertTrue(inserted.id() != 999);
        assertEquals(3, repo.findAll().size());

        assertThrows(IllegalStateException.class, () -> repo.create(owner, tenant, DAY, 1L, paidAt, 14),
                "the same tenant and month cannot be paid twice");
        assertTrue(repo.deleteById(june.id()));
        assertFalse(repo.deleteById(june.id()));
        assertFalse(repo.deleteById(null));
        assertTrue(repo.findById(null).isEmpty());
        assertTrue(repo.findById(12_345).isEmpty());
    }

    @Test
    void sqlProblemsAreWrappedInIllegalStateException() throws Exception {
        assertThrows(NullPointerException.class, () -> new JdbcRoomRepository(null));
        assertThrows(NullPointerException.class, () -> new JdbcTenantRepository(null));
        assertThrows(NullPointerException.class, () -> new JdbcRentPaymentRepository(null));

        JdbcRoomRepository rooms = new JdbcRoomRepository(failingDataSource());
        Room room = new Room(0, 1, "A1", 1L, null);
        assertThrows(IllegalStateException.class, () -> rooms.save(room));
        assertThrows(IllegalStateException.class, () -> rooms.update(room));
        assertThrows(IllegalStateException.class, () -> rooms.findById(1));
        assertThrows(IllegalStateException.class, () -> rooms.findByUserId(1));
        assertThrows(IllegalStateException.class, rooms::findAll);
        assertThrows(IllegalStateException.class, () -> rooms.deleteById(1));

        JdbcTenantRepository tenants = new JdbcTenantRepository(failingDataSource());
        Tenant tenant = new Tenant(0, 1, "Siti", null, 1, DAY, null, null);
        assertThrows(IllegalStateException.class, () -> tenants.save(tenant));
        assertThrows(IllegalStateException.class, () -> tenants.update(tenant));
        assertThrows(IllegalStateException.class, () -> tenants.findById(1));
        assertThrows(IllegalStateException.class, () -> tenants.findByUserId(1));
        assertThrows(IllegalStateException.class, tenants::findAll);
        assertThrows(IllegalStateException.class, () -> tenants.deleteById(1));

        JdbcRentPaymentRepository payments = new JdbcRentPaymentRepository(failingDataSource());
        RentPayment payment = new RentPayment(0, 1, 1, DAY, 1L, LocalDateTime.now(), 1);
        assertThrows(IllegalStateException.class, () -> payments.save(payment));
        assertThrows(IllegalStateException.class, () -> payments.findById(1));
        assertThrows(IllegalStateException.class, () -> payments.findByUserId(1));
        assertThrows(IllegalStateException.class, payments::findAll);
        assertThrows(IllegalStateException.class, () -> payments.deleteById(1));

        DataSource emptyKeysDs = mock(DataSource.class);
        Connection conn = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        ResultSet emptyKeys = mock(ResultSet.class);
        when(emptyKeysDs.getConnection()).thenReturn(conn);
        when(conn.prepareStatement(anyString(), anyInt())).thenReturn(ps);
        when(ps.getGeneratedKeys()).thenReturn(emptyKeys);
        when(emptyKeys.next()).thenReturn(false);
        assertThrows(IllegalStateException.class, () -> new JdbcRoomRepository(emptyKeysDs).save(room));
    }
}
