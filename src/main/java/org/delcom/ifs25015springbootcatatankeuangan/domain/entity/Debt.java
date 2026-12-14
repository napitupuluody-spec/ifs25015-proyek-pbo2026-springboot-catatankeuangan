package org.delcom.ifs25015springbootcatatankeuangan.domain.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Domain entity for a debt (hutang) or receivable (piutang) with a due date.
 */
public class Debt {

    private final int id;
    private final int userId;
    private final String personName;
    private final long amount;
    private final DebtType type;
    private final LocalDate dueDate;
    private final String note;
    private boolean settled;
    private LocalDateTime settledAt;
    private final LocalDateTime createdAt;

    public Debt(
            int id,
            int userId,
            String personName,
            long amount,
            DebtType type,
            LocalDate dueDate,
            String note,
            boolean settled,
            LocalDateTime settledAt,
            LocalDateTime createdAt
    ) {
        this.id = id;
        this.userId = userId;
        this.personName = personName;
        this.amount = amount;
        this.type = type == null ? DebtType.PAYABLE : type;
        this.dueDate = dueDate;
        this.note = note;
        this.settled = settled;
        this.settledAt = settledAt;
        this.createdAt = createdAt == null ? LocalDateTime.now() : createdAt;
    }

    public int getId() {
        return id;
    }

    public int getUserId() {
        return userId;
    }

    public String getPersonName() {
        return personName;
    }

    public long getAmount() {
        return amount;
    }

    public DebtType getType() {
        return type;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public String getNote() {
        return note;
    }

    public boolean isSettled() {
        return settled;
    }

    public LocalDateTime getSettledAt() {
        return settledAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /**
     * Marks this record as paid off.
     *
     * @param when settlement time
     */
    public void markSettled(LocalDateTime when) {
        this.settled = true;
        this.settledAt = when;
    }

    /**
     * Computes the status of this record on the given day.
     *
     * @param today reference date
     * @return {@link DebtStatus#SETTLED} when paid, {@link DebtStatus#OVERDUE} when the due date has passed,
     * otherwise {@link DebtStatus#ACTIVE}
     */
    public DebtStatus statusOn(LocalDate today) {
        if (settled) {
            return DebtStatus.SETTLED;
        }
        return dueDate.isBefore(today) ? DebtStatus.OVERDUE : DebtStatus.ACTIVE;
    }
}
