package me.clovic.bountyhunter.listeners;

import me.clovic.bountyhunter.economy.EconomyService;
import me.clovic.bountyhunter.events.BountyClaimEvent;
import me.clovic.bountyhunter.model.BountyRecord;
import me.clovic.bountyhunter.services.BountyManager;
import me.clovic.bountyhunter.text.TextUtil;
import me.clovic.bountyhunter.tracking.TrackingService;
import me.clovic.bountyhunter.util.NumberFormatUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.plugin.java.JavaPlugin;

public final class DeathListener implements Listener {
    private final JavaPlugin plugin;
    private final BountyManager bountyManager;
    private final EconomyService economyService;
    private final TrackingService trackingService;
    private final BountyValidationListener validationListener;

    public DeathListener(JavaPlugin plugin, BountyManager bountyManager, EconomyService economyService,
                         TrackingService trackingService, BountyValidationListener validationListener) {
        this.plugin = plugin;
        this.bountyManager = bountyManager;
        this.economyService = economyService;
        this.trackingService = trackingService;
        this.validationListener = validationListener;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();
        if (killer == null || killer.equals(victim)) {
            return;
        }

        handleBountyClaim(killer, victim);
        handleSurvivalReward(killer, victim);
    }

    private void handleBountyClaim(Player hunter, Player victim) {
        bountyManager.getBounty(victim.getUniqueId()).ifPresent(record -> {
            BountyClaimEvent claimEvent = new BountyClaimEvent(hunter, victim, record, bountyManager.getTier(victim.getUniqueId()));
            Bukkit.getPluginManager().callEvent(claimEvent);
            if (claimEvent.isCancelled()) {
                if (!claimEvent.cancellationReason().isEmpty()) {
                    TextUtil.send(hunter, claimEvent.cancellationReason());
                }
                return;
            }

            victim.setMetadata(validationListener.metadataKey(hunter.getUniqueId()), new FixedMetadataValue(plugin, System.currentTimeMillis()));
            bountyManager.recordKillCooldown(hunter.getUniqueId(), victim.getUniqueId());
            economyService.deposit(hunter, record.amount());
            bountyManager.removeBounty(victim.getUniqueId()).exceptionally(exception -> {
                plugin.getLogger().warning("Failed to remove claimed bounty: " + exception.getMessage());
                return null;
            });

            TextUtil.send(hunter, "&#ffd166Claimed bounty: &f$" + NumberFormatUtil.money(record.amount())
                + " &#ffd166from &f" + record.targetName() + "&#ffd166.");
            Bukkit.broadcastMessage(TextUtil.format("&#ffd166" + hunter.getName()
                + " &7claimed &f$" + NumberFormatUtil.money(record.amount())
                + " &7from &f" + record.targetName() + "&7."));
        });
    }

    private void handleSurvivalReward(Player target, Player hunter) {
        bountyManager.getBounty(target.getUniqueId()).ifPresent(record -> {
            if (!trackingService.inventoryContainsCompassFor(hunter, target.getUniqueId())) {
                return;
            }

            double rewardRate = plugin.getConfig().getDouble("settings.survival-reward-rate", 0.25D);
            double reward = Math.max(0.0D, record.amount() * rewardRate);
            if (reward <= 0.0D) {
                return;
            }

            bountyManager.deductBounty(target.getUniqueId(), reward)
                .thenRun(() -> Bukkit.getScheduler().runTask(plugin, () -> {
                    economyService.deposit(target, reward);
                    TextUtil.send(target, "&#b8f7ffSurvival reward: &f$" + NumberFormatUtil.money(reward)
                        + " &#b8f7ffdeducted from your bounty pool.");
                }))
                .exceptionally(exception -> {
                    plugin.getLogger().warning("Failed to process survival reward: " + exception.getMessage());
                    return null;
                });
        });
    }
}
