package org.delcom.ifs25015springbootcatatankeuangan;

import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.RentPaymentRepository;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.RoomRepository;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.TenantRepository;
import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.TransactionRepository;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.RentPayment;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Room;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Tenant;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Transaction;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TransactionType;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KosRepositoryTest {

    private static final LocalDate DAY = LocalDate.of(2026, 5, 1);

    @Test
    void roomRepositoryCreatesFindsAndUpdates() {
        RoomRepository repo = new RoomRepository();
        Room a = repo.create(1, "A1", 100L, null);
        repo.create(2, "B1", 100L, null);
        Room c = repo.create(1, "A2", 100L, "n");

        assertEquals(List.of(a.getId(), c.getId()), repo.findByUserId(1).stream().map(Room::getId).toList());
        a.setName("A1b");
        repo.update(a);
        assertEquals("A1b", repo.findById(a.getId()).orElseThrow().getName());
        assertTrue(repo.deleteById(c.getId()));
    }

    @Test
    void tenantRepositoryCreatesFindsAndUpdates() {
        TenantRepository repo = new TenantRepository();
        Tenant a = repo.create(1, "Siti", null, 1, DAY);
        repo.create(2, "Dewi", "0812345", 2, DAY);
        Tenant c = repo.create(1, "Putri", null, 3, DAY);

        assertEquals(List.of(a.getId(), c.getId()), repo.findByUserId(1).stream().map(Tenant::getId).toList());
        assertTrue(a.isActive());
        a.moveOut(DAY.plusDays(3));
        repo.update(a);
        assertEquals(DAY.plusDays(3), repo.findById(a.getId()).orElseThrow().getMoveOutDate());
    }

    @Test
    void rentPaymentRepositoryCreatesAndFinds() {
        RentPaymentRepository repo = new RentPaymentRepository();
        RentPayment a = repo.create(1, 1, DAY, 100L, LocalDateTime.now(), 5);
        repo.create(2, 2, DAY, 100L, LocalDateTime.now(), 6);
        RentPayment c = repo.create(1, 1, DAY.plusMonths(1), 100L, LocalDateTime.now(), 7);

        assertEquals(List.of(a.id(), c.id()), repo.findByUserId(1).stream().map(RentPayment::id).toList());
        assertTrue(repo.findByUserId(9).isEmpty());
    }

    @Test
    void transactionRepositoryAssignsAnIdWhenSavingAnEntityWithoutOne() {
        TransactionRepository repo = new TransactionRepository();
        LocalDateTime when = LocalDateTime.of(2026, 1, 5, 9, 0);

        Transaction first = repo.save(new Transaction(0, 1, "A", 10L, TransactionType.INCOME, null, when));
        Transaction second = repo.save(new Transaction(0, 1, "B", 20L, TransactionType.EXPENSE, "/p", when));
        Transaction explicit = repo.save(new Transaction(50, 1, "C", 30L, TransactionType.INCOME, null, when));

        assertEquals(1, first.getId());
        assertEquals(2, second.getId());
        assertEquals(50, explicit.getId());
        assertEquals(when, first.getCreatedAt());
        assertEquals("/p", second.getProofPath());
        assertEquals(3, repo.findAll().size());
    }
}
