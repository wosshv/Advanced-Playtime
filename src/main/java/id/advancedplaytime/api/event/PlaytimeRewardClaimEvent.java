package id.advancedplaytime.api.event;

import id.advancedplaytime.model.RewardMilestone;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

public class PlaytimeRewardClaimEvent extends Event implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final RewardMilestone milestone;
    private boolean cancelled;

    public PlaytimeRewardClaimEvent(Player player, RewardMilestone milestone) {
        this.player = player;
        this.milestone = milestone;
    }

    public Player getPlayer() {
        return player;
    }

    public RewardMilestone getMilestone() {
        return milestone;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancel) {
        this.cancelled = cancel;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
