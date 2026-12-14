package org.delcom.ifs25015springbootcatatankeuangan.domain.repository;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.RentPayment;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository port for {@link RentPayment} records.
 */
public interface IRentPaymentRepository extends IRepository<RentPayment, Integer> {

    RentPayment create(
            int userId,
            int tenantId,
            LocalDate period,
            long amount,
            LocalDateTime paidAt,
            int transactionId
    );

    List<RentPayment> findByUserId(int userId);
}
