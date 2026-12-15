package com.weblens.enums;

import java.util.Locale;

/**
 * Quality audit categories evaluated by WebLens along with their scoring weights.
 */
public enum Category {

    PERFORMANCE(0.30, "Performans"),
    ACCESSIBILITY(0.30, "Erişilebilirlik"),
    USABILITY(0.25, "Kullanılabilirlik"),
    SECURITY(0.15, "Güvenlik");

    private final double weight;
    private final String displayName;

    Category(double weight, String displayName) {
        this.weight = weight;
        this.displayName = displayName;
    }

    public double getWeight() {
        return weight;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getKey() {
        return name().toLowerCase(Locale.ROOT);
    }
}
