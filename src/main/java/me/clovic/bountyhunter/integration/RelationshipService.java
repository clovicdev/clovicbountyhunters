package me.clovic.bountyhunter.integration;

import java.lang.reflect.Method;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scoreboard.Team;

public final class RelationshipService {
    public boolean blocksClaim(Player hunter, Player victim) {
        return sameScoreboardTeam(hunter, victim)
            || sameFactionsUUIDFaction(hunter, victim)
            || sameLandsArea(hunter, victim)
            || sameSuperiorIsland(hunter, victim);
    }

    private boolean sameScoreboardTeam(Player hunter, Player victim) {
        Team hunterTeam = hunter.getScoreboard().getEntryTeam(hunter.getName());
        Team victimTeam = victim.getScoreboard().getEntryTeam(victim.getName());
        return hunterTeam != null && hunterTeam.equals(victimTeam);
    }

    private boolean sameFactionsUUIDFaction(Player hunter, Player victim) {
        if (!isPluginPresent("Factions") && !isPluginPresent("FactionsUUID")) {
            return false;
        }

        try {
            Class<?> fPlayersClass = Class.forName("com.massivecraft.factions.FPlayers");
            Object fPlayers = fPlayersClass.getMethod("getInstance").invoke(null);
            Method getByPlayer = fPlayersClass.getMethod("getByPlayer", Player.class);
            Object hunterFactionPlayer = getByPlayer.invoke(fPlayers, hunter);
            Object victimFactionPlayer = getByPlayer.invoke(fPlayers, victim);
            Object hunterFaction = hunterFactionPlayer.getClass().getMethod("getFaction").invoke(hunterFactionPlayer);
            Object victimFaction = victimFactionPlayer.getClass().getMethod("getFaction").invoke(victimFactionPlayer);
            if (hunterFaction == null || victimFaction == null || !hunterFaction.equals(victimFaction)) {
                return false;
            }
            try {
                Object wilderness = hunterFaction.getClass().getMethod("isWilderness").invoke(hunterFaction);
                return wilderness instanceof Boolean value && !value;
            } catch (ReflectiveOperationException ignored) {
                return true;
            }
        } catch (ReflectiveOperationException ignored) {
            return false;
        }
    }

    private boolean sameLandsArea(Player hunter, Player victim) {
        Plugin lands = Bukkit.getPluginManager().getPlugin("Lands");
        if (lands == null || !lands.isEnabled()) {
            return false;
        }

        try {
            Class<?> integrationClass = Class.forName("me.angeschossen.lands.api.integration.LandsIntegration");
            Object integration = integrationClass.getMethod("of", Plugin.class).invoke(null, lands);
            Object hunterLand = integrationClass.getMethod("getLandPlayer", Player.class).invoke(integration, hunter);
            Object victimLand = integrationClass.getMethod("getLandPlayer", Player.class).invoke(integration, victim);
            if (hunterLand == null || victimLand == null) {
                return false;
            }
            Object hunterLandId = hunterLand.getClass().getMethod("getLands").invoke(hunterLand);
            Object victimLandId = victimLand.getClass().getMethod("getLands").invoke(victimLand);
            return hunterLandId != null && hunterLandId.equals(victimLandId);
        } catch (ReflectiveOperationException ignored) {
            return false;
        }
    }

    private boolean sameSuperiorIsland(Player hunter, Player victim) {
        if (!isPluginPresent("SuperiorSkyblock2")) {
            return false;
        }

        try {
            Class<?> apiClass = Class.forName("com.bgsoftware.superiorskyblock.api.SuperiorSkyblockAPI");
            Object hunterUser = apiClass.getMethod("getPlayer", Player.class).invoke(null, hunter);
            Object victimUser = apiClass.getMethod("getPlayer", Player.class).invoke(null, victim);
            if (hunterUser == null || victimUser == null) {
                return false;
            }
            Object hunterIsland = hunterUser.getClass().getMethod("getIsland").invoke(hunterUser);
            Object victimIsland = victimUser.getClass().getMethod("getIsland").invoke(victimUser);
            return hunterIsland != null && hunterIsland.equals(victimIsland);
        } catch (ReflectiveOperationException ignored) {
            return false;
        }
    }

    private boolean isPluginPresent(String name) {
        Plugin plugin = Bukkit.getPluginManager().getPlugin(name);
        return plugin != null && plugin.isEnabled();
    }
}
