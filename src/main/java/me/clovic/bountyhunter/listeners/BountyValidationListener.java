package me.clovic.bountyhunter.listeners;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.UUID;
import me.clovic.bountyhunter.events.BountyClaimEvent;
import me.clovic.bountyhunter.integration.RelationshipService;
import me.clovic.bountyhunter.protection.ProtectionService;
import me.clovic.bountyhunter.services.BountyManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.plugin.java.JavaPlugin;

public final class BountyValidationListener implements Listener {
    private final JavaPlugin plugin;
    private final BountyManager bountyManager;
    private final ProtectionService protectionService;
    private final RelationshipService relationshipService;

    public BountyValidationListener(JavaPlugin plugin, BountyManager bountyManager, ProtectionService protectionService,
                                    RelationshipService relationshipService) {
        this.plugin = plugin;
        this.bountyManager = bountyManager;
        this.protectionService = protectionService;
        this.relationshipService = relationshipService;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onBountyClaim(BountyClaimEvent event) {
        Player hunter = event.hunter();
        Player victim = event.victim();

        if (plugin.getConfig().getBoolean("settings.same-address-block", true) && sameAddress(hunter, victim)) {
            event.cancel("&cBounty claim blocked: matching network address.");
            return;
        }

        if (plugin.getConfig().getBoolean("settings.team-protection", true) && relationshipService.blocksClaim(hunter, victim)) {
            event.cancel("&cBounty claim blocked: team relationship detected.");
            return;
        }

        if (protectionService.isBountySafe(victim.getLocation())) {
            event.cancel("&cBounty claim blocked: target is inside a protected region.");
            return;
        }

        long cooldownMillis = plugin.getConfig().getLong("settings.kill-cooldown-seconds", 3600L) * 1000L;
        if (metadataCooldownActive(victim, hunter.getUniqueId(), cooldownMillis)
            || bountyManager.isKillCooldownActive(hunter.getUniqueId(), victim.getUniqueId(), cooldownMillis)) {
            event.cancel("&cBounty claim blocked: repeated kill cooldown is still active.");
        }
    }

    private boolean sameAddress(Player hunter, Player victim) {
        InetAddress hunterAddress = addressOf(hunter);
        InetAddress victimAddress = addressOf(victim);
        return hunterAddress != null && hunterAddress.equals(victimAddress);
    }

    private InetAddress addressOf(Player player) {
        InetSocketAddress socketAddress = player.getAddress();
        return socketAddress == null ? null : socketAddress.getAddress();
    }

    private boolean metadataCooldownActive(Player victim, UUID hunterId, long cooldownMillis) {
        String key = metadataKey(hunterId);
        long now = System.currentTimeMillis();
        for (MetadataValue value : victim.getMetadata(key)) {
            if (value.getOwningPlugin() == plugin && now - value.asLong() < cooldownMillis) {
                return true;
            }
        }
        return false;
    }

    public String metadataKey(UUID hunterId) {
        return "clovic_bounty_last_kill_" + hunterId;
    }
}
