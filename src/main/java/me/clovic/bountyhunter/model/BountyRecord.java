package me.clovic.bountyhunter.model;

import java.util.Objects;
import java.util.UUID;

public final class BountyRecord {
    private final UUID targetId;
    private final String targetName;
    private final double amount;
    private final long createdAt;
    private final long updatedAt;

    public BountyRecord(UUID targetId, String targetName, double amount, long createdAt, long updatedAt) {
        this.targetId = Objects.requireNonNull(targetId, "targetId");
        this.targetName = Objects.requireNonNull(targetName, "targetName");
        this.amount = amount;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public UUID targetId() {
        return targetId;
    }

    public String targetName() {
        return targetName;
    }

    public double amount() {
        return amount;
    }

    public long createdAt() {
        return createdAt;
    }

    public long updatedAt() {
        return updatedAt;
    }

    public BountyRecord withAmount(double newAmount) {
        return new BountyRecord(targetId, targetName, newAmount, createdAt, System.currentTimeMillis());
    }

    public BountyRecord withName(String newName) {
        return new BountyRecord(targetId, newName, amount, createdAt, System.currentTimeMillis());
    }
}
