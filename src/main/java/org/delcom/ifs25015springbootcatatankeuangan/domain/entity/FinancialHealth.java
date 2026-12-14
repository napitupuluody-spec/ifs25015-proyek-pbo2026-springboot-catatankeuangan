package org.delcom.ifs25015springbootcatatankeuangan.domain.entity;

import java.util.List;

/**
 * Result of a financial health evaluation.
 *
 * @param score                   overall score from 0 to 100
 * @param level                   qualitative rating of {@code score}
 * @param savingsRate             (income - expense) / income over the last 30 days; {@code 0} without income
 * @param runwayDays              estimated days the balance lasts at the 30-day spending pace;
 *                                {@link #RUNWAY_UNLIMITED} when there is no spending
 * @param income30                income of the last 30 days
 * @param expense30               expense of the last 30 days
 * @param balance                 all-time balance
 * @param outstandingPayable      unsettled hutang
 * @param outstandingReceivable   unsettled piutang
 * @param overduePayableCount     unsettled hutang past their due date
 * @param tips                    rule-based advice, never empty
 */
public record FinancialHealth(
        int score,
        HealthLevel level,
        double savingsRate,
        long runwayDays,
        long income30,
        long expense30,
        long balance,
        long outstandingPayable,
        long outstandingReceivable,
        int overduePayableCount,
        List<String> tips
) {

    /** Marker for {@link #runwayDays} meaning "no spending, balance does not run out". */
    public static final long RUNWAY_UNLIMITED = -1L;

    /**
     * Whether the balance never runs out at the current spending pace.
     *
     * @return {@code true} when {@link #runwayDays} is {@link #RUNWAY_UNLIMITED}
     */
    public boolean isRunwayUnlimited() {
        return runwayDays == RUNWAY_UNLIMITED;
    }
}
