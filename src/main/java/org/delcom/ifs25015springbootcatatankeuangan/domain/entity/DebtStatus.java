package org.delcom.ifs25015springbootcatatankeuangan.domain.entity;

/**
 * Lifecycle status of a debt record, derived from its settlement flag and due date.
 */
public enum DebtStatus {
    ACTIVE("Belum Lunas"),
    OVERDUE("Jatuh Tempo"),
    SETTLED("Lunas");

    private final String label;

    DebtStatus(String label) {
        this.label = label;
    }

    /**
     * Human-readable Indonesian label.
     *
     * @return display label
     */
    public String label() {
        return label;
    }
}
