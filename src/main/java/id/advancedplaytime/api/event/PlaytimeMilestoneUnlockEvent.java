package id.advancedplaytime.api.event;

import id.advancedplaytime.model.RewardMilestone;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

public class PlaytimeMilestoneUnlockEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final RewardMilestone milestone;

    public PlaytimeMilestoneUnlockEvent(Player player, RewardMilestone milestone) {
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
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
