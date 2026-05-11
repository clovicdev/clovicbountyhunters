package me.clovic.bountyhunter.protection;

import org.bukkit.Location;

public final class NoOpProtectionService implements ProtectionService {
    @Override
    public boolean isBountySafe(Location location) {
        return location == null || location.getWorld() == null || !location.getWorld().getPVP();
    }
}
