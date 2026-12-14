package org.delcom.ifs25015springbootcatatankeuangan;

import org.delcom.ifs25015springbootcatatankeuangan.adapter.presenter.DebtPresenter;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.presenter.FinancePresenter;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Debt;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.DebtStatus;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.DebtType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.FinancialHealth;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DebtPresenterTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 8);
    private final DebtPresenter presenter = new DebtPresenter();

    private static Debt debt(LocalDate due, boolean settled) {
        return new Debt(1, 1, "Budi", 10L, DebtType.PAYABLE, due, null, settled,
                settled ? LocalDateTime.of(2026, 12, 1, 8, 0) : null, LocalDateTime.of(2026, 11, 1, 8, 0));
    }

    @Test
    void formatsDatesTypesAndStatuses() {
        String date = presenter.formatDate(LocalDate.of(2026, 12, 15));
        assertTrue(date.startsWith("15 ") && date.endsWith(" 2026"), date);
        assertEquals("Hutang", presenter.formatType(DebtType.PAYABLE));
        assertEquals("Piutang", presenter.formatType(DebtType.RECEIVABLE));
        assertEquals("Jatuh Tempo", presenter.formatStatus(DebtStatus.OVERDUE));
    }

    @Test
    void describesDistanceToDueDate() {
        assertEquals("3 hari lagi", presenter.formatDueHint(debt(TODAY.plusDays(3), false), TODAY));
        assertEquals("Hari ini", presenter.formatDueHint(debt(TODAY, false), TODAY));
        assertEquals("Terlambat 2 hari", presenter.formatDueHint(debt(TODAY.minusDays(2), false), TODAY));
        assertEquals("-", presenter.formatDueHint(debt(TODAY.minusDays(2), true), TODAY));
    }

    @Test
    void financePresenterFormatsPercentAndRunway() {
        FinancePresenter finance = new FinancePresenter();
        assertEquals("25.0%", finance.formatPercent(0.25));
        assertEquals("-50.0%", finance.formatPercent(-0.5));
        assertEquals("23 hari", finance.formatRunway(23));
        assertEquals("Tidak terbatas (belum ada pengeluaran)", finance.formatRunway(FinancialHealth.RUNWAY_UNLIMITED));
    }
}
