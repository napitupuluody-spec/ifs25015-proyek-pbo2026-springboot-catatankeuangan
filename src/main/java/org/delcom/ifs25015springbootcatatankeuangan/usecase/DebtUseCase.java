package org.delcom.ifs25015springbootcatatankeuangan.usecase;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Debt;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.DebtStatus;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.DebtSummary;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.DebtType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Transaction;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TransactionType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.EntityNotFoundException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.exception.ValidationException;
import org.delcom.ifs25015springbootcatatankeuangan.domain.repository.IDebtRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Use cases for debts (hutang) and receivables (piutang).
 *
 * <p>Creating a record does not touch the cashflow. Settling it ({@link #settleDebt}) records the matching
 * transaction automatically: paying a hutang creates an expense (rejected when the balance is not enough),
 * collecting a piutang creates an income.</p>
 */
public class DebtUseCase {

    static final int MAX_PERSON_NAME_LENGTH = 100;
    static final int MAX_NOTE_LENGTH = 500;

    private static final Comparator<Debt> LIST_ORDER = Comparator
            .comparing(Debt::isSettled)
            .thenComparing(Debt::getDueDate)
            .thenComparingInt(Debt::getId);

    private final IDebtRepository debtRepository;
    private final FinanceUseCase financeUseCase;

    public DebtUseCase(IDebtRepository debtRepository, FinanceUseCase financeUseCase) {
        this.debtRepository = Objects.requireNonNull(debtRepository, "debtRepository tidak boleh null");
        this.financeUseCase = Objects.requireNonNull(financeUseCase, "financeUseCase tidak boleh null");
    }

    /**
     * Adds a debt or receivable.
     *
     * @param userId     owner user ID
     * @param personName who owes / is owed
     * @param amount     positive amount in Rupiah
     * @param type       hutang or piutang
     * @param dueDate    due date
     * @param note       optional note
     * @return persisted record
     * @throws ValidationException if validation fails
     */
    public Debt addDebt(
            int userId,
            String personName,
            long amount,
            DebtType type,
            LocalDate dueDate,
            String note
    ) throws ValidationException {
        validateUserId(userId);
        String validName = validatePersonName(personName);
        if (amount <= 0) {
            throw new ValidationException("Jumlah hutang/piutang harus lebih dari 0.");
        }
        if (type == null) {
            throw new ValidationException("Jenis hutang/piutang wajib dipilih.");
        }
        if (dueDate == null) {
            throw new ValidationException("Tanggal jatuh tempo wajib diisi.");
        }
        String validNote = normalizeNote(note);
        return debtRepository.create(userId, validName, amount, type, dueDate, validNote);
    }

    /**
     * Lists the user's records: unsettled first by nearest due date, then settled ones.
     *
     * @param userId owner user ID
     * @return ordered records
     * @throws ValidationException if {@code userId <= 0}
     */
    public List<Debt> listDebts(int userId) throws ValidationException {
        validateUserId(userId);
        return debtRepository.findByUserId(userId).stream().sorted(LIST_ORDER).toList();
    }

    /**
     * Summarizes unsettled records.
     *
     * @param userId owner user ID
     * @param today  reference date used to detect overdue records
     * @return aggregated summary
     * @throws ValidationException if {@code userId <= 0}
     */
    public DebtSummary summarize(int userId, LocalDate today) throws ValidationException {
        long payable = 0;
        long receivable = 0;
        int overduePayable = 0;
        int overdueReceivable = 0;
        int open = 0;
        for (Debt debt : listDebts(userId)) {
            if (debt.isSettled()) {
                continue;
            }
            open++;
            boolean overdue = debt.statusOn(today) == DebtStatus.OVERDUE;
            if (debt.getType() == DebtType.PAYABLE) {
                payable += debt.getAmount();
                overduePayable += overdue ? 1 : 0;
            } else {
                receivable += debt.getAmount();
                overdueReceivable += overdue ? 1 : 0;
            }
        }
        return new DebtSummary(payable, receivable, overduePayable, overdueReceivable, open);
    }

    /**
     * Marks a record as paid off and records the matching cashflow transaction.
     *
     * @param userId owner user ID
     * @param debtId record ID
     * @return the transaction created by the settlement
     * @throws ValidationException     if the record is already settled, not owned, IDs are invalid,
     *                                 or paying a hutang would make the balance negative
     * @throws EntityNotFoundException if the record does not exist
     */
    public Transaction settleDebt(int userId, int debtId) throws ValidationException, EntityNotFoundException {
        Debt debt = requireOwnedDebt(userId, debtId);
        if (debt.isSettled()) {
            throw new ValidationException("Catatan ini sudah lunas.");
        }
        boolean payable = debt.getType() == DebtType.PAYABLE;
        Transaction transaction = financeUseCase.addTransaction(
                userId,
                (payable ? "Bayar hutang: " : "Terima piutang: ") + debt.getPersonName(),
                debt.getAmount(),
                payable ? TransactionType.EXPENSE : TransactionType.INCOME,
                null
        );
        debt.markSettled(LocalDateTime.now());
        debtRepository.update(debt);
        return transaction;
    }

    /**
     * Deletes a record owned by {@code userId}. Transactions created by an earlier settlement stay untouched.
     *
     * @param userId owner user ID
     * @param debtId record ID
     * @throws ValidationException     if IDs are invalid or the record belongs to someone else
     * @throws EntityNotFoundException if the record does not exist
     */
    public void deleteDebt(int userId, int debtId) throws ValidationException, EntityNotFoundException {
        Debt debt = requireOwnedDebt(userId, debtId);
        debtRepository.deleteById(debt.getId());
    }

    private Debt requireOwnedDebt(int userId, int debtId) throws ValidationException, EntityNotFoundException {
        validateUserId(userId);
        if (debtId <= 0) {
            throw new ValidationException("ID catatan tidak valid.");
        }
        Debt debt = debtRepository.findById(debtId)
                .orElseThrow(() -> new EntityNotFoundException("Catatan hutang/piutang tidak ditemukan."));
        if (debt.getUserId() != userId) {
            throw new ValidationException("Anda tidak memiliki akses ke catatan ini.");
        }
        return debt;
    }

    private static void validateUserId(int userId) throws ValidationException {
        if (userId <= 0) {
            throw new ValidationException("ID pengguna tidak valid.");
        }
    }

    private static String validatePersonName(String personName) throws ValidationException {
        if (personName == null || personName.isBlank()) {
            throw new ValidationException("Nama pihak wajib diisi.");
        }
        String trimmed = personName.trim();
        if (trimmed.length() > MAX_PERSON_NAME_LENGTH) {
            throw new ValidationException("Nama pihak maksimal " + MAX_PERSON_NAME_LENGTH + " karakter.");
        }
        return trimmed;
    }

    private static String normalizeNote(String note) throws ValidationException {
        if (note == null || note.isBlank()) {
            return null;
        }
        String trimmed = note.trim();
        if (trimmed.length() > MAX_NOTE_LENGTH) {
            throw new ValidationException("Catatan maksimal " + MAX_NOTE_LENGTH + " karakter.");
        }
        return trimmed;
    }
}
