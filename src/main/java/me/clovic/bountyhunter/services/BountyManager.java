package me.clovic.bountyhunter.services;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import me.clovic.bountyhunter.data.IDataStorage;
import me.clovic.bountyhunter.model.BountyRecord;
import me.clovic.bountyhunter.model.BountyTier;
import me.clovic.bountyhunter.model.BountyUpdateResult;
import me.clovic.bountyhunter.model.KillCooldownKey;
import org.bukkit.plugin.java.JavaPlugin;

public final class BountyManager {
    private final JavaPlugin plugin;
    private final IDataStorage storage;
    private final TierThresholdService thresholdService;
    private final Map<UUID, BountyRecord> bountyCache = new ConcurrentHashMap<>();
    private final Map<UUID, BountyTier> tierCache = new ConcurrentHashMap<>();
    private final Map<KillCooldownKey, Long> killCooldownCache = new ConcurrentHashMap<>();
    private final Object poolLock = new Object();

    public BountyManager(JavaPlugin plugin, IDataStorage storage, TierThresholdService thresholdService) {
        this.plugin = plugin;
        this.storage = storage;
        this.thresholdService = thresholdService;
    }

    public CompletableFuture<Void> load() {
        return storage.initialize()
            .thenCompose(ignored -> storage.loadBounties().thenCombine(storage.loadKillCooldowns(), (bounties, cooldowns) -> {
                bountyCache.clear();
                bountyCache.putAll(bounties);
                killCooldownCache.clear();
                killCooldownCache.putAll(cooldowns);
                refreshTierCache();
                return null;
            }));
    }

    public CompletableFuture<BountyUpdateResult> addBounty(UUID targetId, String targetName, double amount) {
        BountyUpdateResult result;
        synchronized (poolLock) {
            BountyTier previousTier = tierCache.getOrDefault(targetId, BountyTier.NONE);
            BountyRecord existing = bountyCache.get(targetId);
            long now = System.currentTimeMillis();
            BountyRecord updated = existing == null
                ? new BountyRecord(targetId, targetName, amount, now, now)
                : new BountyRecord(targetId, targetName, existing.amount() + amount, existing.createdAt(), now);
            bountyCache.put(targetId, updated);
            refreshTierCache();
            result = new BountyUpdateResult(updated, previousTier, tierCache.getOrDefault(targetId, BountyTier.NONE));
        }
        return storage.saveBounty(result.record()).thenApply(ignored -> result);
    }

    public CompletableFuture<BountyUpdateResult> deductBounty(UUID targetId, double amount) {
        BountyUpdateResult result;
        boolean deleteRecord;
        synchronized (poolLock) {
            BountyRecord existing = bountyCache.get(targetId);
            if (existing == null) {
                return CompletableFuture.completedFuture(new BountyUpdateResult(null, BountyTier.NONE, BountyTier.NONE));
            }

            BountyTier previousTier = tierCache.getOrDefault(targetId, BountyTier.NONE);
            double remaining = Math.max(0.0D, existing.amount() - amount);
            deleteRecord = remaining <= 0.0D;
            BountyRecord updated = existing.withAmount(remaining);
            if (deleteRecord) {
                bountyCache.remove(targetId);
            } else {
                bountyCache.put(targetId, updated);
            }
            refreshTierCache();
            result = new BountyUpdateResult(deleteRecord ? null : updated, previousTier, tierCache.getOrDefault(targetId, BountyTier.NONE));
        }

        CompletableFuture<Void> write = deleteRecord ? storage.deleteBounty(targetId) : storage.saveBounty(result.record());
        return write.thenApply(ignored -> result);
    }

    public CompletableFuture<Void> removeBounty(UUID targetId) {
        synchronized (poolLock) {
            bountyCache.remove(targetId);
            refreshTierCache();
        }
        return storage.deleteBounty(targetId);
    }

    public CompletableFuture<Void> clearAll() {
        synchronized (poolLock) {
            bountyCache.clear();
            refreshTierCache();
        }
        return storage.clearBounties();
    }

    public Optional<BountyRecord> getBounty(UUID targetId) {
        return Optional.ofNullable(bountyCache.get(targetId));
    }

    public BountyTier getTier(UUID targetId) {
        return tierCache.getOrDefault(targetId, BountyTier.NONE);
    }

    public Collection<BountyRecord> allBounties() {
        return List.copyOf(bountyCache.values());
    }

    public List<BountyRecord> top(int limit, Comparator<BountyRecord> comparator) {
        return bountyCache.values()
            .stream()
            .sorted(comparator)
            .limit(limit)
            .toList();
    }

    public double totalPool() {
        return thresholdService.totalActivePool();
    }

    public TierThresholdService thresholdService() {
        return thresholdService;
    }

    public void recordKillCooldown(UUID hunterId, UUID victimId) {
        KillCooldownKey key = new KillCooldownKey(hunterId, victimId);
        long now = System.currentTimeMillis();
        killCooldownCache.put(key, now);
        storage.saveKillCooldown(key, now).exceptionally(exception -> {
            plugin.getLogger().warning("Failed to persist bounty cooldown: " + exception.getMessage());
            return null;
        });
    }

    public boolean isKillCooldownActive(UUID hunterId, UUID victimId, long cooldownMillis) {
        Long lastKill = killCooldownCache.get(new KillCooldownKey(hunterId, victimId));
        return lastKill != null && System.currentTimeMillis() - lastKill < cooldownMillis;
    }

    public long remainingCooldown(UUID hunterId, UUID victimId, long cooldownMillis) {
        Long lastKill = killCooldownCache.get(new KillCooldownKey(hunterId, victimId));
        if (lastKill == null) {
            return 0L;
        }
        long elapsed = System.currentTimeMillis() - lastKill;
        return Math.max(0L, cooldownMillis - elapsed);
    }

    public List<BountyRecord> goldOrHigher() {
        List<BountyRecord> records = new ArrayList<>();
        for (BountyRecord record : bountyCache.values()) {
            if (getTier(record.targetId()).atLeast(BountyTier.GOLD)) {
                records.add(record);
            }
        }
        records.sort(Comparator.comparingDouble(BountyRecord::amount).reversed());
        return records;
    }

    private void refreshTierCache() {
        thresholdService.refreshEconomyState(bountyCache.values());
        tierCache.clear();
        for (BountyRecord record : bountyCache.values()) {
            tierCache.put(record.targetId(), thresholdService.tierFor(record.amount()));
        }
    }
}
