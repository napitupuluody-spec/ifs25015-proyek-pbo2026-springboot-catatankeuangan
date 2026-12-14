package org.delcom.ifs25015springbootcatatankeuangan;

import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.TransactionRepository;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.UserRepository;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Role;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Transaction;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TransactionType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.User;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryRepositoryTest {

    @Test
    void testsUserRepositoryAndBaseCrud() {
        UserRepository repo = new UserRepository();
        assertTrue(repo.findById(null).isEmpty());
        assertTrue(repo.findByUsername(null).isEmpty());
        assertFalse(repo.deleteById(null));
        assertFalse(repo.deleteById(999));

        User alice = repo.create("alice", "hash", "Alice", Role.USER);
        alice.setFullName("Alice Updated");
        repo.update(alice);

        assertEquals(alice.getId(), repo.findById(alice.getId()).orElseThrow().getId());
        assertEquals("Alice Updated", repo.findByUsername(" ALICE ").orElseThrow().getFullName());
        assertTrue(repo.findByUsername("missing").isEmpty());
        assertEquals(1, repo.findAll().size());
        assertEquals(1, repo.findBy(u -> u.getRole() == Role.USER).size());

        assertTrue(repo.deleteById(alice.getId()));
        assertTrue(repo.findAll().isEmpty());
    }

    @Test
    void testsTransactionRepository() {
        TransactionRepository repo = new TransactionRepository();
        Transaction first = repo.create(1, "Modal", 500_000L, TransactionType.INCOME, null);
        Transaction second = repo.create(1, "Beli Kopi", 20_000L, TransactionType.EXPENSE, "/uploads/k.png");
        repo.create(2, "User Lain", 10_000L, TransactionType.EXPENSE, null);

        second.setDescription("Beli Kopi Susu");
        repo.update(second);

        List<Transaction> userOne = repo.findByUserId(1);
        assertEquals(2, userOne.size());
        assertEquals(second.getId(), userOne.getFirst().getId());
        assertEquals(first.getId(), userOne.getLast().getId());
        assertEquals(3, repo.findAll().size());
    }

    @Test
    void deleteByUserIdRemovesOnlyOwnedTransactions() {
        TransactionRepository repo = new TransactionRepository();
        repo.create(1, "A", 10L, TransactionType.INCOME, null);
        repo.create(1, "B", 20L, TransactionType.EXPENSE, null);
        repo.create(2, "C", 30L, TransactionType.INCOME, null);

        assertEquals(2, repo.deleteByUserId(1));
        assertEquals(0, repo.deleteByUserId(1));
        assertEquals(1, repo.findAll().size());
        assertEquals(2, repo.findAll().getFirst().getUserId());
    }
}
