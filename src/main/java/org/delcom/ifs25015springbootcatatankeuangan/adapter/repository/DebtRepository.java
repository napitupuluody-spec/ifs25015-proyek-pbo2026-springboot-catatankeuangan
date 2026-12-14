package org.delcom.ifs25015springbootcatatankeuangan.adapter.repository;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Debt;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.DebtType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.IDebtRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/**
 * In-memory {@link IDebtRepository} adapter for fast unit testing.
 */
public class DebtRepository extends InMemoryRepository<Debt> implements IDebtRepository {

    @Override
    protected int getId(Debt entity) {
        return entity.getId();
    }

    @Override
    public synchronized Debt create(
            int userId,
            String personName,
            long amount,
            DebtType type,
            LocalDate dueDate,
            String note
    ) {
        return save(new Debt(nextId(), userId, personName, amount, type, dueDate, note, false, null, LocalDateTime.now()));
    }

    @Override
    public synchronized List<Debt> findByUserId(int userId) {
        return findBy(debt -> debt.getUserId() == userId).stream()
                .sorted(Comparator.comparingInt(Debt::getId))
                .toList();
    }

    @Override
    public synchronized Debt update(Debt debt) {
        return save(debt);
    }
}
