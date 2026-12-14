package org.delcom.ifs25015springbootcatatankeuangan;

import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.JdbcDebtRepository;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.JdbcRentPaymentRepository;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.JdbcRoomRepository;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.JdbcTenantRepository;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.JdbcTransactionRepository;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.SchemaInitializer;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.DashboardSummary;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Role;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.DashboardUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.DebtUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.FinanceUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.RentUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.RoomUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.SampleDataSeeder;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.TenantUseCase;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Seeds through the real JDBC repositories (like application start-up does). In-memory repositories share object
 * references with the use cases, which can hide bugs that only appear with a real database.
 */
class SampleDataSeederJdbcTest {

    private boolean seedOnFreshDatabase(String name, LocalDate today) throws Exception {
        JdbcDataSource ds = new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:" + name + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
        ds.setUser("sa");
        ds.setPassword("");
        SchemaInitializer.initialize(ds);

        int owner = new JdbcUserRepository(ds).create("admin", "hash", "Admin", Role.ADMIN).getId();
        var transactions = new JdbcTransactionRepository(ds);
        var rooms = new JdbcRoomRepository(ds);
        var tenants = new JdbcTenantRepository(ds);
        var payments = new JdbcRentPaymentRepository(ds);

        FinanceUseCase finance = new FinanceUseCase(transactions);
        DebtUseCase debts = new DebtUseCase(new JdbcDebtRepository(ds), finance);
        RoomUseCase roomUseCase = new RoomUseCase(rooms, tenants);
        TenantUseCase tenantUseCase = new TenantUseCase(tenants, rooms, payments);
        RentUseCase rent = new RentUseCase(payments, tenants, rooms, finance);
        DashboardUseCase dashboard = new DashboardUseCase(transactions, rooms, tenants, rent);
        SampleDataSeeder seeder = new SampleDataSeeder(finance, debts, roomUseCase, tenantUseCase, rent, true);

        boolean seeded = seeder.seed(owner, today);

        DashboardSummary summary = dashboard.summarize(owner, today);
        assertEquals(7, summary.totalRooms());
        assertEquals(4, summary.occupiedRooms());
        assertEquals(1, summary.unpaid().size());
        assertTrue(finance.getBalance(owner) > 0);
        assertFalse(seeder.seed(owner, today), "must not seed twice");
        return seeded;
    }

    @Test
    void seedsThroughTheRealRepositoriesOnDifferentDaysOfTheMonth() throws Exception {
        assertTrue(seedOnFreshDatabase("keuangan_seed_a", LocalDate.of(2026, 12, 10)));
        assertTrue(seedOnFreshDatabase("keuangan_seed_b", LocalDate.of(2027, 1, 3)));
        assertTrue(seedOnFreshDatabase("keuangan_seed_c", LocalDate.of(2027, 3, 31)));
        assertTrue(seedOnFreshDatabase("keuangan_seed_d", LocalDate.of(2028, 2, 29)));
    }
}
