package me.clovic.bountyhunter.data;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Logger;
import me.clovic.bountyhunter.model.BountyRecord;
import me.clovic.bountyhunter.model.KillCooldownKey;

public final class FallbackStorage implements IDataStorage {
    private final IDataStorage primary;
    private final IDataStorage fallback;
    private final Logger logger;
    private final AtomicReference<IDataStorage> activeStorage;

    public FallbackStorage(IDataStorage primary, IDataStorage fallback, Logger logger) {
        this.primary = primary;
        this.fallback = fallback;
        this.logger = logger;
        this.activeStorage = new AtomicReference<>(primary);
    }

    @Override
    public CompletableFuture<Void> initialize() {
        return primary.initialize().handle((ignored, exception) -> {
            if (exception == null) {
                activeStorage.set(primary);
                return CompletableFuture.<Void>completedFuture(null);
            }

            logger.warning("Primary storage failed to initialize. Falling back to YAML: " + exception.getMessage());
            primary.close();
            activeStorage.set(fallback);
            return fallback.initialize();
        }).thenCompose(future -> future);
    }

    @Override
    public CompletableFuture<Map<UUID, BountyRecord>> loadBounties() {
        return activeStorage.get().loadBounties();
    }

    @Override
    public CompletableFuture<Void> saveBounty(BountyRecord record) {
        return activeStorage.get().saveBounty(record);
    }

    @Override
    public CompletableFuture<Void> deleteBounty(UUID targetId) {
        return activeStorage.get().deleteBounty(targetId);
    }

    @Override
    public CompletableFuture<Void> clearBounties() {
        return activeStorage.get().clearBounties();
    }

    @Override
    public CompletableFuture<Map<KillCooldownKey, Long>> loadKillCooldowns() {
        return activeStorage.get().loadKillCooldowns();
    }

    @Override
    public CompletableFuture<Void> saveKillCooldown(KillCooldownKey key, long timestamp) {
        return activeStorage.get().saveKillCooldown(key, timestamp);
    }

    @Override
    public void close() {
        primary.close();
        if (fallback != primary) {
            fallback.close();
        }
    }
}
