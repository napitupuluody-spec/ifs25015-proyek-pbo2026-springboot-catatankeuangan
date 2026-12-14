package org.delcom.ifs25015springbootcatatankeuangan;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.DashboardSummary;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.DebtStatus;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TransactionType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.ValidationException;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.SampleDataSeeder;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SampleDataSeederTest {

    private final KosFixture kos = new KosFixture();

    @Test
    void constructorRejectsNullDependencies() {
        assertThrows(NullPointerException.class,
                () -> new SampleDataSeeder(null, kos.debts, kos.rooms, kos.tenants, kos.rent, true));
        assertThrows(NullPointerException.class,
                () -> new SampleDataSeeder(kos.finance, null, kos.rooms, kos.tenants, kos.rent, true));
        assertThrows(NullPointerException.class,
                () -> new SampleDataSeeder(kos.finance, kos.debts, null, kos.tenants, kos.rent, true));
        assertThrows(NullPointerException.class,
                () -> new SampleDataSeeder(kos.finance, kos.debts, kos.rooms, null, kos.rent, true));
        assertThrows(NullPointerException.class,
                () -> new SampleDataSeeder(kos.finance, kos.debts, kos.rooms, kos.tenants, null, true));
    }

    @Test
    void seedsAWholeBoardingHouseOnce() throws Exception {
        LocalDate today = LocalDate.of(2026, 12, 28);
        SampleDataSeeder seeder = kos.seeder(true);

        assertTrue(seeder.seed(1, today));

        DashboardSummary summary = kos.dashboard.summarize(1, today);
        assertEquals(7, summary.totalRooms());
        assertEquals(4, summary.occupiedRooms());
        assertEquals(3, summary.vacantRooms());
        assertEquals(4, summary.activeTenants());
        assertEquals(1, summary.moveOutsYear());
        assertEquals(1, summary.unpaid().size());
        assertEquals("Nadia Safitri", summary.unpaid().getFirst().tenant().getFullName());
        assertTrue(summary.incomeMonth() > 0 && summary.expenseMonth() > 0);
        assertTrue(summary.months().stream().filter(m -> m.income() > 0).count() >= 6);
        assertTrue(kos.finance.getBalance(1) > 0);
        assertEquals(3, kos.debts.listDebts(1).size());
        assertEquals(DebtStatus.OVERDUE, kos.debts.listDebts(1).getFirst().statusOn(today));
        assertTrue(kos.txRepo.findAll().stream().anyMatch(t -> t.getType() == TransactionType.EXPENSE));

        int transactions = kos.txRepo.findAll().size();
        assertFalse(seeder.seed(1, today), "tidak boleh menggandakan data");
        assertEquals(transactions, kos.txRepo.findAll().size());
    }

    @Test
    void neverCreatesFutureDatesWhenSeededEarlyInTheMonth() throws Exception {
        LocalDate today = LocalDate.of(2027, 1, 3);

        assertTrue(kos.seeder(true).seed(1, today));

        assertTrue(kos.txRepo.findAll().stream().noneMatch(t -> t.getCreatedAt().toLocalDate().isAfter(today)));
        assertTrue(kos.finance.getBalance(1) > 0);
        assertEquals(1, kos.dashboard.summarize(1, today).unpaid().size());
    }

    @Test
    void skipsWhenDisabledOrWhenTheAccountAlreadyHasData() throws Exception {
        LocalDate today = LocalDate.of(2026, 12, 8);
        assertFalse(kos.seeder(false).seed(1, today));
        assertEquals(0, kos.rooms.listRooms(1).size());

        kos.finance.addTransaction(2, "Sudah ada", 10L, TransactionType.INCOME, null);
        assertFalse(kos.seeder(true).seed(2, today));

        kos.debts.addDebt(3, "Budi", 10L, org.delcom.ifs25015springbootcatatankeuangan.domain.entity.DebtType.RECEIVABLE, today, null);
        assertFalse(kos.seeder(true).seed(3, today));

        kos.rooms.addRoom(4, "A1", 10L, null);
        assertFalse(kos.seeder(true).seed(4, today));
        assertEquals(1, kos.roomRepo.findByUserId(4).size());

        assertThrows(ValidationException.class, () -> kos.seeder(true).seed(0, today));
    }
}
