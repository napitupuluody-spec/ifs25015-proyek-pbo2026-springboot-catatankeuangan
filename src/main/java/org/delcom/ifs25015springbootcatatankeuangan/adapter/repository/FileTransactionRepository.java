package org.delcom.ifs25015springbootcatatankeuangan.adapter.repository;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Transaction;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TransactionType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.ITransactionRepository;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Predicate;

/**
 * File-backed {@link ITransactionRepository} used by the console UI so that records survive between runs.
 *
 * <p>Each transaction is stored as one tab-separated line:
 * {@code id, userId, createdAt, type, amount, proofPath, description}. Tabs, new lines and backslashes
 * inside text fields are escaped. New identifiers follow the rule {@code max(existing id) + 1}
 * (or {@code 1} when the file is empty), so an ID may be reused after its record was the last one deleted
 * and numbering restarts at 1 after a reset.</p>
 */
public class FileTransactionRepository implements ITransactionRepository {

    private static final int FIELD_COUNT = 7;

    private final Path file;
    private final TreeMap<Integer, Transaction> store = new TreeMap<>();

    public FileTransactionRepository(Path file) {
        this.file = Objects.requireNonNull(file, "file tidak boleh null").toAbsolutePath().normalize();
        load();
    }

    @Override
    public synchronized Transaction save(Transaction entity) {
        Transaction toStore = store.containsKey(entity.getId())
                ? entity
                : new Transaction(
                nextId(),
                entity.getUserId(),
                entity.getDescription(),
                entity.getAmount(),
                entity.getType(),
                entity.getProofPath(),
                entity.getCreatedAt()
        );
        store.put(toStore.getId(), toStore);
        persist();
        return toStore;
    }

    @Override
    public synchronized Transaction create(
            int userId,
            String description,
            long amount,
            TransactionType type,
            String proofPath
    ) {
        return save(new Transaction(0, userId, description, amount, type, proofPath, LocalDateTime.now()));
    }

    @Override
    public synchronized Transaction update(Transaction transaction) {
        store.put(transaction.getId(), transaction);
        persist();
        return transaction;
    }

    @Override
    public synchronized Optional<Transaction> findById(Integer id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public synchronized List<Transaction> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public synchronized List<Transaction> findBy(Predicate<Transaction> predicate) {
        return store.values().stream().filter(predicate).toList();
    }

    @Override
    public synchronized List<Transaction> findByUserId(int userId) {
        return findBy(tx -> tx.getUserId() == userId);
    }

    @Override
    public synchronized boolean deleteById(Integer id) {
        if (id == null || store.remove(id) == null) {
            return false;
        }
        persist();
        return true;
    }

    @Override
    public synchronized int deleteByUserId(int userId) {
        int before = store.size();
        store.values().removeIf(tx -> tx.getUserId() == userId);
        int removed = before - store.size();
        if (removed > 0) {
            persist();
        }
        return removed;
    }

    private int nextId() {
        return store.isEmpty() ? 1 : store.lastKey() + 1;
    }

    private void load() {
        if (!Files.exists(file)) {
            return;
        }
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                if (!line.isBlank()) {
                    Transaction tx = parse(line);
                    store.put(tx.getId(), tx);
                }
            }
        } catch (IOException ex) {
            throw new UncheckedIOException("Gagal membaca file data transaksi: " + file, ex);
        }
    }

    private void persist() {
        List<String> lines = store.values().stream().map(FileTransactionRepository::serialize).toList();
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new UncheckedIOException("Gagal menyimpan file data transaksi: " + file, ex);
        }
    }

    private static String serialize(Transaction tx) {
        return tx.getId()
                + "\t" + tx.getUserId()
                + "\t" + tx.getCreatedAt()
                + "\t" + tx.getType().name()
                + "\t" + tx.getAmount()
                + "\t" + (tx.getProofPath() == null ? "" : escape(tx.getProofPath()))
                + "\t" + escape(tx.getDescription());
    }

    private static Transaction parse(String line) {
        String[] fields = line.split("\t", -1);
        if (fields.length != FIELD_COUNT) {
            throw new IllegalStateException("Format data transaksi tidak valid: " + line);
        }
        try {
            return new Transaction(
                    Integer.parseInt(fields[0]),
                    Integer.parseInt(fields[1]),
                    unescape(fields[6]),
                    Long.parseLong(fields[4]),
                    TransactionType.valueOf(fields[3]),
                    fields[5].isEmpty() ? null : unescape(fields[5]),
                    LocalDateTime.parse(fields[2])
            );
        } catch (RuntimeException ex) {
            throw new IllegalStateException("Format data transaksi tidak valid: " + line, ex);
        }
    }

    static String escape(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("\t", "\\t")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }

    static String unescape(String value) {
        StringBuilder sb = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '\\' && i + 1 < value.length()) {
                char next = value.charAt(++i);
                sb.append(switch (next) {
                    case 't' -> '\t';
                    case 'n' -> '\n';
                    case 'r' -> '\r';
                    default -> next;
                });
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
