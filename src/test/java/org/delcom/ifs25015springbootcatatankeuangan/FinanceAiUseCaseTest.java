package org.delcom.ifs25015springbootcatatankeuangan;

import org.delcom.ifs25015springbootcatatankeuangan.adapter.ai.InMemoryFinanceAiService;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.TransactionRepository;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Transaction;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TransactionType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.ValidationException;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.FinanceAiUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.FinanceUseCase;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FinanceAiUseCaseTest {

    @Test
    void generatesAndSavesTransactions() throws Exception {
        FinanceUseCase financeUseCase = new FinanceUseCase(new TransactionRepository());
        FinanceAiUseCase aiUseCase = new FinanceAiUseCase(new InMemoryFinanceAiService(), financeUseCase);

        assertThrows(ValidationException.class, () -> aiUseCase.generateTransactions(null));
        assertThrows(ValidationException.class, () -> aiUseCase.generateTransactions("   "));

        List<AiGeneratedTransaction> generated = aiUseCase.generateTransactions("Terima gaji bulanan");
        assertEquals(2, generated.size());

        List<Transaction> saved = aiUseCase.saveGeneratedTransactions(1, generated);
        assertEquals(2, saved.size());
        assertEquals(4_750_000L, financeUseCase.getBalance(1));

        assertThrows(ValidationException.class, () -> aiUseCase.saveGeneratedTransactions(1, null));
        assertThrows(ValidationException.class, () -> aiUseCase.saveGeneratedTransactions(1, List.of()));
        assertThrows(ValidationException.class,
                () -> aiUseCase.saveGeneratedTransactions(1, Arrays.asList((AiGeneratedTransaction) null)));
    }

    @Test
    void savesIncomesBeforeExpensesAndFailsFastOnNullItems() throws Exception {
        TransactionRepository repo = new TransactionRepository();
        FinanceUseCase financeUseCase = new FinanceUseCase(repo);
        FinanceAiUseCase aiUseCase = new FinanceAiUseCase(new InMemoryFinanceAiService(), financeUseCase);

        // the AI lists the expense first; it must still be accepted because the income is saved first
        List<AiGeneratedTransaction> expenseFirst = List.of(
                new AiGeneratedTransaction("Makan", 35_000L, TransactionType.EXPENSE),
                new AiGeneratedTransaction("Gaji", 5_000_000L, TransactionType.INCOME)
        );
        List<Transaction> saved = aiUseCase.saveGeneratedTransactions(1, expenseFirst);

        assertEquals(TransactionType.INCOME, saved.get(0).getType());
        assertEquals(TransactionType.EXPENSE, saved.get(1).getType());
        assertEquals(4_965_000L, financeUseCase.getBalance(1));

        // a null item anywhere must reject the whole batch before anything is saved
        List<AiGeneratedTransaction> withNull = Arrays.asList(
                new AiGeneratedTransaction("Bonus", 100L, TransactionType.INCOME), null);
        assertThrows(ValidationException.class, () -> aiUseCase.saveGeneratedTransactions(1, withNull));
        assertEquals(2, financeUseCase.countTransactions(1));
    }
}
