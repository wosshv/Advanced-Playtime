package id.advancedplaytime.api;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import id.advancedplaytime.model.LeaderboardEntry;
import id.advancedplaytime.model.PlayerPlaytime;
import id.advancedplaytime.model.RewardMilestone;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class PlaytimeAPI {

    private static AdvancedPlaytimePlugin instance;

    private PlaytimeAPI() {
    }

    public static void bind(AdvancedPlaytimePlugin plugin) {
        instance = plugin;
    }

    public static Optional<PlayerPlaytime> getOnlinePlaytime(UUID uuid) {
        if (instance == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(instance.getPlaytimeManager().getOnlineData(uuid));
    }

    public static long getTotalSeconds(UUID uuid) {
        return getOnlinePlaytime(uuid).map(PlayerPlaytime::getTotalSeconds).orElse(0L);
    }

    public static boolean isAfk(UUID uuid) {
        return instance != null && instance.getAfkManager().isAfk(uuid);
    }

    public static List<LeaderboardEntry> getLeaderboard() {
        return instance == null ? List.of() : instance.getLeaderboardManager().getEntries();
    }

    public static Collection<RewardMilestone> getRewards() {
        return instance == null ? List.of() : instance.getRewardManager().getMilestones();
    }

    public static boolean claimReward(Player player, String rewardId) {
        if (instance == null) {
            return false;
        }
        RewardMilestone milestone = instance.getRewardManager().getMilestone(rewardId);
        return milestone != null && instance.getRewardManager().claim(player, milestone, false);
    }
}
