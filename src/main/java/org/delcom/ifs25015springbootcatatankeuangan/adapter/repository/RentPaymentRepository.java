package org.delcom.ifs25015springbootcatatankeuangan.adapter.repository;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.RentPayment;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.IRentPaymentRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/**
 * In-memory {@link IRentPaymentRepository} adapter for fast unit testing.
 */
public class RentPaymentRepository extends InMemoryRepository<RentPayment> implements IRentPaymentRepository {

    @Override
    protected int getId(RentPayment entity) {
        return entity.id();
    }

    @Override
    public synchronized RentPayment create(
            int userId,
            int tenantId,
            LocalDate period,
            long amount,
            LocalDateTime paidAt,
            int transactionId
    ) {
        return save(new RentPayment(nextId(), userId, tenantId, period, amount, paidAt, transactionId));
    }

    @Override
    public synchronized List<RentPayment> findByUserId(int userId) {
        return findBy(payment -> payment.userId() == userId).stream()
                .sorted(Comparator.comparingInt(RentPayment::id))
                .toList();
    }
}
