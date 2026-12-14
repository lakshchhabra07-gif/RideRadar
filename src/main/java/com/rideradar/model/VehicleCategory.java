package com.rideradar.model;

/**
 * VehicleCategory enum representing cab tiers commonly used in India.
 */
public enum VehicleCategory {
    ALL("All Categories", 1.0, 1.0),
    BIKE("Bike / Moto", 0.55, 0.70),
    AUTO("Auto Rickshaw", 0.75, 0.85),
    CAB_ECONOMY("Economy Cab (Mini / Go)", 1.0, 1.0),
    CAB_PREMIUM("Premium Cab (Sedan / XL)", 1.45, 1.30);

    private final String displayName;
    private final double fareMultiplier;
    private final double durationMultiplier;

    VehicleCategory(String displayName, double fareMultiplier, double durationMultiplier) {
        this.displayName = displayName;
        this.fareMultiplier = fareMultiplier;
        this.durationMultiplier = durationMultiplier;
    }

    public String getDisplayName() {
        return displayName;
    }

    public double getFareMultiplier() {
        return fareMultiplier;
    }

    public double getDurationMultiplier() {
        return durationMultiplier;
    }

    public static VehicleCategory fromString(String text) {
        if (text == null || text.trim().isEmpty()) {
            return ALL;
        }
        for (VehicleCategory cat : VehicleCategory.values()) {
            if (cat.name().equalsIgnoreCase(text.trim()) || cat.displayName.equalsIgnoreCase(text.trim())) {
                return cat;
            }
        }
        return ALL;
    }
}
