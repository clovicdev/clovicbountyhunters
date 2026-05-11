package me.clovic.bountyhunter.tracking;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import me.clovic.bountyhunter.model.BountyRecord;
import me.clovic.bountyhunter.model.BountyTier;
import me.clovic.bountyhunter.protection.ProtectionService;
import me.clovic.bountyhunter.services.BountyManager;
import me.clovic.bountyhunter.text.TextUtil;
import me.clovic.bountyhunter.util.NumberFormatUtil;
import me.clovic.bountyhunter.util.TaskRegistry;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

public final class TrackingService {
    private final JavaPlugin plugin;
    private final BountyManager bountyManager;
    private final ProtectionService protectionService;
    private final TaskRegistry taskRegistry;
    private final NamespacedKey trackingTargetKey;
    private final NamespacedKey trackingItemKey;
    private final Particle dustParticle;
    private final Particle ashParticle;

    public TrackingService(JavaPlugin plugin, BountyManager bountyManager, ProtectionService protectionService, TaskRegistry taskRegistry) {
        this.plugin = plugin;
        this.bountyManager = bountyManager;
        this.protectionService = protectionService;
        this.taskRegistry = taskRegistry;
        this.trackingTargetKey = new NamespacedKey(plugin, "tracking_target");
        this.trackingItemKey = new NamespacedKey(plugin, "tracking_compass");
        this.dustParticle = resolveParticle("DUST", "REDSTONE");
        this.ashParticle = resolveParticle("ASH");
    }

    public void start() {
        int actionBarInterval = Math.max(5, plugin.getConfig().getInt("tracking.actionbar-interval-ticks", 20));
        int particleInterval = Math.max(10, plugin.getConfig().getInt("tracking.particle-interval-ticks", 40));
        long lightningInterval = Math.max(20L, plugin.getConfig().getLong("broadcasts.platinum-lightning-seconds", 300L) * 20L);

        taskRegistry.track(Bukkit.getScheduler().runTaskTimer(plugin, this::tickActionBars, actionBarInterval, actionBarInterval));
        taskRegistry.track(Bukkit.getScheduler().runTaskTimer(plugin, this::tickTierParticles, particleInterval, particleInterval));
        taskRegistry.track(Bukkit.getScheduler().runTaskTimer(plugin, this::tickPlatinumLightning, lightningInterval, lightningInterval));
    }

    public ItemStack createTrackingCompass(BountyRecord record) {
        ItemStack compass = new ItemStack(Material.COMPASS);
        ItemMeta meta = compass.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(TextUtil.format(plugin.getConfig().getString("tracking.compass-name", "&#8f52ffUnderworld Compass")));
            meta.setLore(List.of(
                TextUtil.format("&7Target: &f" + record.targetName()),
                TextUtil.format("&7Tier: &f" + bountyManager.getTier(record.targetId()).displayName()),
                TextUtil.format("&8Signal stabilizes outside protected regions.")
            ));

            PersistentDataContainer container = meta.getPersistentDataContainer();
            container.set(trackingTargetKey, PersistentDataType.STRING, record.targetId().toString());
            container.set(trackingItemKey, PersistentDataType.BYTE, (byte) 1);
            compass.setItemMeta(meta);
        }
        return compass;
    }

    public Optional<UUID> trackingTarget(ItemStack item) {
        if (item == null || item.getType() != Material.COMPASS || !item.hasItemMeta()) {
            return Optional.empty();
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return Optional.empty();
        }
        PersistentDataContainer container = meta.getPersistentDataContainer();
        String rawTarget = container.get(trackingTargetKey, PersistentDataType.STRING);
        if (rawTarget == null) {
            return Optional.empty();
        }

        try {
            return Optional.of(UUID.fromString(rawTarget));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    public boolean inventoryContainsCompassFor(Player hunter, UUID targetId) {
        for (ItemStack item : hunter.getInventory().getContents()) {
            if (trackingTarget(item).filter(targetId::equals).isPresent()) {
                return true;
            }
        }
        return false;
    }

    private void tickActionBars() {
        for (Player hunter : Bukkit.getOnlinePlayers()) {
            Optional<UUID> targetId = trackingTarget(hunter.getInventory().getItemInMainHand())
                .or(() -> trackingTarget(hunter.getInventory().getItemInOffHand()));
            if (targetId.isEmpty()) {
                continue;
            }

            BountyTier tier = bountyManager.getTier(targetId.get());
            if (!tier.atLeast(BountyTier.GOLD)) {
                sendActionBar(hunter, "&cSignal lost");
                continue;
            }

            Player target = Bukkit.getPlayer(targetId.get());
            if (target == null || !target.isOnline() || !target.getWorld().equals(hunter.getWorld())) {
                sendActionBar(hunter, "&cSignal lost");
                continue;
            }

            if (protectionService.isBountySafe(target.getLocation())) {
                String flicker = (System.currentTimeMillis() / 350L) % 2L == 0L ? "&cSignal lost" : "&8Signal lost";
                sendActionBar(hunter, flicker);
                continue;
            }

            hunter.setCompassTarget(target.getLocation());
            int distance = (int) hunter.getLocation().distance(target.getLocation());
            sendActionBar(hunter, "&8Distance: &#8f52ff" + distance + "m");
        }
    }

    private void tickTierParticles() {
        for (Player target : Bukkit.getOnlinePlayers()) {
            BountyTier tier = bountyManager.getTier(target.getUniqueId());
            if (!tier.atLeast(BountyTier.SILVER) || protectionService.isBountySafe(target.getLocation())) {
                continue;
            }

            Location location = target.getLocation().clone().add(0.0D, 1.0D, 0.0D);
            Vector direction = location.getDirection().normalize().multiply(-0.65D);
            location.add(direction);

            if (dustParticle != null) {
                target.getWorld().spawnParticle(dustParticle, location, 8, 0.18D, 0.12D, 0.18D, 0.0D, new Particle.DustOptions(Color.RED, 1.0F));
            } else if (ashParticle != null) {
                target.getWorld().spawnParticle(ashParticle, location, 8, 0.18D, 0.12D, 0.18D, 0.0D);
            }
        }
    }

    private void tickPlatinumLightning() {
        for (Player target : Bukkit.getOnlinePlayers()) {
            if (!bountyManager.getTier(target.getUniqueId()).atLeast(BountyTier.PLATINUM) || protectionService.isBountySafe(target.getLocation())) {
                continue;
            }
            strikeLightningEffect(target.getWorld(), target.getLocation());
        }
    }

    private void strikeLightningEffect(World world, Location location) {
        try {
            Object spigot = world.spigot();
            Method method = spigot.getClass().getMethod("strikeLightningEffect", Location.class, boolean.class);
            method.invoke(spigot, location, true);
        } catch (ReflectiveOperationException exception) {
            world.strikeLightningEffect(location);
        }
    }

    private void sendActionBar(Player player, String message) {
        player.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText(TextUtil.format(message)));
    }

    private Particle resolveParticle(String... names) {
        for (String name : names) {
            try {
                return Particle.valueOf(name);
            } catch (IllegalArgumentException ignored) {
                // Runtime compatibility across 1.20 point releases keeps particle names resilient.
            }
        }
        return null;
    }
}
