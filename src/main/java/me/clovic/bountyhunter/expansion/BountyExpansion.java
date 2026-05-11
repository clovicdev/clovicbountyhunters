package me.clovic.bountyhunter.expansion;

import java.util.Comparator;
import java.util.List;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.clovic.bountyhunter.model.BountyRecord;
import me.clovic.bountyhunter.services.BountyManager;
import me.clovic.bountyhunter.util.NumberFormatUtil;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class BountyExpansion extends PlaceholderExpansion {
    private final BountyManager bountyManager;

    public BountyExpansion(BountyManager bountyManager) {
        this.bountyManager = bountyManager;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "clovicbountyhunter";
    }

    @Override
    public @NotNull String getAuthor() {
        return "Clovic";
    }

    @Override
    public @NotNull String getVersion() {
        return "1.0.0-STABLE";
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(OfflinePlayer player, @NotNull String params) {
        String lower = params.toLowerCase();
        if (player != null && lower.equals("bounty")) {
            return NumberFormatUtil.money(bountyManager.getBounty(player.getUniqueId()).map(BountyRecord::amount).orElse(0.0D));
        }
        if (player != null && lower.equals("tier")) {
            return bountyManager.getTier(player.getUniqueId()).displayName();
        }
        if (lower.equals("total_pool")) {
            return NumberFormatUtil.money(bountyManager.totalPool());
        }
        if (lower.equals("threshold_multiplier")) {
            return NumberFormatUtil.money(bountyManager.thresholdService().economyMultiplier());
        }
        if (lower.startsWith("top_name_")) {
            return topValue(lower.substring("top_name_".length()), true);
        }
        if (lower.startsWith("top_amount_")) {
            return topValue(lower.substring("top_amount_".length()), false);
        }
        return null;
    }

    private String topValue(String rawPosition, boolean name) {
        try {
            int position = Integer.parseInt(rawPosition);
            if (position <= 0) {
                return "";
            }
            List<BountyRecord> top = bountyManager.top(position, Comparator.comparingDouble(BountyRecord::amount).reversed());
            if (top.size() < position) {
                return "";
            }
            BountyRecord record = top.get(position - 1);
            return name ? record.targetName() : NumberFormatUtil.money(record.amount());
        } catch (NumberFormatException exception) {
            return "";
        }
    }
}
