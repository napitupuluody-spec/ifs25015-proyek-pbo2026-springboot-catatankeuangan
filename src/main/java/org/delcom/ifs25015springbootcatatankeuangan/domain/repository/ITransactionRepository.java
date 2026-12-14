package org.delcom.ifs25015springbootcatatankeuangan.domain.repository;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Transaction;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TransactionType;

import java.util.List;

/**
 * Repository port for managing {@link Transaction} records.
 */
public interface ITransactionRepository extends IRepository<Transaction, Integer> {

    Transaction create(int userId, String description, long amount, TransactionType type, String proofPath);

    List<Transaction> findByUserId(int userId);

    Transaction update(Transaction transaction);

    /**
     * Removes every transaction owned by {@code userId}.
     *
     * @param userId owner user ID
     * @return number of removed transactions
     */
    int deleteByUserId(int userId);
}
