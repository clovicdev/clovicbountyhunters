package me.clovic.bountyhunter.model;

public final class BountyUpdateResult {
    private final BountyRecord record;
    private final BountyTier previousTier;
    private final BountyTier newTier;

    public BountyUpdateResult(BountyRecord record, BountyTier previousTier, BountyTier newTier) {
        this.record = record;
        this.previousTier = previousTier;
        this.newTier = newTier;
    }

    public BountyRecord record() {
        return record;
    }

    public BountyTier previousTier() {
        return previousTier;
    }

    public BountyTier newTier() {
        return newTier;
    }

    public boolean upgraded() {
        return newTier.weight() > previousTier.weight();
    }
}
