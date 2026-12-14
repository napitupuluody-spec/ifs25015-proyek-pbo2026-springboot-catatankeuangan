package org.delcom.ifs25015springbootcatatankeuangan.domain.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Rent paid by a tenant for one month. The matching income transaction is referenced by {@code transactionId}.
 *
 * @param id            record ID
 * @param userId        owner user ID
 * @param tenantId      paying tenant
 * @param period        first day of the month that was paid
 * @param amount        amount in Rupiah
 * @param paidAt        payment time
 * @param transactionId ID of the income transaction created for this payment
 */
public record RentPayment(
        int id,
        int userId,
        int tenantId,
        LocalDate period,
        long amount,
        LocalDateTime paidAt,
        int transactionId
) {
}
