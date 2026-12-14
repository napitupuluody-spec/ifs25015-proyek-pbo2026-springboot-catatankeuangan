package org.delcom.ifs25015springbootcatatankeuangan;

import org.delcom.ifs25015springbootcatatankeuangan.adapter.presenter.FinancePresenter;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Role;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Transaction;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TransactionType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.User;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class FinancePresenterTest {

    @Test
    void formatsCurrencyBalanceLinesDatesAndUsers() {
        FinancePresenter presenter = new FinancePresenter();

        assertEquals("Rp 1,000,000.00", presenter.formatCurrency(1_000_000L));
        assertEquals("Saldo: Rp 4,975,000.00", presenter.formatBalance(4_975_000L));
        assertEquals("Pemasukan", presenter.formatType(TransactionType.INCOME));
        assertEquals("Pengeluaran", presenter.formatType(TransactionType.EXPENSE));

        Transaction tx = new Transaction(
                7,
                1,
                "Gaji Bulanan",
                1_000_000L,
                TransactionType.INCOME,
                null,
                LocalDateTime.of(2026, 5, 10, 14, 30)
        );
        assertEquals("[7] Gaji Bulanan | Rp 1,000,000.00 | [Pemasukan]", presenter.formatTransactionLine(tx));
        assertFalse(presenter.formatDateTime(tx.getCreatedAt()).isBlank());

        User user = new User(1, "admin", "h", "Administrator", Role.ADMIN, null);
        assertEquals("Administrator (@admin) [ADMIN]", presenter.formatUserSummary(user));
    }

    @Test
    void formatsPlainConsoleOutput() {
        FinancePresenter presenter = new FinancePresenter();
        Transaction tx = new Transaction(
                3, 1, "Beli makan", 25_000L, TransactionType.EXPENSE, null, LocalDateTime.of(2026, 5, 10, 14, 30));

        assertEquals("Rp 5000000", presenter.formatPlainCurrency(5_000_000L));
        assertEquals("Saldo: Rp 4975000", presenter.formatPlainBalance(4_975_000L));
        assertEquals("Saldo: Rp -500", presenter.formatPlainBalance(-500L));
        assertEquals("3 | Beli makan | Rp 25000 | Pengeluaran", presenter.formatPlainLine(tx));
    }
}
