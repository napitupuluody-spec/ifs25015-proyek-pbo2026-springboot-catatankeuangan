package org.delcom.ifs25015springbootcatatankeuangan;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Role;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.SortOption;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Transaction;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TransactionType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TransactionTypeFilter;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.User;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.DomainException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DomainEntityTest {

    @Test
    void testsUserEntityAndRoles() {
        User admin = new User(1, "admin", "hash", "Admin", Role.ADMIN, "/uploads/a.png");
        User defaultRoleUser = new User(2, "u2", "hash2", "User Two", null, null);

        assertEquals(1, admin.getId());
        assertEquals("admin", admin.getUsername());
        assertEquals("hash", admin.getPasswordHash());
        assertEquals("Admin", admin.getFullName());
        assertEquals(Role.ADMIN, admin.getRole());
        assertEquals("/uploads/a.png", admin.getPhotoPath());
        assertTrue(admin.isAdmin());

        assertFalse(defaultRoleUser.isAdmin());
        defaultRoleUser.setPasswordHash("newHash");
        defaultRoleUser.setFullName("Updated Name");
        defaultRoleUser.setRole(Role.ADMIN);
        defaultRoleUser.setPhotoPath("/uploads/u2.png");
        assertTrue(defaultRoleUser.isAdmin());
        defaultRoleUser.setRole(null);
        assertEquals(Role.USER, defaultRoleUser.getRole());
        assertEquals("newHash", defaultRoleUser.getPasswordHash());
        assertEquals("Updated Name", defaultRoleUser.getFullName());
        assertEquals("/uploads/u2.png", defaultRoleUser.getPhotoPath());

        User copy = new User(1, "other", "h", "O", Role.USER, null);
        assertEquals(admin, admin);
        assertEquals(admin, copy);
        assertNotEquals(admin, defaultRoleUser);
        assertNotEquals(admin, "not-a-user");
        assertEquals(admin.hashCode(), copy.hashCode());
        assertTrue(admin.toString().contains("admin"));
    }

    @Test
    void testsTransactionEntityAndFiltersAndSorting() {
        LocalDateTime t1 = LocalDateTime.of(2026, 5, 1, 9, 0);
        LocalDateTime t2 = LocalDateTime.of(2026, 5, 2, 10, 0);

        Transaction income = new Transaction(1, 10, "Gaji", 5_000_000L, TransactionType.INCOME, "/uploads/p1.png", t1);
        Transaction expense = new Transaction(2, 10, "Belanja", 150_000L, null, null, null);

        assertEquals(5_000_000L, income.signedAmount());
        assertEquals(-150_000L, expense.signedAmount());
        assertEquals(TransactionType.EXPENSE, expense.getType());
        assertNotNull(expense.getCreatedAt());

        expense.setDescription("Makan Siang");
        expense.setAmount(35_000L);
        expense.setType(TransactionType.INCOME);
        expense.setProofPath("/uploads/p2.png");
        assertEquals(35_000L, expense.getAmount());
        assertEquals("/uploads/p2.png", expense.getProofPath());
        expense.setType(null);
        assertEquals(TransactionType.EXPENSE, expense.getType());

        assertEquals(income, income);
        assertEquals(income, new Transaction(1, 99, "X", 1L, TransactionType.EXPENSE, null, t2));
        assertNotEquals(income, expense);
        assertNotEquals(income, "not-tx");
        assertEquals(income.hashCode(), new Transaction(1, 2, "Y", 1L, TransactionType.INCOME, null, t1).hashCode());
        assertTrue(income.toString().contains("Gaji"));

        assertEquals("Pemasukan", TransactionType.INCOME.label());
        assertEquals("Pengeluaran", TransactionType.EXPENSE.label());

        assertEquals("Semua Tipe", TransactionTypeFilter.ALL.label());
        assertTrue(TransactionTypeFilter.ALL.matches(income));
        assertTrue(TransactionTypeFilter.INCOME.matches(income));
        assertFalse(TransactionTypeFilter.INCOME.matches(expense));
        assertTrue(TransactionTypeFilter.EXPENSE.matches(expense));
        assertFalse(TransactionTypeFilter.EXPENSE.matches(income));
        assertFalse(TransactionTypeFilter.ALL.matches(null));

        Transaction newer = new Transaction(3, 10, "Bonus", 1_000_000L, TransactionType.INCOME, null, t2);
        List<Transaction> list = List.of(income, newer, expense);
        for (SortOption opt : SortOption.values()) {
            assertNotNull(opt.label());
            assertEquals(3, list.stream().sorted(opt.comparator()).toList().size());
        }

        AiGeneratedTransaction ai = new AiGeneratedTransaction("Kopi", 25_000L, TransactionType.EXPENSE);
        assertEquals("Kopi", ai.description());
        assertEquals(25_000L, ai.amount());
        assertEquals(TransactionType.EXPENSE, ai.type());
    }

    @Test
    void testsDomainExceptions() {
        DomainException d1 = new DomainException("err");
        DomainException d2 = new DomainException("err2", new RuntimeException("root"));
        EntityNotFoundException e = new EntityNotFoundException("missing");
        ValidationException v = new ValidationException("invalid");

        assertEquals("err", d1.getMessage());
        assertEquals("root", d2.getCause().getMessage());
        assertEquals("missing", e.getMessage());
        assertEquals("invalid", v.getMessage());
    }

    @Test
    void sortOptionsOrderTransactionsWithIdAsTieBreaker() {
        LocalDateTime t = LocalDateTime.of(2026, 5, 1, 9, 0);
        Transaction gaji = new Transaction(1, 1, "Gaji", 500L, TransactionType.INCOME, null, t);
        Transaction makan = new Transaction(2, 1, "Makan", 500L, TransactionType.EXPENSE, null, t);
        Transaction bonus = new Transaction(3, 1, "Bonus", 900L, TransactionType.INCOME, null, t);
        List<Transaction> shuffled = List.of(bonus, makan, gaji);

        assertEquals(List.of(gaji, makan, bonus), shuffled.stream().sorted(SortOption.ID_ASC.comparator()).toList());
        assertEquals(List.of(gaji, makan, bonus), shuffled.stream().sorted(SortOption.AMOUNT_ASC.comparator()).toList());
        assertEquals(List.of(bonus, gaji, makan), shuffled.stream().sorted(SortOption.AMOUNT_DESC.comparator()).toList());
        assertEquals(List.of(gaji, bonus, makan), shuffled.stream().sorted(SortOption.INCOME_FIRST.comparator()).toList());
        assertEquals(List.of(makan, gaji, bonus), shuffled.stream().sorted(SortOption.EXPENSE_FIRST.comparator()).toList());
        assertEquals("Pemasukan Dulu", SortOption.INCOME_FIRST.label());
        assertEquals("Pengeluaran Dulu", SortOption.EXPENSE_FIRST.label());
        assertEquals("Urutan ID", SortOption.ID_ASC.label());
    }
}
