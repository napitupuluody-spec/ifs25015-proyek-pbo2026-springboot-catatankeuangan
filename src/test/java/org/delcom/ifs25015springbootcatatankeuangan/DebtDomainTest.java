package org.delcom.ifs25015springbootcatatankeuangan;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Debt;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.DebtStatus;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.DebtSummary;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.DebtType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.FinancialHealth;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.HealthLevel;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DebtDomainTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 8);

    private static Debt debt(LocalDate due, boolean settled) {
        return new Debt(1, 2, "Budi", 50_000L, DebtType.RECEIVABLE, due, "kos", settled,
                settled ? LocalDateTime.of(2026, 12, 1, 8, 0) : null, LocalDateTime.of(2026, 11, 1, 8, 0));
    }

    @Test
    void debtExposesItsFieldsAndDefaults() {
        Debt d = debt(TODAY, false);
        assertEquals(1, d.getId());
        assertEquals(2, d.getUserId());
        assertEquals("Budi", d.getPersonName());
        assertEquals(50_000L, d.getAmount());
        assertEquals(DebtType.RECEIVABLE, d.getType());
        assertEquals(TODAY, d.getDueDate());
        assertEquals("kos", d.getNote());
        assertFalse(d.isSettled());
        assertNull(d.getSettledAt());
        assertEquals(LocalDateTime.of(2026, 11, 1, 8, 0), d.getCreatedAt());

        Debt defaults = new Debt(0, 1, "A", 1L, null, TODAY, null, false, null, null);
        assertEquals(DebtType.PAYABLE, defaults.getType());
        assertNotNull(defaults.getCreatedAt());
    }

    @Test
    void statusDependsOnSettlementAndDueDate() {
        assertEquals(DebtStatus.ACTIVE, debt(TODAY, false).statusOn(TODAY));
        assertEquals(DebtStatus.ACTIVE, debt(TODAY.plusDays(3), false).statusOn(TODAY));
        assertEquals(DebtStatus.OVERDUE, debt(TODAY.minusDays(1), false).statusOn(TODAY));
        assertEquals(DebtStatus.SETTLED, debt(TODAY.minusDays(10), true).statusOn(TODAY));

        Debt d = debt(TODAY, false);
        LocalDateTime when = LocalDateTime.of(2026, 12, 8, 10, 0);
        d.markSettled(when);
        assertTrue(d.isSettled());
        assertEquals(when, d.getSettledAt());
    }

    @Test
    void enumsExposeIndonesianLabels() {
        assertEquals("Hutang", DebtType.PAYABLE.label());
        assertEquals("Piutang", DebtType.RECEIVABLE.label());
        assertEquals("Belum Lunas", DebtStatus.ACTIVE.label());
        assertEquals("Jatuh Tempo", DebtStatus.OVERDUE.label());
        assertEquals("Lunas", DebtStatus.SETTLED.label());
        assertEquals("Sehat", HealthLevel.SEHAT.label());
        assertEquals("Waspada", HealthLevel.WASPADA.label());
        assertEquals("Bahaya", HealthLevel.BAHAYA.label());
        assertEquals("Belum Ada Data", HealthLevel.BELUM_ADA_DATA.label());
    }

    @Test
    void summaryComputesNetPositionAndOverdueCount() {
        DebtSummary summary = new DebtSummary(300L, 1_000L, 1, 2, 4);
        assertEquals(700L, summary.netPosition());
        assertEquals(3, summary.overdueCount());
        assertEquals(-5L, new DebtSummary(10L, 5L, 0, 0, 2).netPosition());
    }

    @Test
    void financialHealthKnowsWhenRunwayIsUnlimited() {
        FinancialHealth unlimited = new FinancialHealth(
                100, HealthLevel.SEHAT, 1.0, FinancialHealth.RUNWAY_UNLIMITED, 1L, 0L, 1L, 0L, 0L, 0, List.of("ok"));
        FinancialHealth limited = new FinancialHealth(
                50, HealthLevel.WASPADA, 0.1, 12L, 1L, 1L, 1L, 0L, 0L, 0, List.of("ok"));
        assertTrue(unlimited.isRunwayUnlimited());
        assertFalse(limited.isRunwayUnlimited());
    }
}
