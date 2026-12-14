package org.delcom.ifs25015springbootcatatankeuangan.usecase;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.DebtSummary;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.FinancialHealth;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.HealthLevel;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Transaction;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TransactionType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.ValidationException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.ITransactionRepository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Computes a 0-100 financial health score and a runway estimate from the user's own data (no external AI).
 *
 * <p>Three components, each scored 0-100:</p>
 * <ul>
 *   <li><b>Savings rate (40%)</b> - share of the last 30 days' income that was not spent; 20% or more is full marks.</li>
 *   <li><b>Runway (40%)</b> - how many days the balance lasts at the last-30-days spending pace;
 *       90 days or more is full marks.</li>
 *   <li><b>Debt load (20%)</b> - unsettled hutang relative to (30-day income + positive balance),
 *       minus 25 points per overdue hutang.</li>
 * </ul>
 */
public class FinancialHealthUseCase {

    static final int WINDOW_DAYS = 30;
    static final double SAVINGS_TARGET = 0.20;
    static final double RUNWAY_TARGET_DAYS = 90.0;
    static final double OVERDUE_PENALTY = 0.25;
    static final int SEHAT_MIN_SCORE = 70;
    static final int WASPADA_MIN_SCORE = 40;
    static final long LOW_RUNWAY_DAYS = 30;
    static final double LOW_SAVINGS_RATE = 0.10;

    private final ITransactionRepository transactionRepository;
    private final DebtUseCase debtUseCase;

    public FinancialHealthUseCase(ITransactionRepository transactionRepository, DebtUseCase debtUseCase) {
        this.transactionRepository = Objects.requireNonNull(
                transactionRepository,
                "transactionRepository tidak boleh null"
        );
        this.debtUseCase = Objects.requireNonNull(debtUseCase, "debtUseCase tidak boleh null");
    }

    /**
     * Evaluates the user's financial health.
     *
     * @param userId owner user ID
     * @param today  reference date; the 30-day window is {@code today - 29 .. today}
     * @return evaluation result
     * @throws ValidationException if {@code userId <= 0}
     */
    public FinancialHealth evaluate(int userId, LocalDate today) throws ValidationException {
        DebtSummary debts = debtUseCase.summarize(userId, today);
        List<Transaction> transactions = transactionRepository.findByUserId(userId);

        LocalDate from = today.minusDays(WINDOW_DAYS - 1L);
        long income30 = 0;
        long expense30 = 0;
        long balance = 0;
        for (Transaction tx : transactions) {
            boolean income = tx.getType() == TransactionType.INCOME;
            balance += income ? tx.getAmount() : -tx.getAmount();
            if (isWithinWindow(tx.getCreatedAt().toLocalDate(), from, today)) {
                if (income) {
                    income30 += tx.getAmount();
                } else {
                    expense30 += tx.getAmount();
                }
            }
        }

        double savingsRate = income30 > 0 ? (double) (income30 - expense30) / income30 : 0.0;
        long runwayDays = computeRunwayDays(balance, expense30);

        if (transactions.isEmpty() && debts.openCount() == 0) {
            return new FinancialHealth(
                    0, HealthLevel.BELUM_ADA_DATA, savingsRate, runwayDays, income30, expense30, balance,
                    debts.totalPayable(), debts.totalReceivable(), debts.overduePayableCount(),
                    List.of("Belum ada data. Catat pemasukan dan pengeluaran untuk melihat skor Anda.")
            );
        }

        double savingsPart = clamp01(savingsRate / SAVINGS_TARGET);
        double runwayPart = runwayDays == FinancialHealth.RUNWAY_UNLIMITED
                ? 1.0
                : clamp01(runwayDays / RUNWAY_TARGET_DAYS);
        double debtPart = clamp01(debtRatio(debts, income30, balance) - OVERDUE_PENALTY * debts.overduePayableCount());

        int score = (int) Math.round((0.4 * savingsPart + 0.4 * runwayPart + 0.2 * debtPart) * 100);
        return new FinancialHealth(
                score, levelFor(score), savingsRate, runwayDays, income30, expense30, balance,
                debts.totalPayable(), debts.totalReceivable(), debts.overduePayableCount(),
                buildTips(income30, expense30, savingsRate, runwayDays, debts)
        );
    }

    private static boolean isWithinWindow(LocalDate date, LocalDate from, LocalDate to) {
        return !date.isBefore(from) && !date.isAfter(to);
    }

    private static long computeRunwayDays(long balance, long expense30) {
        if (expense30 == 0) {
            return balance > 0 ? FinancialHealth.RUNWAY_UNLIMITED : 0;
        }
        return balance > 0 ? (long) Math.floor(balance * (double) WINDOW_DAYS / expense30) : 0;
    }

    private static double debtRatio(DebtSummary debts, long income30, long balance) {
        if (debts.totalPayable() == 0) {
            return 1.0;
        }
        long capacity = income30 + Math.max(balance, 0);
        if (capacity == 0) {
            return 0.0;
        }
        return 1.0 - (double) debts.totalPayable() / capacity;
    }

    private static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    private static HealthLevel levelFor(int score) {
        if (score >= SEHAT_MIN_SCORE) {
            return HealthLevel.SEHAT;
        }
        return score >= WASPADA_MIN_SCORE ? HealthLevel.WASPADA : HealthLevel.BAHAYA;
    }

    private static List<String> buildTips(
            long income30,
            long expense30,
            double savingsRate,
            long runwayDays,
            DebtSummary debts
    ) {
        List<String> tips = new ArrayList<>();
        if (expense30 > income30) {
            tips.add("Pengeluaran 30 hari terakhir melebihi pemasukan. Kurangi pengeluaran yang tidak penting.");
        } else if (income30 > 0 && savingsRate < LOW_SAVINGS_RATE) {
            tips.add("Coba sisihkan minimal 10-20% dari pemasukan sebagai tabungan.");
        }
        if (runwayDays != FinancialHealth.RUNWAY_UNLIMITED && runwayDays < LOW_RUNWAY_DAYS) {
            tips.add("Saldo Anda hanya cukup sekitar " + runwayDays + " hari. Bangun dana darurat secepatnya.");
        }
        if (debts.overduePayableCount() > 0) {
            tips.add("Ada " + debts.overduePayableCount() + " hutang yang sudah jatuh tempo. Segera lunasi.");
        }
        if (tips.isEmpty()) {
            tips.add("Keuangan Anda terlihat sehat. Pertahankan kebiasaan ini!");
        }
        return tips;
    }
}
