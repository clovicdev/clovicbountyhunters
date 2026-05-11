package me.clovic.bountyhunter.data;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import me.clovic.bountyhunter.model.BountyRecord;
import me.clovic.bountyhunter.model.KillCooldownKey;
import org.bukkit.configuration.ConfigurationSection;

public final class MySQLStorage implements IDataStorage {
    private final HikariDataSource dataSource;
    private final Executor executor;

    public MySQLStorage(ConfigurationSection section, Executor executor) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(section.getString("jdbc-url"));
        config.setUsername(section.getString("username"));
        config.setPassword(section.getString("password"));
        config.setMaximumPoolSize(section.getInt("pool-size", 8));
        config.setPoolName("ClovicBountyHunter");
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        this.dataSource = new HikariDataSource(config);
        this.executor = executor;
    }

    @Override
    public CompletableFuture<Void> initialize() {
        return CompletableFuture.runAsync(() -> {
            execute("""
                CREATE TABLE IF NOT EXISTS clovic_bounties (
                    target_uuid VARCHAR(36) PRIMARY KEY,
                    target_name VARCHAR(16) NOT NULL,
                    amount DOUBLE NOT NULL,
                    created_at BIGINT NOT NULL,
                    updated_at BIGINT NOT NULL
                )
                """);
            execute("""
                CREATE TABLE IF NOT EXISTS clovic_kill_cooldowns (
                    hunter_uuid VARCHAR(36) NOT NULL,
                    victim_uuid VARCHAR(36) NOT NULL,
                    last_kill BIGINT NOT NULL,
                    PRIMARY KEY (hunter_uuid, victim_uuid)
                )
                """);
        }, executor);
    }

    @Override
    public CompletableFuture<Map<UUID, BountyRecord>> loadBounties() {
        return CompletableFuture.supplyAsync(() -> {
            Map<UUID, BountyRecord> records = new HashMap<>();
            String sql = "SELECT target_uuid, target_name, amount, created_at, updated_at FROM clovic_bounties WHERE amount > 0";
            try (Connection connection = dataSource.getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    UUID targetId = UUID.fromString(resultSet.getString("target_uuid"));
                    records.put(targetId, new BountyRecord(
                        targetId,
                        resultSet.getString("target_name"),
                        resultSet.getDouble("amount"),
                        resultSet.getLong("created_at"),
                        resultSet.getLong("updated_at")
                    ));
                }
                return records;
            } catch (SQLException exception) {
                throw new CompletionException(exception);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<Void> saveBounty(BountyRecord record) {
        return CompletableFuture.runAsync(() -> {
            String sql = """
                INSERT INTO clovic_bounties (target_uuid, target_name, amount, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE target_name = VALUES(target_name), amount = VALUES(amount), updated_at = VALUES(updated_at)
                """;
            try (Connection connection = dataSource.getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, record.targetId().toString());
                statement.setString(2, record.targetName());
                statement.setDouble(3, record.amount());
                statement.setLong(4, record.createdAt());
                statement.setLong(5, record.updatedAt());
                statement.executeUpdate();
            } catch (SQLException exception) {
                throw new CompletionException(exception);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<Void> deleteBounty(UUID targetId) {
        return CompletableFuture.runAsync(() -> {
            String sql = "DELETE FROM clovic_bounties WHERE target_uuid = ?";
            try (Connection connection = dataSource.getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, targetId.toString());
                statement.executeUpdate();
            } catch (SQLException exception) {
                throw new CompletionException(exception);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<Void> clearBounties() {
        return CompletableFuture.runAsync(() -> execute("DELETE FROM clovic_bounties"), executor);
    }

    @Override
    public CompletableFuture<Map<KillCooldownKey, Long>> loadKillCooldowns() {
        return CompletableFuture.supplyAsync(() -> {
            Map<KillCooldownKey, Long> cooldowns = new HashMap<>();
            String sql = "SELECT hunter_uuid, victim_uuid, last_kill FROM clovic_kill_cooldowns";
            try (Connection connection = dataSource.getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    UUID hunterId = UUID.fromString(resultSet.getString("hunter_uuid"));
                    UUID victimId = UUID.fromString(resultSet.getString("victim_uuid"));
                    cooldowns.put(new KillCooldownKey(hunterId, victimId), resultSet.getLong("last_kill"));
                }
                return cooldowns;
            } catch (SQLException exception) {
                throw new CompletionException(exception);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<Void> saveKillCooldown(KillCooldownKey key, long timestamp) {
        return CompletableFuture.runAsync(() -> {
            String sql = """
                INSERT INTO clovic_kill_cooldowns (hunter_uuid, victim_uuid, last_kill)
                VALUES (?, ?, ?)
                ON DUPLICATE KEY UPDATE last_kill = VALUES(last_kill)
                """;
            try (Connection connection = dataSource.getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, key.hunterId().toString());
                statement.setString(2, key.victimId().toString());
                statement.setLong(3, timestamp);
                statement.executeUpdate();
            } catch (SQLException exception) {
                throw new CompletionException(exception);
            }
        }, executor);
    }

    @Override
    public void close() {
        dataSource.close();
    }

    private void execute(String sql) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new CompletionException(exception);
        }
    }
}
