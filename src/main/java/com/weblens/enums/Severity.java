package com.weblens.enums;

/**
 * Severity levels for audit findings with corresponding penalty points.
 */
public enum Severity {

    CRITICAL(10, "Kritik"),
    HIGH(7, "Yüksek"),
    MEDIUM(4, "Orta"),
    LOW(1, "Düşük");

    private final int penalty;
    private final String displayName;

    Severity(int penalty, String displayName) {
        this.penalty = penalty;
        this.displayName = displayName;
    }

    public int getPenalty() {
        return penalty;
    }

    public String getDisplayName() {
        return displayName;
    }
}
