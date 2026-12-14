package org.delcom.ifs25015springbootcatatankeuangan.domain.entity;

/**
 * Aggregated view of a user's outstanding (not yet settled) debts and receivables.
 *
 * @param totalPayable          sum of unsettled hutang
 * @param totalReceivable       sum of unsettled piutang
 * @param overduePayableCount   number of unsettled hutang past their due date
 * @param overdueReceivableCount number of unsettled piutang past their due date
 * @param openCount             number of unsettled records
 */
public record DebtSummary(
        long totalPayable,
        long totalReceivable,
        int overduePayableCount,
        int overdueReceivableCount,
        int openCount
) {

    /**
     * Net position: what others owe you minus what you owe.
     *
     * @return receivable minus payable
     */
    public long netPosition() {
        return totalReceivable - totalPayable;
    }

    /**
     * Total number of overdue records, both directions.
     *
     * @return overdue count
     */
    public int overdueCount() {
        return overduePayableCount + overdueReceivableCount;
    }
}
