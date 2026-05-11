package me.clovic.bountyhunter.data;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import me.clovic.bountyhunter.model.BountyRecord;
import me.clovic.bountyhunter.model.KillCooldownKey;

public interface IDataStorage extends AutoCloseable {
    CompletableFuture<Void> initialize();

    CompletableFuture<Map<UUID, BountyRecord>> loadBounties();

    CompletableFuture<Void> saveBounty(BountyRecord record);

    CompletableFuture<Void> deleteBounty(UUID targetId);

    CompletableFuture<Void> clearBounties();

    CompletableFuture<Map<KillCooldownKey, Long>> loadKillCooldowns();

    CompletableFuture<Void> saveKillCooldown(KillCooldownKey key, long timestamp);

    @Override
    void close();
}
