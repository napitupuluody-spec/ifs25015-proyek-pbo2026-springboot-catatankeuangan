package org.delcom.ifs25015springbootcatatankeuangan.adapter.repository;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.SortOption;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Transaction;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TransactionType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.ITransactionRepository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * In-memory {@link ITransactionRepository} adapter for fast unit testing.
 */
public class TransactionRepository extends InMemoryRepository<Transaction> implements ITransactionRepository {

    @Override
    protected int getId(Transaction entity) {
        return entity.getId();
    }

    @Override
    public synchronized Transaction create(
            int userId,
            String description,
            long amount,
            TransactionType type,
            String proofPath
    ) {
        Transaction tx = new Transaction(
                nextId(),
                userId,
                description,
                amount,
                type,
                proofPath,
                LocalDateTime.now()
        );
        return save(tx);
    }

    @Override
    public synchronized List<Transaction> findByUserId(int userId) {
        return findBy(tx -> tx.getUserId() == userId).stream()
                .sorted(SortOption.NEWEST_FIRST.comparator())
                .toList();
    }

    @Override
    public synchronized Transaction save(Transaction entity) {
        if (entity.getId() > 0) {
            return super.save(entity);
        }
        return super.save(new Transaction(
                nextId(),
                entity.getUserId(),
                entity.getDescription(),
                entity.getAmount(),
                entity.getType(),
                entity.getProofPath(),
                entity.getCreatedAt()
        ));
    }

    @Override
    public synchronized Transaction update(Transaction transaction) {
        return save(transaction);
    }

    @Override
    public synchronized int deleteByUserId(int userId) {
        List<Transaction> owned = findBy(tx -> tx.getUserId() == userId);
        owned.forEach(tx -> deleteById(tx.getId()));
        return owned.size();
    }
}
