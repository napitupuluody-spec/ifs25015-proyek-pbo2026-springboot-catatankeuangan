package org.delcom.ifs25015springbootcatatankeuangan;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.DashboardSummary;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.MonthlyFigure;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Room;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Tenant;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Transaction;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TransactionType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.ValidationException;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.DashboardUseCase;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DashboardUseCaseTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 8);

    private final KosFixture kos = new KosFixture();
    private void tx(TransactionType type, long amount, int year, int month) {
        kos.txRepo.save(new Transaction(0, 1, "t", amount, type, null,
                LocalDate.of(year, month, 10).atTime(12, 0)));
    }

    @Test
    void constructorRejectsNullDependencies() {
        assertThrows(NullPointerException.class,
                () -> new DashboardUseCase(null, kos.roomRepo, kos.tenantRepo, kos.rent));
        assertThrows(NullPointerException.class,
                () -> new DashboardUseCase(kos.txRepo, null, kos.tenantRepo, kos.rent));
        assertThrows(NullPointerException.class,
                () -> new DashboardUseCase(kos.txRepo, kos.roomRepo, null, kos.rent));
        assertThrows(NullPointerException.class,
                () -> new DashboardUseCase(kos.txRepo, kos.roomRepo, kos.tenantRepo, null));
    }

    @Test
    void summarizesRoomsTenantsAndMoneyForTheCurrentYear() throws Exception {
        Room a1 = kos.rooms.addRoom(1, "A1", 900_000L, null);
        Room a2 = kos.rooms.addRoom(1, "A2", 900_000L, null);
        Room a3 = kos.rooms.addRoom(1, "A3", 900_000L, null);
        kos.rooms.addRoom(1, "A4", 900_000L, null);
        Tenant siti = kos.tenants.moveIn(1, "Siti", null, a1.getId(), LocalDate.of(2026, 3, 1));
        kos.tenants.moveIn(1, "Dewi", null, a2.getId(), LocalDate.of(2025, 6, 1));
        Tenant rina = kos.tenants.moveIn(1, "Rina", null, a3.getId(), LocalDate.of(2025, 2, 1));
        kos.tenants.moveOut(1, rina.getId(), LocalDate.of(2026, 5, 1));
        Tenant lama = kos.tenants.moveIn(1, "Lama", null, kos.rooms.addRoom(1, "A5", 1L, null).getId(),
                LocalDate.of(2024, 1, 1));
        kos.tenants.moveOut(1, lama.getId(), LocalDate.of(2025, 12, 31));

        tx(TransactionType.INCOME, 5_000_000L, 2026, 12);
        tx(TransactionType.EXPENSE, 1_000_000L, 2026, 12);
        tx(TransactionType.INCOME, 2_000_000L, 2026, 3);
        tx(TransactionType.EXPENSE, 500_000L, 2026, 3);
        tx(TransactionType.INCOME, 1_000_000L, 2025, 12);
        tx(TransactionType.EXPENSE, 2_000_000L, 2025, 7);
        tx(TransactionType.INCOME, 9_999L, 2024, 1);
        kos.rent.recordPayment(1, siti.getId(), TODAY, 1_000L, TODAY.atTime(8, 0));

        DashboardSummary summary = kos.dashboard.summarize(1, TODAY);

        assertEquals(YearMonth.of(2026, 12), summary.month());
        assertEquals(5, summary.totalRooms());
        assertEquals(2, summary.occupiedRooms());
        assertEquals(3, summary.vacantRooms());
        assertEquals(2, summary.activeTenants());
        assertEquals(5_001_000L, summary.incomeMonth());
        assertEquals(1_000_000L, summary.expenseMonth());
        assertEquals(12, summary.months().size());
        assertEquals(2_000_000L, summary.months().get(2).income());
        assertEquals(7_001_000L, summary.incomeYear());
        assertEquals(1_500_000L, summary.expenseYear());
        assertEquals(1, summary.moveInsYear());
        assertEquals(1, summary.moveOutsYear());
        assertEquals(600.1, summary.incomeChange(), 1e-9);
        assertEquals(-25.0, summary.expenseChange(), 1e-9);
        assertEquals(List.of("Dewi"), summary.unpaid().stream().map(u -> u.tenant().getFullName()).toList());
    }

    @Test
    void changeIsUnknownWithoutDataFromThePreviousYear() throws Exception {
        tx(TransactionType.INCOME, 100L, 2026, 1);

        DashboardSummary summary = kos.dashboard.summarize(1, TODAY);

        assertNull(summary.incomeChange());
        assertNull(summary.expenseChange());
        assertEquals(0, summary.totalRooms());
        assertEquals(0L, summary.expenseYear());
        assertEquals(0, summary.moveInsYear());
        assertThrows(ValidationException.class, () -> kos.dashboard.summarize(0, TODAY));
    }

    @Test
    void yearReportAlwaysHasTwelveMonths() throws Exception {
        tx(TransactionType.INCOME, 300L, 2026, 2);
        tx(TransactionType.EXPENSE, 100L, 2026, 2);
        tx(TransactionType.INCOME, 50L, 2025, 2);

        List<MonthlyFigure> report = kos.dashboard.yearReport(1, 2026);

        assertEquals(12, report.size());
        assertEquals(2, report.get(1).month());
        assertEquals(300L, report.get(1).income());
        assertEquals(100L, report.get(1).expense());
        assertEquals(200L, report.get(1).net());
        assertEquals(0L, report.get(0).net());
        assertEquals(50L, kos.dashboard.yearReport(1, 2025).get(1).income());
        assertEquals(0L, kos.dashboard.yearReport(1, 2030).get(5).income());
        assertThrows(ValidationException.class, () -> kos.dashboard.yearReport(0, 2026));
    }

    @Test
    void availableYearsIncludeTheCurrentYearNewestFirst() throws Exception {
        assertEquals(List.of(2026), kos.dashboard.availableYears(1, TODAY));

        tx(TransactionType.INCOME, 1L, 2024, 5);
        tx(TransactionType.INCOME, 1L, 2025, 5);
        tx(TransactionType.INCOME, 1L, 2025, 6);

        assertEquals(List.of(2026, 2025, 2024), kos.dashboard.availableYears(1, TODAY));
        assertThrows(ValidationException.class, () -> kos.dashboard.availableYears(0, TODAY));
    }
}
