package org.delcom.ifs25015springbootcatatankeuangan;

import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.DebtRepository;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Debt;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.DebtType;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DebtRepositoryTest {

    private static final LocalDate DUE = LocalDate.of(2026, 12, 31);

    @Test
    void createAssignsIncrementingIdsAndFindsByUserInIdOrder() {
        DebtRepository repo = new DebtRepository();
        Debt first = repo.create(1, "A", 10L, DebtType.PAYABLE, DUE, null);
        Debt second = repo.create(2, "B", 20L, DebtType.RECEIVABLE, DUE, "n");
        Debt third = repo.create(1, "C", 30L, DebtType.PAYABLE, DUE, null);

        assertEquals(1, first.getId());
        assertEquals(2, second.getId());
        assertEquals(List.of(first.getId(), third.getId()), repo.findByUserId(1).stream().map(Debt::getId).toList());
        assertTrue(repo.findByUserId(9).isEmpty());
    }

    @Test
    void updatePersistsChangesAndDeleteRemovesRecords() {
        DebtRepository repo = new DebtRepository();
        Debt debt = repo.create(1, "A", 10L, DebtType.PAYABLE, DUE, null);
        debt.markSettled(LocalDateTime.of(2026, 12, 1, 8, 0));
        repo.update(debt);

        assertTrue(repo.findById(debt.getId()).orElseThrow().isSettled());
        assertTrue(repo.deleteById(debt.getId()));
        assertFalse(repo.deleteById(debt.getId()));
    }
}
