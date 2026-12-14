package org.delcom.ifs25015springbootcatatankeuangan;

import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.JdbcDebtRepository;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.SchemaInitializer;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Debt;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.DebtType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Role;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.User;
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

class JdbcDebtRepositoryTest {

    private static final LocalDate DUE = LocalDate.of(2026, 12, 31);

    private DataSource freshDataSource(String name) {
        JdbcDataSource ds = new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:" + name + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
        ds.setUser("sa");
        ds.setPassword("");
        SchemaInitializer.initialize(ds);
        return ds;
    }

    @Test
    void roundTripsDebtsIncludingSettlement() {
        DataSource ds = freshDataSource("keuangan_jdbc_debt_crud");
        User alice = new JdbcUserRepository(ds).create("alice", "h", "Alice", Role.USER);
        User bob = new JdbcUserRepository(ds).create("bob", "h", "Bob", Role.USER);
        JdbcDebtRepository repo = new JdbcDebtRepository(ds);

        Debt late = repo.create(alice.getId(), "Budi", 50_000L, DebtType.PAYABLE, DUE.plusDays(5), "kos");
        Debt early = repo.create(alice.getId(), "Ani", 75_000L, DebtType.RECEIVABLE, DUE, null);
        repo.create(bob.getId(), "Cici", 1L, DebtType.PAYABLE, DUE, null);

        Debt loaded = repo.findById(late.getId()).orElseThrow();
        assertEquals("Budi", loaded.getPersonName());
        assertEquals(50_000L, loaded.getAmount());
        assertEquals(DebtType.PAYABLE, loaded.getType());
        assertEquals(DUE.plusDays(5), loaded.getDueDate());
        assertEquals("kos", loaded.getNote());
        assertFalse(loaded.isSettled());
        assertNull(loaded.getSettledAt());
        assertNull(repo.findById(early.getId()).orElseThrow().getNote());

        List<Debt> mine = repo.findByUserId(alice.getId());
        assertEquals(List.of(early.getId(), late.getId()), mine.stream().map(Debt::getId).toList());

        LocalDateTime when = LocalDateTime.of(2026, 12, 8, 9, 30);
        loaded.markSettled(when);
        repo.update(loaded);
        Debt settled = repo.findById(late.getId()).orElseThrow();
        assertTrue(settled.isSettled());
        assertEquals(when, settled.getSettledAt());

        assertEquals(3, repo.findAll().size());
        assertEquals(1, repo.findBy(Debt::isSettled).size());

        assertTrue(repo.deleteById(late.getId()));
        assertFalse(repo.deleteById(late.getId()));
        assertFalse(repo.deleteById(null));
        assertTrue(repo.findById(null).isEmpty());
        assertTrue(repo.findById(9_999).isEmpty());
    }

    @Test
    void saveUpdatesExistingIdsAndInsertsUnknownOnes() {
        DataSource ds = freshDataSource("keuangan_jdbc_debt_save");
        User alice = new JdbcUserRepository(ds).create("alice", "h", "Alice", Role.USER);
        JdbcDebtRepository repo = new JdbcDebtRepository(ds);
        Debt created = repo.create(alice.getId(), "Budi", 10L, DebtType.PAYABLE, DUE, null);

        created.markSettled(LocalDateTime.of(2026, 12, 8, 9, 30));
        Debt updated = repo.save(created);
        assertEquals(created.getId(), updated.getId());
        assertTrue(repo.findById(created.getId()).orElseThrow().isSettled());

        Debt unknown = new Debt(999, alice.getId(), "Baru", 5L, DebtType.RECEIVABLE, DUE, "n", true,
                LocalDateTime.of(2026, 12, 9, 7, 0), LocalDateTime.of(2026, 12, 1, 7, 0));
        Debt inserted = repo.save(unknown);
        assertTrue(inserted.getId() != 999);
        Debt reloaded = repo.findById(inserted.getId()).orElseThrow();
        assertTrue(reloaded.isSettled());
        assertEquals(LocalDateTime.of(2026, 12, 9, 7, 0), reloaded.getSettledAt());
        assertEquals(2, repo.findAll().size());
    }

    @Test
    void wrapsSqlProblemsInIllegalStateException() throws Exception {
        assertThrows(NullPointerException.class, () -> new JdbcDebtRepository(null));

        DataSource failing = (DataSource) Proxy.newProxyInstance(
                DataSource.class.getClassLoader(),
                new Class<?>[]{DataSource.class},
                (proxy, method, args) -> {
                    throw new SQLException("boom");
                }
        );
        JdbcDebtRepository broken = new JdbcDebtRepository(failing);
        Debt sample = new Debt(0, 1, "A", 1L, DebtType.PAYABLE, DUE, null, false, null, LocalDateTime.now());
        assertThrows(IllegalStateException.class, () -> broken.save(sample));
        assertThrows(IllegalStateException.class, () -> broken.update(sample));
        assertThrows(IllegalStateException.class, () -> broken.findById(1));
        assertThrows(IllegalStateException.class, () -> broken.findByUserId(1));
        assertThrows(IllegalStateException.class, broken::findAll);
        assertThrows(IllegalStateException.class, () -> broken.deleteById(1));

        DataSource emptyKeysDs = mock(DataSource.class);
        Connection conn = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        ResultSet emptyKeys = mock(ResultSet.class);
        when(emptyKeysDs.getConnection()).thenReturn(conn);
        when(conn.prepareStatement(anyString(), anyInt())).thenReturn(ps);
        when(ps.getGeneratedKeys()).thenReturn(emptyKeys);
        when(emptyKeys.next()).thenReturn(false);

        assertThrows(IllegalStateException.class, () -> new JdbcDebtRepository(emptyKeysDs).save(sample));
    }
}
