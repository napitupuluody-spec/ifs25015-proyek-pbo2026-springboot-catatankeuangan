package org.delcom.ifs25015springbootcatatankeuangan.domain.entity;

/**
 * Direction of a debt record from the owner's point of view.
 */
public enum DebtType {
    /** The owner owes money to someone else (hutang). */
    PAYABLE("Hutang"),
    /** Someone else owes money to the owner (piutang). */
    RECEIVABLE("Piutang");

    private final String label;

    DebtType(String label) {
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
