package me.clovic.bountyhunter.model;

import java.util.Comparator;

public enum BountySortMode {
    HIGHEST_VALUE("Highest Value", Comparator.comparingDouble(BountyRecord::amount).reversed()),
    RECENTLY_ADDED("Recently Added", Comparator.comparingLong(BountyRecord::updatedAt).reversed());

    private final String displayName;
    private final Comparator<BountyRecord> comparator;

    BountySortMode(String displayName, Comparator<BountyRecord> comparator) {
        this.displayName = displayName;
        this.comparator = comparator;
    }

    public String displayName() {
        return displayName;
    }

    public Comparator<BountyRecord> comparator() {
        return comparator;
    }

    public BountySortMode next() {
        return this == HIGHEST_VALUE ? RECENTLY_ADDED : HIGHEST_VALUE;
    }
}
