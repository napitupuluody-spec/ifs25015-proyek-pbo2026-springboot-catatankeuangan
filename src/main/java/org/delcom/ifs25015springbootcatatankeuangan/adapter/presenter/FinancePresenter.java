package org.delcom.ifs25015springbootcatatankeuangan.adapter.presenter;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.FinancialHealth;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Transaction;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.TransactionType;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.User;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Formats domain entities and monetary amounts for notifications, summary cards, and UI grids.
 */
public class FinancePresenter {

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", Locale.forLanguageTag("id-ID"));

    private final DecimalFormat currencyFormatter;

    public FinancePresenter() {
        DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance(Locale.US);
        symbols.setGroupingSeparator(',');
        symbols.setDecimalSeparator('.');
        this.currencyFormatter = new DecimalFormat("#,##0.00", symbols);
    }

    /**
     * Formats an amount using comma thousands separators and two decimals, e.g. {@code Rp 1,000,000.00}.
     *
     * @param amount amount in Rupiah
     * @return formatted Rupiah string
     */
    public String formatCurrency(long amount) {
        return "Rp " + currencyFormatter.format(amount);
    }

    /**
     * Formats a net balance string, e.g. {@code Saldo: Rp 4,975,000.00}.
     *
     * @param balance net cashflow balance
     * @return formatted balance label
     */
    public String formatBalance(long balance) {
        return "Saldo: " + formatCurrency(balance);
    }

    /**
     * Returns localized display label for a transaction type.
     *
     * @param type transaction type
     * @return {@code "Pemasukan"} or {@code "Pengeluaran"}
     */
    public String formatType(TransactionType type) {
        return type.label();
    }

    /**
     * Formats a single transaction summary line matching module reference:
     * {@code [<id>] <keterangan> | Rp 1,000,000.00 | [<Pemasukan/Pengeluaran>]}.
     *
     * @param tx transaction entity
     * @return formatted transaction line
     */
    public String formatTransactionLine(Transaction tx) {
        return "[" + tx.getId() + "] "
                + tx.getDescription()
                + " | " + formatCurrency(tx.getAmount())
                + " | [" + formatType(tx.getType()) + "]";
    }

    /**
     * Formats an amount without separators or decimals, e.g. {@code Rp 5000000}.
     *
     * @param amount amount in Rupiah
     * @return plain Rupiah string
     */
    public String formatPlainCurrency(long amount) {
        return "Rp " + amount;
    }

    /**
     * Formats a balance for the console UI, e.g. {@code Saldo: Rp 4975000}.
     *
     * @param balance net balance
     * @return plain balance label
     */
    public String formatPlainBalance(long balance) {
        return "Saldo: " + formatPlainCurrency(balance);
    }

    /**
     * Formats a transaction for the console UI, e.g. {@code 1 | Gaji bulanan | Rp 5000000 | Pemasukan}.
     *
     * @param tx transaction entity
     * @return plain transaction line
     */
    public String formatPlainLine(Transaction tx) {
        return tx.getId()
                + " | " + tx.getDescription()
                + " | " + formatPlainCurrency(tx.getAmount())
                + " | " + formatType(tx.getType());
    }

    /**
     * Formats a ratio as a percentage with one decimal, e.g. {@code 0.255 -> "25.5%"}.
     *
     * @param ratio ratio where 1.0 means 100%
     * @return percentage text
     */
    public String formatPercent(double ratio) {
        return String.format(Locale.US, "%.1f%%", ratio * 100);
    }

    /**
     * Formats a runway estimate in days.
     *
     * @param runwayDays days, or {@link FinancialHealth#RUNWAY_UNLIMITED}
     * @return text such as "23 hari" or "Tidak terbatas (belum ada pengeluaran)"
     */
    public String formatRunway(long runwayDays) {
        if (runwayDays == FinancialHealth.RUNWAY_UNLIMITED) {
            return "Tidak terbatas (belum ada pengeluaran)";
        }
        return runwayDays + " hari";
    }

    /**
     * Formats timestamp for transaction grids.
     *
     * @param createdAt timestamp
     * @return formatted date-time string
     */
    public String formatDateTime(LocalDateTime createdAt) {
        return DATE_TIME_FORMATTER.format(createdAt);
    }

    /**
     * Formats user summary label for admin inspection selectors.
     *
     * @param user user entity
     * @return summary text
     */
    public String formatUserSummary(User user) {
        return user.getFullName() + " (@" + user.getUsername() + ") [" + user.getRole().name() + "]";
    }
}
