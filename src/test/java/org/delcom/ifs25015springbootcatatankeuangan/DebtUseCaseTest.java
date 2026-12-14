package org.delcom.ifs25015springbootcatatankeuangan;

import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.DebtRepository;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.TransactionRepository;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Debt;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.DebtSummary;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.DebtType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Transaction;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TransactionType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.ValidationException;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.DebtUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.FinanceUseCase;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DebtUseCaseTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 8);

    private final DebtRepository debtRepo = new DebtRepository();
    private final TransactionRepository txRepo = new TransactionRepository();
    private final FinanceUseCase finance = new FinanceUseCase(txRepo);
    private final DebtUseCase useCase = new DebtUseCase(debtRepo, finance);

    private void fund(long amount) throws Exception {
        finance.addTransaction(1, "Modal", amount, TransactionType.INCOME, null);
    }

    @Test
    void constructorRejectsNullDependencies() {
        assertThrows(NullPointerException.class, () -> new DebtUseCase(null, new FinanceUseCase(txRepo)));
        assertThrows(NullPointerException.class, () -> new DebtUseCase(debtRepo, null));
    }

    @Test
    void addDebtTrimsInputAndNormalizesNote() throws Exception {
        Debt withNote = useCase.addDebt(1, "  Budi  ", 50_000L, DebtType.RECEIVABLE, TODAY, "  utang makan  ");
        assertEquals("Budi", withNote.getPersonName());
        assertEquals("utang makan", withNote.getNote());
        assertFalse(withNote.isSettled());
        assertNotNull(withNote.getCreatedAt());

        assertNull(useCase.addDebt(1, "Ani", 1L, DebtType.PAYABLE, TODAY, null).getNote());
        assertNull(useCase.addDebt(1, "Ani", 1L, DebtType.PAYABLE, TODAY, "   ").getNote());
        assertEquals(100, useCase.addDebt(1, "x".repeat(100), 1L, DebtType.PAYABLE, TODAY, "n".repeat(500))
                .getPersonName().length());
    }

    @Test
    void addDebtValidatesEveryField() {
        assertThrows(ValidationException.class, () -> useCase.addDebt(0, "A", 1L, DebtType.PAYABLE, TODAY, null));
        assertThrows(ValidationException.class, () -> useCase.addDebt(1, null, 1L, DebtType.PAYABLE, TODAY, null));
        assertThrows(ValidationException.class, () -> useCase.addDebt(1, "  ", 1L, DebtType.PAYABLE, TODAY, null));
        assertThrows(ValidationException.class,
                () -> useCase.addDebt(1, "x".repeat(101), 1L, DebtType.PAYABLE, TODAY, null));
        assertThrows(ValidationException.class, () -> useCase.addDebt(1, "A", 0L, DebtType.PAYABLE, TODAY, null));
        assertThrows(ValidationException.class, () -> useCase.addDebt(1, "A", 1L, null, TODAY, null));
        assertThrows(ValidationException.class, () -> useCase.addDebt(1, "A", 1L, DebtType.PAYABLE, null, null));
        assertThrows(ValidationException.class,
                () -> useCase.addDebt(1, "A", 1L, DebtType.PAYABLE, TODAY, "n".repeat(501)));
        assertEquals(0, debtRepo.findAll().size());
    }

    @Test
    void listDebtsPutsOpenRecordsFirstByNearestDueDate() throws Exception {
        Debt late = useCase.addDebt(1, "Late", 10L, DebtType.PAYABLE, TODAY.plusDays(20), null);
        Debt soon = useCase.addDebt(1, "Soon", 10L, DebtType.PAYABLE, TODAY.plusDays(2), null);
        Debt soonToo = useCase.addDebt(1, "SoonToo", 10L, DebtType.RECEIVABLE, TODAY.plusDays(2), null);
        Debt paid = useCase.addDebt(1, "Paid", 10L, DebtType.RECEIVABLE, TODAY.minusDays(5), null);
        useCase.addDebt(2, "Other user", 10L, DebtType.PAYABLE, TODAY, null);
        useCase.settleDebt(1, paid.getId());

        List<Debt> listed = useCase.listDebts(1);

        assertEquals(List.of(soon.getId(), soonToo.getId(), late.getId(), paid.getId()),
                listed.stream().map(Debt::getId).toList());
        assertThrows(ValidationException.class, () -> useCase.listDebts(0));
    }

    @Test
    void summarizeCountsOnlyUnsettledRecords() throws Exception {
        useCase.addDebt(1, "Hutang telat", 100L, DebtType.PAYABLE, TODAY.minusDays(1), null);
        useCase.addDebt(1, "Hutang aman", 200L, DebtType.PAYABLE, TODAY, null);
        useCase.addDebt(1, "Piutang telat", 1_000L, DebtType.RECEIVABLE, TODAY.minusDays(3), null);
        useCase.addDebt(1, "Piutang aman", 2_000L, DebtType.RECEIVABLE, TODAY.plusDays(3), null);
        Debt paid = useCase.addDebt(1, "Lunas", 9_999L, DebtType.PAYABLE, TODAY.minusDays(9), null);
        fund(9_999L);
        useCase.settleDebt(1, paid.getId());

        DebtSummary summary = useCase.summarize(1, TODAY);

        assertEquals(300L, summary.totalPayable());
        assertEquals(3_000L, summary.totalReceivable());
        assertEquals(1, summary.overduePayableCount());
        assertEquals(1, summary.overdueReceivableCount());
        assertEquals(4, summary.openCount());
        assertEquals(2_700L, summary.netPosition());
        assertEquals(0, useCase.summarize(7, TODAY).openCount());
        assertThrows(ValidationException.class, () -> useCase.summarize(0, TODAY));
    }

    @Test
    void settlingHutangRecordsAnExpense() throws Exception {
        Debt debt = useCase.addDebt(1, "Budi", 75_000L, DebtType.PAYABLE, TODAY, null);
        fund(100_000L);

        Transaction tx = useCase.settleDebt(1, debt.getId());

        assertEquals(TransactionType.EXPENSE, tx.getType());
        assertEquals(75_000L, tx.getAmount());
        assertEquals("Bayar hutang: Budi", tx.getDescription());
        assertEquals(1, tx.getUserId());
        assertTrue(debtRepo.findById(debt.getId()).orElseThrow().isSettled());
        assertNotNull(debtRepo.findById(debt.getId()).orElseThrow().getSettledAt());
        assertEquals(2, txRepo.findAll().size());
        assertEquals(25_000L, finance.getBalance(1));
    }

    @Test
    void settlingHutangIsRejectedWhenBalanceIsNotEnough() throws Exception {
        Debt debt = useCase.addDebt(1, "Budi", 75_000L, DebtType.PAYABLE, TODAY, null);
        fund(10_000L);

        ValidationException ex = assertThrows(ValidationException.class, () -> useCase.settleDebt(1, debt.getId()));

        assertEquals("Saldo tidak cukup (tersisa Rp 10000).", ex.getMessage());
        assertFalse(debtRepo.findById(debt.getId()).orElseThrow().isSettled());
        assertEquals(1, txRepo.findAll().size());
    }

    @Test
    void settlingPiutangRecordsAnIncome() throws Exception {
        Debt debt = useCase.addDebt(1, "Ani", 120_000L, DebtType.RECEIVABLE, TODAY, "kos");

        Transaction tx = useCase.settleDebt(1, debt.getId());

        assertEquals(TransactionType.INCOME, tx.getType());
        assertEquals(120_000L, tx.getAmount());
        assertEquals("Terima piutang: Ani", tx.getDescription());
    }

    @Test
    void settleRejectsInvalidMissingForeignAndRepeatedRequests() throws Exception {
        Debt debt = useCase.addDebt(1, "Budi", 10L, DebtType.PAYABLE, TODAY, null);

        assertThrows(ValidationException.class, () -> useCase.settleDebt(0, debt.getId()));
        assertThrows(ValidationException.class, () -> useCase.settleDebt(1, 0));
        assertThrows(EntityNotFoundException.class, () -> useCase.settleDebt(1, 999));
        assertThrows(ValidationException.class, () -> useCase.settleDebt(2, debt.getId()));
        assertEquals(0, txRepo.findAll().size());

        fund(10L);
        useCase.settleDebt(1, debt.getId());
        assertThrows(ValidationException.class, () -> useCase.settleDebt(1, debt.getId()));
        assertEquals(2, txRepo.findAll().size());
    }

    @Test
    void deleteRemovesOnlyOwnedRecordsAndKeepsSettlementTransactions() throws Exception {
        Debt mine = useCase.addDebt(1, "Budi", 10L, DebtType.PAYABLE, TODAY, null);
        Debt settled = useCase.addDebt(1, "Ani", 20L, DebtType.RECEIVABLE, TODAY, null);
        useCase.settleDebt(1, settled.getId());

        assertThrows(ValidationException.class, () -> useCase.deleteDebt(2, mine.getId()));
        assertThrows(EntityNotFoundException.class, () -> useCase.deleteDebt(1, 999));
        assertThrows(ValidationException.class, () -> useCase.deleteDebt(1, -1));

        useCase.deleteDebt(1, mine.getId());
        useCase.deleteDebt(1, settled.getId());

        assertEquals(0, debtRepo.findAll().size());
        assertEquals(1, txRepo.findAll().size());
    }
}
