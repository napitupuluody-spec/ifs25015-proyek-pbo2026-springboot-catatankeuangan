package org.delcom.ifs25015springbootcatatankeuangan.domain.entity;

import java.util.Comparator;

/**
 * Sort options available for displaying cashflow transactions.
 */
public enum SortOption {
    NEWEST_FIRST("Terbaru", Comparator.comparing(Transaction::getCreatedAt)
            .thenComparingInt(Transaction::getId).reversed()),
    OLDEST_FIRST("Terlama", Comparator.comparing(Transaction::getCreatedAt)
            .thenComparingInt(Transaction::getId)),
    AMOUNT_DESC("Jumlah Terbesar", Comparator.comparingLong(Transaction::getAmount).reversed()
            .thenComparingInt(Transaction::getId)),
    AMOUNT_ASC("Jumlah Terkecil", Comparator.comparingLong(Transaction::getAmount)
            .thenComparingInt(Transaction::getId)),
    DESCRIPTION_ASC("Keterangan (A-Z)", Comparator.comparing(
            (Transaction t) -> t.getDescription().toLowerCase())
            .thenComparingInt(Transaction::getId)),
    TYPE_ASC("Tipe Transaksi", Comparator.comparing((Transaction t) -> t.getType().name())
            .thenComparing(Comparator.comparing(Transaction::getCreatedAt).reversed())),
    ID_ASC("Urutan ID", Comparator.comparingInt(Transaction::getId)),
    INCOME_FIRST("Pemasukan Dulu", Comparator.comparingInt(
            (Transaction t) -> t.getType() == TransactionType.INCOME ? 0 : 1)
            .thenComparingInt(Transaction::getId)),
    EXPENSE_FIRST("Pengeluaran Dulu", Comparator.comparingInt(
            (Transaction t) -> t.getType() == TransactionType.EXPENSE ? 0 : 1)
            .thenComparingInt(Transaction::getId));

    private final String label;
    private final Comparator<Transaction> comparator;

    SortOption(String label, Comparator<Transaction> comparator) {
        this.label = label;
        this.comparator = comparator;
    }

    /**
     * Human-readable label for UI dropdowns.
     *
     * @return option label
     */
    public String label() {
        return label;
    }

    /**
     * Comparator implementing this sort order.
     *
     * @return transaction comparator
     */
    public Comparator<Transaction> comparator() {
        return comparator;
    }
}
