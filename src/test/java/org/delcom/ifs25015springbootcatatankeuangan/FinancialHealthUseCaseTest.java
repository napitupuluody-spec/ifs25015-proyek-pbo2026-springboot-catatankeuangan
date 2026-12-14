package org.delcom.ifs25015springbootcatatankeuangan;

import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.DebtRepository;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.TransactionRepository;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.DebtType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.FinancialHealth;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.HealthLevel;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Transaction;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TransactionType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.ValidationException;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.DebtUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.FinanceUseCase;
import org.delcom.ifs25015springbootcatatankeuangan.usecase.FinancialHealthUseCase;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FinancialHealthUseCaseTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 8);

    private final TransactionRepository txRepo = new TransactionRepository();
    private final DebtRepository debtRepo = new DebtRepository();
    private final DebtUseCase debtUseCase = new DebtUseCase(debtRepo, new FinanceUseCase(txRepo));
    private final FinancialHealthUseCase health = new FinancialHealthUseCase(txRepo, debtUseCase);
    private int nextTxId = 1;

    private void tx(TransactionType type, long amount, LocalDate date) {
        txRepo.save(new Transaction(nextTxId++, 1, "t", amount, type, null, date.atTime(12, 0)));
    }

    private void income(long amount, LocalDate date) {
        tx(TransactionType.INCOME, amount, date);
    }

    private void expense(long amount, LocalDate date) {
        tx(TransactionType.EXPENSE, amount, date);
    }

    private boolean hasTip(FinancialHealth result, String fragment) {
        return result.tips().stream().anyMatch(t -> t.contains(fragment));
    }

    @Test
    void constructorRejectsNullDependencies() {
        assertThrows(NullPointerException.class, () -> new FinancialHealthUseCase(null, debtUseCase));
        assertThrows(NullPointerException.class, () -> new FinancialHealthUseCase(txRepo, null));
    }

    @Test
    void rejectsInvalidUserId() {
        assertThrows(ValidationException.class, () -> health.evaluate(0, TODAY));
    }

    @Test
    void reportsNoDataForABrandNewUser() throws Exception {
        FinancialHealth result = health.evaluate(1, TODAY);

        assertEquals(HealthLevel.BELUM_ADA_DATA, result.level());
        assertEquals(0, result.score());
        assertEquals(1, result.tips().size());
        assertTrue(hasTip(result, "Belum ada data"));
    }

    @Test
    void healthyUserGetsFullScoreAndHugeRunway() throws Exception {
        income(5_000_000L, TODAY);
        expense(25_000L, TODAY);

        FinancialHealth result = health.evaluate(1, TODAY);

        assertEquals(100, result.score());
        assertEquals(HealthLevel.SEHAT, result.level());
        assertEquals(0.995, result.savingsRate(), 1e-9);
        assertEquals(5_970L, result.runwayDays());
        assertEquals(5_000_000L, result.income30());
        assertEquals(25_000L, result.expense30());
        assertEquals(4_975_000L, result.balance());
        assertEquals(1, result.tips().size());
        assertTrue(hasTip(result, "sehat"));
    }

    @Test
    void noSpendingMeansUnlimitedRunway() throws Exception {
        income(1_000_000L, TODAY);

        FinancialHealth result = health.evaluate(1, TODAY);

        assertTrue(result.isRunwayUnlimited());
        assertEquals(100, result.score());
        assertEquals(1.0, result.savingsRate(), 1e-9);
    }

    @Test
    void overspendingGivesDangerAndWarnings() throws Exception {
        income(1_000_000L, TODAY);
        expense(1_500_000L, TODAY);

        FinancialHealth result = health.evaluate(1, TODAY);

        assertEquals(20, result.score());
        assertEquals(HealthLevel.BAHAYA, result.level());
        assertEquals(-0.5, result.savingsRate(), 1e-9);
        assertEquals(0L, result.runwayDays());
        assertEquals(-500_000L, result.balance());
        assertTrue(hasTip(result, "melebihi pemasukan"));
        assertTrue(hasTip(result, "hanya cukup sekitar 0 hari"));
        assertEquals(2, result.tips().size());
    }

    @Test
    void lowSavingsRateTriggersSavingsAdvice() throws Exception {
        income(1_000_000L, TODAY);
        expense(950_000L, TODAY);

        FinancialHealth result = health.evaluate(1, TODAY);

        assertTrue(hasTip(result, "sisihkan"));
        assertFalse(hasTip(result, "melebihi"));
        assertEquals(0.05, result.savingsRate(), 1e-9);
    }

    @Test
    void middleScoreIsWaspada() throws Exception {
        income(1_000_000L, TODAY);
        expense(850_000L, TODAY);

        FinancialHealth result = health.evaluate(1, TODAY);

        assertEquals(52, result.score());
        assertEquals(HealthLevel.WASPADA, result.level());
        assertEquals(5L, result.runwayDays());
    }

    @Test
    void thirtyDayWindowIncludesBothEdgesAndIgnoresOutsideDates() throws Exception {
        income(100L, TODAY.minusDays(29));
        income(200L, TODAY.minusDays(30));
        expense(10L, TODAY);
        expense(20L, TODAY.plusDays(1));

        FinancialHealth result = health.evaluate(1, TODAY);

        assertEquals(100L, result.income30());
        assertEquals(10L, result.expense30());
        assertEquals(270L, result.balance());
    }

    @Test
    void oldActivityOnlyGivesZeroRunwayWithoutSpending() throws Exception {
        income(100L, TODAY.minusDays(60));
        expense(100L, TODAY.minusDays(59));

        FinancialHealth result = health.evaluate(1, TODAY);

        assertEquals(0L, result.balance());
        assertEquals(0L, result.runwayDays());
        assertFalse(result.isRunwayUnlimited());
        assertEquals(0.0, result.savingsRate(), 1e-9);
    }

    @Test
    void oldPositiveBalanceWithoutRecentIncomeSkipsSavingsAdvice() throws Exception {
        income(500_000L, TODAY.minusDays(100));

        FinancialHealth result = health.evaluate(1, TODAY);

        assertTrue(result.isRunwayUnlimited());
        assertFalse(hasTip(result, "sisihkan"));
        assertFalse(hasTip(result, "melebihi"));
        // savings 0, runway unlimited 100, no debt 100 -> 0.4 + 0.2 = 0.6
        assertEquals(60, result.score());
        assertEquals(HealthLevel.WASPADA, result.level());
    }

    @Test
    void outstandingHutangReducesTheDebtComponent() throws Exception {
        income(1_000_000L, TODAY);
        debtUseCase.addDebt(1, "Budi", 500_000L, DebtType.PAYABLE, TODAY.plusDays(10), null);
        debtUseCase.addDebt(1, "Ani", 900_000L, DebtType.RECEIVABLE, TODAY.plusDays(10), null);

        FinancialHealth result = health.evaluate(1, TODAY);

        // savings 100, runway unlimited 100, debt 1 - 500k/(1M+1M) = 0.75 -> 0.4+0.4+0.15 = 0.95
        assertEquals(95, result.score());
        assertEquals(500_000L, result.outstandingPayable());
        assertEquals(900_000L, result.outstandingReceivable());
        assertEquals(0, result.overduePayableCount());
        assertFalse(hasTip(result, "jatuh tempo"));
    }

    @Test
    void overdueHutangIsPenalizedAndAdvertised() throws Exception {
        income(1_000_000L, TODAY);
        debtUseCase.addDebt(1, "Budi", 500_000L, DebtType.PAYABLE, TODAY.minusDays(2), null);

        FinancialHealth result = health.evaluate(1, TODAY);

        // debt part = 0.75 - 0.25 = 0.5 -> 0.4 + 0.4 + 0.1 = 0.9
        assertEquals(90, result.score());
        assertEquals(1, result.overduePayableCount());
        assertTrue(hasTip(result, "1 hutang yang sudah jatuh tempo"));
    }

    @Test
    void debtPartNeverGoesBelowZero() throws Exception {
        income(1_000_000L, TODAY);
        for (int i = 0; i < 5; i++) {
            debtUseCase.addDebt(1, "Kreditur " + i, 100_000L, DebtType.PAYABLE, TODAY.minusDays(1), null);
        }

        FinancialHealth result = health.evaluate(1, TODAY);

        assertEquals(80, result.score());
    }

    @Test
    void userWithOnlyHutangAndNoMoneyScoresZero() throws Exception {
        debtUseCase.addDebt(1, "Budi", 100_000L, DebtType.PAYABLE, TODAY.plusDays(5), null);

        FinancialHealth result = health.evaluate(1, TODAY);

        assertEquals(0, result.score());
        assertEquals(HealthLevel.BAHAYA, result.level());
        assertEquals(100_000L, result.outstandingPayable());
    }
}
