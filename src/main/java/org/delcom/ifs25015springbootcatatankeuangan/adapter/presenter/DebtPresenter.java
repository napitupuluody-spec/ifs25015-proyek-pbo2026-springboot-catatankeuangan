package org.delcom.ifs25015springbootcatatankeuangan.adapter.presenter;

import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.Debt;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.DebtStatus;
import org.delcom.ifs25015springbootcatatankeuangan.domain.entity.DebtType;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/**
 * Formats debt records for presentation layers.
 */
public class DebtPresenter {

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.forLanguageTag("id-ID"));

    /**
     * Formats a due date such as {@code 15 Des 2026}.
     *
     * @param date date to format
     * @return formatted date
     */
    public String formatDate(LocalDate date) {
        return DATE_FORMATTER.format(date);
    }

    public String formatType(DebtType type) {
        return type.label();
    }

    public String formatStatus(DebtStatus status) {
        return status.label();
    }

    /**
     * Describes how far the due date is from {@code today}.
     *
     * @param debt  debt record
     * @param today reference date
     * @return text such as "3 hari lagi", "Hari ini", "Terlambat 2 hari" or "-" for settled records
     */
    public String formatDueHint(Debt debt, LocalDate today) {
        if (debt.isSettled()) {
            return "-";
        }
        long days = ChronoUnit.DAYS.between(today, debt.getDueDate());
        if (days > 0) {
            return days + " hari lagi";
        }
        return days == 0 ? "Hari ini" : "Terlambat " + (-days) + " hari";
    }
}
