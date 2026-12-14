package org.delcom.ifs25015springbootcatatankeuangan;

import org.delcom.ifs25015springbootcatatankeuangan.adapter.repository.FileTransactionRepository;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Transaction;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TransactionType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileTransactionRepositoryTest {

    private static final String VALID_LINE = "5\t1\t2026-05-01T09:00\tINCOME\t1000\t\tGaji";

    @Test
    void assignsMaxPlusOneIdsAndReusesTheLastIdAfterDeletion(@TempDir Path dir) {
        FileTransactionRepository repo = new FileTransactionRepository(dir.resolve("t.tsv"));

        assertEquals(1, repo.create(1, "A", 100L, TransactionType.INCOME, null).getId());
        assertEquals(2, repo.create(1, "B", 200L, TransactionType.EXPENSE, "/uploads/b.png").getId());
        assertEquals(3, repo.create(1, "C", 300L, TransactionType.INCOME, null).getId());

        assertTrue(repo.deleteById(2));
        assertEquals(4, repo.create(1, "D", 400L, TransactionType.INCOME, null).getId());

        assertTrue(repo.deleteById(4));
        assertEquals(4, repo.create(1, "E", 500L, TransactionType.EXPENSE, null).getId());

        assertEquals(2, repo.deleteByUserId(1) - 1);
        assertEquals(1, repo.create(1, "F", 600L, TransactionType.INCOME, null).getId());
    }

    @Test
    void persistsAcrossInstancesIncludingSpecialCharacters(@TempDir Path dir) {
        Path file = dir.resolve("nested").resolve("t.tsv");
        FileTransactionRepository first = new FileTransactionRepository(file);
        String tricky = "tab\there\nnewline\rreturn\\backslash";
        Transaction saved = first.create(7, tricky, 12_345L, TransactionType.EXPENSE, "/uploads/bukti\t1.png");
        first.create(7, "Polos", 1L, TransactionType.INCOME, null);

        FileTransactionRepository second = new FileTransactionRepository(file);
        List<Transaction> all = second.findAll();

        assertEquals(2, all.size());
        Transaction reloaded = second.findById(saved.getId()).orElseThrow();
        assertEquals(tricky, reloaded.getDescription());
        assertEquals("/uploads/bukti\t1.png", reloaded.getProofPath());
        assertEquals(12_345L, reloaded.getAmount());
        assertEquals(TransactionType.EXPENSE, reloaded.getType());
        assertEquals(7, reloaded.getUserId());
        assertEquals(saved.getCreatedAt(), reloaded.getCreatedAt());
        assertNull(all.get(1).getProofPath());
    }

    @Test
    void supportsSaveUpdateAndQueries(@TempDir Path dir) {
        Path file = dir.resolve("t.tsv");
        FileTransactionRepository repo = new FileTransactionRepository(file);

        assertTrue(repo.findById(null).isEmpty());
        assertTrue(repo.findById(99).isEmpty());
        assertFalse(repo.deleteById(null));
        assertFalse(repo.deleteById(99));

        Transaction created = repo.create(1, "Gaji", 1_000L, TransactionType.INCOME, null);
        Transaction other = repo.save(new Transaction(
                500, 2, "Orang lain", 50L, TransactionType.EXPENSE, null, LocalDateTime.of(2026, 1, 2, 3, 4)));
        assertEquals(2, other.getId());

        Transaction same = repo.save(created);
        assertEquals(created.getId(), same.getId());
        created.setDescription("Gaji Revisi");
        repo.update(created);

        assertEquals("Gaji Revisi", new FileTransactionRepository(file).findById(1).orElseThrow().getDescription());
        assertEquals(1, repo.findByUserId(1).size());
        assertEquals(1, repo.findByUserId(2).size());
        assertEquals(1, repo.findBy(tx -> tx.getType() == TransactionType.INCOME).size());
        assertEquals(2, repo.findAll().size());
    }

    @Test
    void deleteByUserIdOnlyWritesWhenSomethingWasRemoved(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("t.tsv");
        FileTransactionRepository repo = new FileTransactionRepository(file);
        assertEquals(0, repo.deleteByUserId(1));
        assertFalse(Files.exists(file));

        repo.create(1, "A", 1L, TransactionType.INCOME, null);
        repo.create(2, "B", 1L, TransactionType.INCOME, null);
        assertEquals(1, repo.deleteByUserId(1));
        assertEquals(1, Files.readAllLines(file).size());
        assertEquals(0, repo.deleteByUserId(1));
    }

    @Test
    void ignoresBlankLinesAndDecodesEscapesWhenLoading(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("t.tsv");
        Files.writeString(file, VALID_LINE + "\n\n   \n"
                + "6\t1\t2026-05-02T10:00\tEXPENSE\t20\t/p\\\\q\\x\tA\\tB\\nC\\rD\\\n", StandardCharsets.UTF_8);

        FileTransactionRepository repo = new FileTransactionRepository(file);

        assertEquals(2, repo.findAll().size());
        Transaction second = repo.findById(6).orElseThrow();
        assertEquals("A\tB\nC\rD\\", second.getDescription());
        assertEquals("/p\\qx", second.getProofPath());
        assertEquals(7, repo.create(1, "Baru", 1L, TransactionType.INCOME, null).getId());
    }

    @Test
    void rejectsCorruptedFiles(@TempDir Path dir) throws Exception {
        Path wrongCount = dir.resolve("wrong-count.tsv");
        Files.writeString(wrongCount, "1\t2\t3\n");
        assertThrows(IllegalStateException.class, () -> new FileTransactionRepository(wrongCount));

        Path badNumber = dir.resolve("bad-number.tsv");
        Files.writeString(badNumber, "x\t1\t2026-05-01T09:00\tINCOME\t1000\t\tGaji\n");
        assertThrows(IllegalStateException.class, () -> new FileTransactionRepository(badNumber));

        Path badType = dir.resolve("bad-type.tsv");
        Files.writeString(badType, "1\t1\t2026-05-01T09:00\tOTHER\t1000\t\tGaji\n");
        assertThrows(IllegalStateException.class, () -> new FileTransactionRepository(badType));

        Path badDate = dir.resolve("bad-date.tsv");
        Files.writeString(badDate, "1\t1\tkemarin\tINCOME\t1000\t\tGaji\n");
        assertThrows(IllegalStateException.class, () -> new FileTransactionRepository(badDate));
    }

    @Test
    void reportsIoProblemsAndRejectsNullPath(@TempDir Path dir) throws Exception {
        assertThrows(NullPointerException.class, () -> new FileTransactionRepository(null));

        // the "file" is a directory -> reading fails
        assertThrows(UncheckedIOException.class, () -> new FileTransactionRepository(dir));

        // the parent "directory" is a regular file -> writing fails
        Path blocker = dir.resolve("blocker");
        Files.writeString(blocker, "x");
        FileTransactionRepository repo = new FileTransactionRepository(blocker.resolve("t.tsv"));
        assertThrows(UncheckedIOException.class, () -> repo.create(1, "A", 1L, TransactionType.INCOME, null));
    }
}
