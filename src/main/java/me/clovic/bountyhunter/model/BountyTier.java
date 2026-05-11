package me.clovic.bountyhunter.model;

public enum BountyTier {
    NONE(0, 0.0D, "", "&7", "None"),
    BRONZE(1, 1_000.0D, "tiers.bronze", "&#9b7653", "Bronze"),
    SILVER(2, 10_000.0D, "tiers.silver", "&#c0c0c0", "Silver"),
    GOLD(3, 50_000.0D, "tiers.gold", "&#ffd166", "Gold"),
    PLATINUM(4, 250_000.0D, "tiers.platinum", "&#b8f7ff", "Platinum");

    private final int weight;
    private final double defaultThreshold;
    private final String configPath;
    private final String color;
    private final String displayName;

    BountyTier(int weight, double defaultThreshold, String configPath, String color, String displayName) {
        this.weight = weight;
        this.defaultThreshold = defaultThreshold;
        this.configPath = configPath;
        this.color = color;
        this.displayName = displayName;
    }

    public int weight() {
        return weight;
    }

    public String color() {
        return color;
    }

    public double defaultThreshold() {
        return defaultThreshold;
    }

    public String configPath() {
        return configPath;
    }

    public String displayName() {
        return displayName;
    }

    public boolean atLeast(BountyTier other) {
        return weight >= other.weight;
    }
}
