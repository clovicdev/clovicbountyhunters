package me.clovic.bountyhunter.services;

import java.util.List;
import me.clovic.bountyhunter.model.BountyRecord;
import me.clovic.bountyhunter.text.TextUtil;
import me.clovic.bountyhunter.util.NumberFormatUtil;
import me.clovic.bountyhunter.util.TaskRegistry;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

public final class BountyBroadcastService {
    private final JavaPlugin plugin;
    private final BountyManager bountyManager;
    private final TaskRegistry taskRegistry;

    public BountyBroadcastService(JavaPlugin plugin, BountyManager bountyManager, TaskRegistry taskRegistry) {
        this.plugin = plugin;
        this.bountyManager = bountyManager;
        this.taskRegistry = taskRegistry;
    }

    public void start() {
        long intervalTicks = Math.max(60L, plugin.getConfig().getLong("broadcasts.gold-interval-seconds", 1800L) * 20L);
        taskRegistry.track(Bukkit.getScheduler().runTaskTimer(plugin, this::broadcastHighValueTargets, intervalTicks, intervalTicks));
    }

    public void broadcastHighValueTargets() {
        List<BountyRecord> records = bountyManager.goldOrHigher();
        if (records.isEmpty()) {
            return;
        }

        BountyRecord top = records.get(0);
        Bukkit.broadcastMessage(TextUtil.format("&#ffd166Bounty alert &8» &f" + top.targetName()
            + " &7is worth &f$" + NumberFormatUtil.compact(top.amount())
            + " &7and is ranked &f" + bountyManager.getTier(top.targetId()).displayName()));
    }
}
