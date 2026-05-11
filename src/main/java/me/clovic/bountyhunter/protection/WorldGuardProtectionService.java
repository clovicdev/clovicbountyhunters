package me.clovic.bountyhunter.protection;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.flags.Flag;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.flags.registry.FlagConflictException;
import com.sk89q.worldguard.protection.flags.registry.FlagRegistry;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import org.bukkit.Location;
import org.bukkit.plugin.java.JavaPlugin;

public final class WorldGuardProtectionService implements ProtectionService {
    private static final String BOUNTY_SAFE_FLAG_NAME = "bounty-safe";

    private final StateFlag bountySafeFlag;

    public WorldGuardProtectionService(Object bountySafeFlag) {
        this.bountySafeFlag = bountySafeFlag instanceof StateFlag stateFlag ? stateFlag : null;
    }

    public static Object registerBountySafeFlag(JavaPlugin plugin) {
        try {
            FlagRegistry registry = WorldGuard.getInstance().getFlagRegistry();
            StateFlag flag = new StateFlag(BOUNTY_SAFE_FLAG_NAME, false);
            registry.register(flag);
            return flag;
        } catch (FlagConflictException conflict) {
            Flag<?> existing = WorldGuard.getInstance().getFlagRegistry().get(BOUNTY_SAFE_FLAG_NAME);
            if (existing instanceof StateFlag stateFlag) {
                return stateFlag;
            }
            plugin.getLogger().warning("WorldGuard flag 'bounty-safe' exists with an incompatible type.");
            return null;
        } catch (NoClassDefFoundError error) {
            return null;
        }
    }

    @Override
    public boolean isBountySafe(Location location) {
        if (location == null || location.getWorld() == null) {
            return true;
        }
        if (!location.getWorld().getPVP()) {
            return true;
        }

        try {
            RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
            RegionQuery query = container.createQuery();
            ApplicableRegionSet regions = query.getApplicableRegions(BukkitAdapter.adapt(location));

            StateFlag.State pvpState = regions.queryState(null, Flags.PVP);
            if (pvpState == StateFlag.State.DENY) {
                return true;
            }

            if (bountySafeFlag != null) {
                StateFlag.State bountySafeState = regions.queryState(null, bountySafeFlag);
                return bountySafeState == StateFlag.State.ALLOW;
            }
            return false;
        } catch (RuntimeException exception) {
            return false;
        }
    }
}
