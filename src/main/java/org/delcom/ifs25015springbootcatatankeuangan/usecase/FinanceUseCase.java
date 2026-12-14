package org.delcom.ifs25015springbootcatatankeuangan.usecase;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.SortOption;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Transaction;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TransactionType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TransactionTypeFilter;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.ValidationException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.ITransactionRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Use cases for personal cashflow transactions, balance calculations, filtering, and sorting.
 */
public class FinanceUseCase {

    private final ITransactionRepository transactionRepository;

    public FinanceUseCase(ITransactionRepository transactionRepository) {
        this.transactionRepository = Objects.requireNonNull(
                transactionRepository,
                "transactionRepository tidak boleh null"
        );
    }

    /**
     * Adds a transaction using numeric amount input.
     *
     * @param userId      owner user ID
     * @param description transaction description
     * @param amount      positive transaction amount
     * @param type        transaction type
     * @param proofPath   optional uploaded proof path
     * @return persisted transaction
     * @throws ValidationException if validation fails or an expense exceeds the current balance
     */
    public Transaction addTransaction(
            int userId,
            String description,
            long amount,
            TransactionType type,
            String proofPath
    ) throws ValidationException {
        return add(userId, description, amount, type, proofPath, null);
    }

    /**
     * Adds a transaction that happened at a given time (used for rent payments and sample data).
     *
     * @param userId      owner user ID
     * @param description transaction description
     * @param amount      positive transaction amount
     * @param type        transaction type
     * @param proofPath   optional uploaded proof path
     * @param when        time the transaction happened
     * @return persisted transaction
     * @throws ValidationException if validation fails, {@code when} is null, or an expense exceeds the balance
     */
    public Transaction addTransactionOn(
            int userId,
            String description,
            long amount,
            TransactionType type,
            String proofPath,
            LocalDateTime when
    ) throws ValidationException {
        if (when == null) {
            throw new ValidationException("Waktu transaksi wajib diisi.");
        }
        return add(userId, description, amount, type, proofPath, when);
    }

    private Transaction add(
            int userId,
            String description,
            long amount,
            TransactionType type,
            String proofPath,
            LocalDateTime when
    ) throws ValidationException {
        validateUserId(userId);
        String validDescription = validateDescription(description);
        validateAmount(amount);
        TransactionType validType = validateType(type);
        ensureBalanceStaysNonNegative(userId, effectOf(validType, amount));
        String normalizedProof = normalizeProofPath(proofPath);
        if (when == null) {
            return transactionRepository.create(userId, validDescription, amount, validType, normalizedProof);
        }
        return transactionRepository.save(new Transaction(0, userId, validDescription, amount, validType, normalizedProof, when));
    }

    /**
     * Adds a transaction by parsing textual amount input.
     *
     * @param userId      owner user ID
     * @param description transaction description
     * @param amountText  amount text (digits/numeric string)
     * @param type        transaction type
     * @param proofPath   optional uploaded proof path
     * @return persisted transaction
     * @throws ValidationException if text is non-numeric or validation fails
     */
    public Transaction addTransaction(
            int userId,
            String description,
            String amountText,
            TransactionType type,
            String proofPath
    ) throws ValidationException {
        long parsedAmount = parseAmountText(amountText);
        return addTransaction(userId, description, parsedAmount, type, proofPath);
    }

    /**
     * Updates an existing transaction owned by {@code userId}.
     *
     * @param userId        owner user ID
     * @param transactionId transaction ID
     * @param description   updated description
     * @param amount        updated amount
     * @param type          updated type
     * @param proofPath     optional updated proof path
     * @return updated transaction
     * @throws ValidationException     if input or ownership check fails
     * @throws EntityNotFoundException if transaction does not exist
     */
    public Transaction updateTransaction(
            int userId,
            int transactionId,
            String description,
            long amount,
            TransactionType type,
            String proofPath
    ) throws ValidationException, EntityNotFoundException {
        Transaction existing = requireOwnedTransaction(userId, transactionId);
        String validDescription = validateDescription(description);
        validateAmount(amount);
        TransactionType validType = validateType(type);
        ensureBalanceStaysNonNegative(userId, effectOf(validType, amount) - existing.signedAmount());
        existing.setDescription(validDescription);
        existing.setAmount(amount);
        existing.setType(validType);
        if (proofPath != null) {
            existing.setProofPath(normalizeProofPath(proofPath));
        }
        return transactionRepository.update(existing);
    }

    /**
     * Deletes a transaction owned by {@code userId}.
     *
     * @param userId        owner user ID
     * @param transactionId transaction ID
     * @throws ValidationException     if ID invalid or user does not own the record
     * @throws EntityNotFoundException if transaction does not exist
     */
    public void deleteTransaction(int userId, int transactionId)
            throws ValidationException, EntityNotFoundException {
        requireOwnedTransaction(userId, transactionId);
        transactionRepository.deleteById(transactionId);
    }

    /**
     * Deletes all transactions owned by {@code userId} (reset data).
     *
     * @param userId owner user ID
     * @return number of deleted transactions
     * @throws ValidationException if {@code userId <= 0}
     */
    public int resetTransactions(int userId) throws ValidationException {
        validateUserId(userId);
        return transactionRepository.deleteByUserId(userId);
    }

    /**
     * Retrieves a single transaction owned by {@code userId}.
     *
     * @param userId        owner user ID
     * @param transactionId transaction ID
     * @return matching transaction
     * @throws ValidationException     if ID invalid or ownership check fails
     * @throws EntityNotFoundException if transaction does not exist
     */
    public Transaction getTransaction(int userId, int transactionId)
            throws ValidationException, EntityNotFoundException {
        return requireOwnedTransaction(userId, transactionId);
    }

    /**
     * Lists transactions for {@code userId} filtered by keyword and type and ordered by {@code sortOption}.
     * Defaults to {@link SortOption#NEWEST_FIRST} and {@link TransactionTypeFilter#ALL}.
     *
     * @param userId     owner user ID
     * @param keyword    optional case-insensitive description substring filter
     * @param typeFilter optional transaction type filter
     * @param sortOption optional sort option (defaults to {@link SortOption#NEWEST_FIRST})
     * @return filtered and sorted list of transactions
     * @throws ValidationException if {@code userId <= 0}
     */
    public List<Transaction> listTransactions(
            int userId,
            String keyword,
            TransactionTypeFilter typeFilter,
            SortOption sortOption
    ) throws ValidationException {
        validateUserId(userId);
        String normalizedKeyword = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        TransactionTypeFilter effectiveFilter = typeFilter == null ? TransactionTypeFilter.ALL : typeFilter;
        SortOption effectiveSort = sortOption == null ? SortOption.NEWEST_FIRST : sortOption;

        return transactionRepository.findByUserId(userId).stream()
                .filter(effectiveFilter::matches)
                .filter(tx -> normalizedKeyword.isEmpty()
                        || tx.getDescription().toLowerCase(Locale.ROOT).contains(normalizedKeyword))
                .sorted(effectiveSort.comparator())
                .toList();
    }

    /**
     * Lists transactions for {@code userId} using default newest-first ordering.
     *
     * @param userId owner user ID
     * @return transactions ordered newest first
     * @throws ValidationException if {@code userId <= 0}
     */
    public List<Transaction> listTransactions(int userId) throws ValidationException {
        return listTransactions(userId, null, TransactionTypeFilter.ALL, SortOption.NEWEST_FIRST);
    }

    /**
     * Calculates total income for {@code userId}.
     *
     * @param userId owner user ID
     * @return sum of income amounts
     * @throws ValidationException if {@code userId <= 0}
     */
    public long getTotalIncome(int userId) throws ValidationException {
        validateUserId(userId);
        return transactionRepository.findByUserId(userId).stream()
                .filter(tx -> tx.getType() == TransactionType.INCOME)
                .mapToLong(Transaction::getAmount)
                .sum();
    }

    /**
     * Calculates total expenses for {@code userId}.
     *
     * @param userId owner user ID
     * @return sum of expense amounts
     * @throws ValidationException if {@code userId <= 0}
     */
    public long getTotalExpense(int userId) throws ValidationException {
        validateUserId(userId);
        return transactionRepository.findByUserId(userId).stream()
                .filter(tx -> tx.getType() == TransactionType.EXPENSE)
                .mapToLong(Transaction::getAmount)
                .sum();
    }

    /**
     * Calculates net cashflow balance ({@code totalIncome - totalExpense}) for {@code userId}.
     *
     * @param userId owner user ID
     * @return net balance
     * @throws ValidationException if {@code userId <= 0}
     */
    public long getBalance(int userId) throws ValidationException {
        validateUserId(userId);
        return transactionRepository.findByUserId(userId).stream()
                .mapToLong(Transaction::signedAmount)
                .sum();
    }

    /**
     * Counts all transactions belonging to {@code userId}.
     *
     * @param userId owner user ID
     * @return number of transactions
     * @throws ValidationException if {@code userId <= 0}
     */
    public int countTransactions(int userId) throws ValidationException {
        validateUserId(userId);
        return transactionRepository.findByUserId(userId).size();
    }

    /**
     * Parses textual numeric amount input.
     *
     * @param amountText numeric string
     * @return parsed long amount
     * @throws ValidationException if input is null, blank, non-numeric, or non-positive
     */
    public static long parseAmountText(String amountText) throws ValidationException {
        String trimmed = amountText == null ? "" : amountText.trim();
        if (trimmed.isEmpty()) {
            throw new ValidationException("Jumlah transaksi wajib diisi.");
        }
        try {
            long parsed = Long.parseLong(trimmed);
            validateAmount(parsed);
            return parsed;
        } catch (NumberFormatException ex) {
            throw new ValidationException("Jumlah transaksi harus berupa angka bulat yang valid.");
        }
    }

    private Transaction requireOwnedTransaction(int userId, int transactionId)
            throws ValidationException, EntityNotFoundException {
        validateUserId(userId);
        if (transactionId <= 0) {
            throw new ValidationException("ID transaksi tidak valid.");
        }
        Transaction tx = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Transaksi dengan ID " + transactionId + " tidak ditemukan."
                ));
        if (tx.getUserId() != userId) {
            throw new ValidationException("Anda tidak memiliki akses ke transaksi ini.");
        }
        return tx;
    }

    private static long effectOf(TransactionType type, long amount) {
        return type == TransactionType.INCOME ? amount : -amount;
    }

    /**
     * Business rule: the balance must never go below zero (same idea as "stock cannot be negative").
     * Only changes that lower the balance are checked.
     */
    private void ensureBalanceStaysNonNegative(int userId, long balanceChange) throws ValidationException {
        if (balanceChange >= 0) {
            return;
        }
        long balance = getBalance(userId);
        if (balance + balanceChange < 0) {
            throw new ValidationException("Saldo tidak cukup (tersisa Rp " + Math.max(balance, 0) + ").");
        }
    }

    private static void validateUserId(int userId) throws ValidationException {
        if (userId <= 0) {
            throw new ValidationException("ID pengguna tidak valid.");
        }
    }

    private static String validateDescription(String description) throws ValidationException {
        String trimmed = description == null ? "" : description.trim();
        if (trimmed.isEmpty()) {
            throw new ValidationException("Keterangan transaksi wajib diisi.");
        }
        return trimmed;
    }

    private static void validateAmount(long amount) throws ValidationException {
        if (amount <= 0) {
            throw new ValidationException("Jumlah transaksi harus lebih dari 0.");
        }
    }

    private static TransactionType validateType(TransactionType type) throws ValidationException {
        if (type == null) {
            throw new ValidationException("Tipe transaksi wajib dipilih.");
        }
        return type;
    }

    private static String normalizeProofPath(String proofPath) {
        if (proofPath == null || proofPath.isBlank()) {
            return null;
        }
        return proofPath.trim();
    }
}
