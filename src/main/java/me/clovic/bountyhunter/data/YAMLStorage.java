package me.clovic.bountyhunter.data;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import me.clovic.bountyhunter.model.BountyRecord;
import me.clovic.bountyhunter.model.KillCooldownKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class YAMLStorage implements IDataStorage {
    private final File bountyFile;
    private final File cooldownFile;
    private final Executor executor;
    private final Object bountyLock = new Object();
    private final Object cooldownLock = new Object();

    public YAMLStorage(JavaPlugin plugin, Executor executor) {
        this.bountyFile = new File(plugin.getDataFolder(), "bounties.yml");
        this.cooldownFile = new File(plugin.getDataFolder(), "kill-cooldowns.yml");
        this.executor = executor;
    }

    @Override
    public CompletableFuture<Void> initialize() {
        return CompletableFuture.runAsync(() -> {
            createFile(bountyFile);
            createFile(cooldownFile);
        }, executor);
    }

    @Override
    public CompletableFuture<Map<UUID, BountyRecord>> loadBounties() {
        return CompletableFuture.supplyAsync(() -> {
            synchronized (bountyLock) {
                YamlConfiguration configuration = YamlConfiguration.loadConfiguration(bountyFile);
                ConfigurationSection section = configuration.getConfigurationSection("bounties");
                Map<UUID, BountyRecord> records = new HashMap<>();
                if (section == null) {
                    return records;
                }

                for (String key : section.getKeys(false)) {
                    try {
                        UUID targetId = UUID.fromString(key);
                        String path = "bounties." + key + ".";
                        String name = configuration.getString(path + "name", "Unknown");
                        double amount = configuration.getDouble(path + "amount");
                        long createdAt = configuration.getLong(path + "created-at", System.currentTimeMillis());
                        long updatedAt = configuration.getLong(path + "updated-at", createdAt);
                        if (amount > 0) {
                            records.put(targetId, new BountyRecord(targetId, name, amount, createdAt, updatedAt));
                        }
                    } catch (IllegalArgumentException ignored) {
                        // Invalid player keys are skipped so a hand-edited file cannot block startup.
                    }
                }
                return records;
            }
        }, executor);
    }

    @Override
    public CompletableFuture<Void> saveBounty(BountyRecord record) {
        return CompletableFuture.runAsync(() -> {
            synchronized (bountyLock) {
                YamlConfiguration configuration = YamlConfiguration.loadConfiguration(bountyFile);
                String path = "bounties." + record.targetId() + ".";
                configuration.set(path + "name", record.targetName());
                configuration.set(path + "amount", record.amount());
                configuration.set(path + "created-at", record.createdAt());
                configuration.set(path + "updated-at", record.updatedAt());
                save(configuration, bountyFile);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<Void> deleteBounty(UUID targetId) {
        return CompletableFuture.runAsync(() -> {
            synchronized (bountyLock) {
                YamlConfiguration configuration = YamlConfiguration.loadConfiguration(bountyFile);
                configuration.set("bounties." + targetId, null);
                save(configuration, bountyFile);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<Void> clearBounties() {
        return CompletableFuture.runAsync(() -> {
            synchronized (bountyLock) {
                YamlConfiguration configuration = YamlConfiguration.loadConfiguration(bountyFile);
                configuration.set("bounties", null);
                save(configuration, bountyFile);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<Map<KillCooldownKey, Long>> loadKillCooldowns() {
        return CompletableFuture.supplyAsync(() -> {
            synchronized (cooldownLock) {
                YamlConfiguration configuration = YamlConfiguration.loadConfiguration(cooldownFile);
                ConfigurationSection section = configuration.getConfigurationSection("kills");
                Map<KillCooldownKey, Long> cooldowns = new HashMap<>();
                if (section == null) {
                    return cooldowns;
                }

                for (String hunterKey : section.getKeys(false)) {
                    ConfigurationSection victimSection = section.getConfigurationSection(hunterKey);
                    if (victimSection == null) {
                        continue;
                    }
                    for (String victimKey : victimSection.getKeys(false)) {
                        try {
                            UUID hunterId = UUID.fromString(hunterKey);
                            UUID victimId = UUID.fromString(victimKey);
                            cooldowns.put(new KillCooldownKey(hunterId, victimId), victimSection.getLong(victimKey));
                        } catch (IllegalArgumentException ignored) {
                            // Invalid keys are ignored to keep the storage self-healing.
                        }
                    }
                }
                return cooldowns;
            }
        }, executor);
    }

    @Override
    public CompletableFuture<Void> saveKillCooldown(KillCooldownKey key, long timestamp) {
        return CompletableFuture.runAsync(() -> {
            synchronized (cooldownLock) {
                YamlConfiguration configuration = YamlConfiguration.loadConfiguration(cooldownFile);
                configuration.set("kills." + key.hunterId() + "." + key.victimId(), timestamp);
                save(configuration, cooldownFile);
            }
        }, executor);
    }

    @Override
    public void close() {
    }

    private static void createFile(File file) {
        try {
            File parent = file.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            if (!file.exists()) {
                file.createNewFile();
            }
        } catch (IOException exception) {
            throw new CompletionException(exception);
        }
    }

    private static void save(YamlConfiguration configuration, File file) {
        try {
            configuration.save(file);
        } catch (IOException exception) {
            throw new CompletionException(exception);
        }
    }
}
