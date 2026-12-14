package org.delcom.ifs25015springbootcatatankeuangan;

import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.TransactionRepository;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.SortOption;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Transaction;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TransactionType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TransactionTypeFilter;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.ValidationException;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.FinanceUseCase;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FinanceUseCaseTest {

    @Test
    void crudBalanceFilteringAndSorting() throws Exception {
        TransactionRepository repo = new TransactionRepository();
        FinanceUseCase finance = new FinanceUseCase(repo);

        Transaction gaji = finance.addTransaction(1, "Gaji Bulan Ini", 5_000_000L, TransactionType.INCOME, "  ");
        Transaction makan = finance.addTransaction(1, "Makan Siang", "25000", TransactionType.EXPENSE, "/uploads/m.png");

        assertNull(gaji.getProofPath());
        assertEquals("/uploads/m.png", makan.getProofPath());
        assertEquals(2, finance.countTransactions(1));
        assertEquals(5_000_000L, finance.getTotalIncome(1));
        assertEquals(25_000L, finance.getTotalExpense(1));
        assertEquals(4_975_000L, finance.getBalance(1));

        Transaction fetched = finance.getTransaction(1, gaji.getId());
        assertEquals("Gaji Bulan Ini", fetched.getDescription());

        Transaction updatedNoProof = finance.updateTransaction(
                1,
                makan.getId(),
                "Makan Malam",
                30_000L,
                TransactionType.EXPENSE,
                null
        );
        assertEquals("/uploads/m.png", updatedNoProof.getProofPath());

        Transaction updatedClearProof = finance.updateTransaction(
                1,
                makan.getId(),
                "Makan Malam Revisi",
                35_000L,
                TransactionType.EXPENSE,
                "   "
        );
        assertNull(updatedClearProof.getProofPath());

        List<Transaction> defaultList = finance.listTransactions(1);
        assertEquals(2, defaultList.size());
        assertEquals(makan.getId(), defaultList.getFirst().getId());

        assertEquals(1, finance.listTransactions(1, "gaji", null, null).size());
        assertEquals(2, finance.listTransactions(1, "   ", TransactionTypeFilter.ALL, SortOption.OLDEST_FIRST).size());
        assertEquals(1, finance.listTransactions(1, null, TransactionTypeFilter.EXPENSE, SortOption.AMOUNT_ASC).size());
        assertEquals(0, finance.listTransactions(1, "tidak-ada", TransactionTypeFilter.ALL, SortOption.NEWEST_FIRST).size());

        finance.deleteTransaction(1, gaji.getId());
        assertEquals(1, finance.countTransactions(1));
        assertEquals(-35_000L, finance.getBalance(1));
    }

    @Test
    void validatesOwnershipAndInputs() throws Exception {
        TransactionRepository repo = new TransactionRepository();
        FinanceUseCase finance = new FinanceUseCase(repo);
        Transaction tx = finance.addTransaction(1, "Modal", 100_000L, TransactionType.INCOME, null);

        assertThrows(ValidationException.class, () -> finance.addTransaction(0, "Test", 100L, TransactionType.INCOME, null));
        assertThrows(ValidationException.class, () -> finance.addTransaction(1, null, 100L, TransactionType.INCOME, null));
        assertThrows(ValidationException.class, () -> finance.addTransaction(1, "  ", 100L, TransactionType.INCOME, null));
        assertThrows(ValidationException.class, () -> finance.addTransaction(1, "Test", 0L, TransactionType.INCOME, null));
        assertThrows(ValidationException.class, () -> finance.addTransaction(1, "Test", 100L, null, null));

        assertThrows(ValidationException.class, () -> finance.addTransaction(1, "Test", (String) null, TransactionType.INCOME, null));
        assertThrows(ValidationException.class, () -> finance.addTransaction(1, "Test", "   ", TransactionType.INCOME, null));
        assertThrows(ValidationException.class, () -> finance.addTransaction(1, "Test", "abc", TransactionType.INCOME, null));
        assertThrows(ValidationException.class, () -> finance.addTransaction(1, "Test", "-5", TransactionType.INCOME, null));

        assertThrows(ValidationException.class, () -> finance.getTransaction(1, 0));
        assertThrows(EntityNotFoundException.class, () -> finance.getTransaction(1, 999));
        assertThrows(ValidationException.class, () -> finance.getTransaction(2, tx.getId()));
    }

    @Test
    void resetTransactionsClearsOnlyTheUsersData() throws Exception {
        TransactionRepository repo = new TransactionRepository();
        FinanceUseCase finance = new FinanceUseCase(repo);
        finance.addTransaction(1, "Gaji", 100L, TransactionType.INCOME, null);
        finance.addTransaction(1, "Makan", 40L, TransactionType.EXPENSE, null);
        finance.addTransaction(2, "Orang lain", 5L, TransactionType.INCOME, null);

        assertEquals(2, finance.resetTransactions(1));
        assertEquals(0, finance.countTransactions(1));
        assertEquals(0L, finance.getBalance(1));
        assertEquals(1, finance.countTransactions(2));
        assertEquals(0, finance.resetTransactions(1));
        assertThrows(ValidationException.class, () -> finance.resetTransactions(0));
    }

    @Test
    void expensesCannotExceedTheBalance() throws Exception {
        TransactionRepository repo = new TransactionRepository();
        FinanceUseCase finance = new FinanceUseCase(repo);

        ValidationException noFunds = assertThrows(ValidationException.class,
                () -> finance.addTransaction(1, "Laptop", 100L, TransactionType.EXPENSE, null));
        assertEquals("Saldo tidak cukup (tersisa Rp 0).", noFunds.getMessage());

        finance.addTransaction(1, "Gaji", 1_000L, TransactionType.INCOME, null);
        finance.addTransaction(1, "Makan", 1_000L, TransactionType.EXPENSE, null);
        assertEquals(0L, finance.getBalance(1));

        ValidationException tooMuch = assertThrows(ValidationException.class,
                () -> finance.addTransaction(1, "Kopi", "1", TransactionType.EXPENSE, null));
        assertEquals("Saldo tidak cukup (tersisa Rp 0).", tooMuch.getMessage());
        assertEquals(2, finance.countTransactions(1));

        // other users have their own balance
        assertThrows(ValidationException.class,
                () -> finance.addTransaction(2, "Kopi", 1L, TransactionType.EXPENSE, null));
    }

    @Test
    void editsCannotMakeTheBalanceNegative() throws Exception {
        TransactionRepository repo = new TransactionRepository();
        FinanceUseCase finance = new FinanceUseCase(repo);
        Transaction salary = finance.addTransaction(1, "Gaji", 1_000L, TransactionType.INCOME, null);
        Transaction lunch = finance.addTransaction(1, "Makan", 400L, TransactionType.EXPENSE, null);

        // raising the expense above the available money is rejected and nothing is changed
        ValidationException raise = assertThrows(ValidationException.class,
                () -> finance.updateTransaction(1, lunch.getId(), "Makan besar", 1_500L, TransactionType.EXPENSE, null));
        assertEquals("Saldo tidak cukup (tersisa Rp 600).", raise.getMessage());
        assertEquals(400L, repo.findById(lunch.getId()).orElseThrow().getAmount());
        assertEquals("Makan", repo.findById(lunch.getId()).orElseThrow().getDescription());

        // lowering the income below what was already spent is rejected too
        assertThrows(ValidationException.class,
                () -> finance.updateTransaction(1, salary.getId(), "Gaji", 100L, TransactionType.INCOME, null));
        // turning the income into an expense is rejected as well
        assertThrows(ValidationException.class,
                () -> finance.updateTransaction(1, salary.getId(), "Gaji", 1_000L, TransactionType.EXPENSE, null));

        // changes that keep the balance non-negative (or improve it) are fine
        finance.updateTransaction(1, lunch.getId(), "Makan siang", 600L, TransactionType.EXPENSE, null);
        finance.updateTransaction(1, lunch.getId(), "Makan siang", 100L, TransactionType.EXPENSE, null);
        finance.updateTransaction(1, salary.getId(), "Gaji naik", 2_000L, TransactionType.INCOME, null);
        assertEquals(1_900L, finance.getBalance(1));
    }

    @Test
    void addTransactionOnKeepsTheGivenTimeAndStillAppliesTheRules() throws Exception {
        TransactionRepository repo = new TransactionRepository();
        FinanceUseCase finance = new FinanceUseCase(repo);
        LocalDateTime when = LocalDateTime.of(2026, 3, 5, 9, 30);

        Transaction income = finance.addTransactionOn(1, "Sewa", 1_000L, TransactionType.INCOME, "/uploads/a.png", when);
        assertEquals(when, income.getCreatedAt());
        assertEquals("/uploads/a.png", repo.findById(income.getId()).orElseThrow().getProofPath());

        assertThrows(ValidationException.class,
                () -> finance.addTransactionOn(1, "Sewa", 1_000L, TransactionType.INCOME, null, null));
        assertThrows(ValidationException.class,
                () -> finance.addTransactionOn(1, "Listrik", 5_000L, TransactionType.EXPENSE, null, when));
        assertThrows(ValidationException.class,
                () -> finance.addTransactionOn(1, " ", 10L, TransactionType.INCOME, null, when));
        assertEquals(1, finance.countTransactions(1));
    }
}
