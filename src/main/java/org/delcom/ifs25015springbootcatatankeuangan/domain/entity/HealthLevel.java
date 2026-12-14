package org.delcom.ifs25015springbootcatatankeuangan.domain.entity;

/**
 * Qualitative rating of the financial health score.
 */
public enum HealthLevel {
    SEHAT("Sehat"),
    WASPADA("Waspada"),
    BAHAYA("Bahaya"),
    BELUM_ADA_DATA("Belum Ada Data");

    private final String label;

    HealthLevel(String label) {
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
