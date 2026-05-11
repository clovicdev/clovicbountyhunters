package me.clovic.bountyhunter.services;

import java.util.Collection;
import me.clovic.bountyhunter.model.BountyRecord;
import me.clovic.bountyhunter.model.BountyTier;
import org.bukkit.configuration.file.FileConfiguration;

public final class TierThresholdService {
    private final FileConfiguration config;
    private volatile double economyMultiplier = 1.0D;
    private volatile double totalActivePool;

    public TierThresholdService(FileConfiguration config) {
        this.config = config;
    }

    public void refreshEconomyState(Collection<BountyRecord> records) {
        totalActivePool = records.stream().mapToDouble(BountyRecord::amount).sum();
        if (!config.getBoolean("tiers.dynamic-thresholds.enabled", true)) {
            economyMultiplier = 1.0D;
            return;
        }

        double poolStep = Math.max(1.0D, config.getDouble("tiers.dynamic-thresholds.pool-step", 1_000_000.0D));
        double multiplierPerStep = Math.max(0.0D, config.getDouble("tiers.dynamic-thresholds.multiplier-per-step", 0.10D));
        double maxMultiplier = Math.max(1.0D, config.getDouble("tiers.dynamic-thresholds.max-multiplier", 5.0D));
        double steps = Math.floor(totalActivePool / poolStep);
        economyMultiplier = Math.min(maxMultiplier, 1.0D + (steps * multiplierPerStep));
    }

    public BountyTier tierFor(double amount) {
        if (amount >= threshold(BountyTier.PLATINUM)) {
            return BountyTier.PLATINUM;
        }
        if (amount >= threshold(BountyTier.GOLD)) {
            return BountyTier.GOLD;
        }
        if (amount >= threshold(BountyTier.SILVER)) {
            return BountyTier.SILVER;
        }
        if (amount >= threshold(BountyTier.BRONZE)) {
            return BountyTier.BRONZE;
        }
        return BountyTier.NONE;
    }

    public double threshold(BountyTier tier) {
        if (tier == BountyTier.NONE) {
            return 0.0D;
        }
        return config.getDouble(tier.configPath(), tier.defaultThreshold()) * economyMultiplier;
    }

    public double economyMultiplier() {
        return economyMultiplier;
    }

    public double totalActivePool() {
        return totalActivePool;
    }
}
