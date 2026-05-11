package me.clovic.bountyhunter.events;

import me.clovic.bountyhunter.model.BountyRecord;
import me.clovic.bountyhunter.model.BountyTier;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public final class BountyClaimEvent extends Event implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();

    private final Player hunter;
    private final Player victim;
    private final BountyRecord bountyRecord;
    private final BountyTier tier;
    private boolean cancelled;
    private String cancellationReason = "";

    public BountyClaimEvent(Player hunter, Player victim, BountyRecord bountyRecord, BountyTier tier) {
        this.hunter = hunter;
        this.victim = victim;
        this.bountyRecord = bountyRecord;
        this.tier = tier;
    }

    public Player hunter() {
        return hunter;
    }

    public Player victim() {
        return victim;
    }

    public BountyRecord bountyRecord() {
        return bountyRecord;
    }

    public BountyTier tier() {
        return tier;
    }

    public String cancellationReason() {
        return cancellationReason;
    }

    public void cancel(String reason) {
        this.cancelled = true;
        this.cancellationReason = reason;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
