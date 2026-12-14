package org.delcom.ifs25015springbootcatatankeuangan.domain.repository;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Debt;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.DebtType;

import java.time.LocalDate;
import java.util.List;

/**
 * Repository port for managing {@link Debt} records.
 */
public interface IDebtRepository extends IRepository<Debt, Integer> {

    Debt create(int userId, String personName, long amount, DebtType type, LocalDate dueDate, String note);

    List<Debt> findByUserId(int userId);

    Debt update(Debt debt);
}
