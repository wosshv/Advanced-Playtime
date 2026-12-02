package id.advancedplaytime.hook;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import id.advancedplaytime.model.LeaderboardEntry;
import id.advancedplaytime.model.PlayerPlaytime;
import id.advancedplaytime.model.RewardMilestone;
import id.advancedplaytime.util.TimeFormatter;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class PlaceholderApiHook extends PlaceholderExpansion {

    private final AdvancedPlaytimePlugin plugin;

    public PlaceholderApiHook(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "apt";
    }

    @Override
    public @NotNull String getAuthor() {
        return "AdvancedPlaytime";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(OfflinePlayer offlinePlayer, @NotNull String params) {
        String key = params.toLowerCase();

        if (key.startsWith("top_")) {
            return handleTopPlaceholder(key);
        }

        if (offlinePlayer == null) {
            return "";
        }

        PlayerPlaytime data = plugin.getPlaytimeManager().getOnlineData(offlinePlayer.getUniqueId());
        if (data == null) {
            return "0";
        }

        return switch (key) {
            case "time", "time_formatted" -> plugin.getMessageManager().formatTime(data.getTotalSeconds());
            case "seconds" -> String.valueOf(data.getTotalSeconds());
            case "minutes" -> String.valueOf(data.getTotalSeconds() / 60L);
            case "hours" -> String.valueOf(data.getTotalSeconds() / 3600L);
            case "days" -> String.valueOf(data.getTotalSeconds() / 86400L);
            case "session" -> plugin.getMessageManager().formatTime(data.getSessionSeconds());
            case "daily" -> plugin.getMessageManager().formatTime(data.getDailySeconds());
            case "weekly" -> plugin.getMessageManager().formatTime(data.getWeeklySeconds());
            case "rank" -> plugin.getLeaderboardManager().getRankFormatted(offlinePlayer.getUniqueId());
            case "afk" -> plugin.getAfkManager().isAfk(offlinePlayer.getUniqueId()) ? "true" : "false";
            case "claimable" -> offlinePlayer instanceof Player p
                    ? String.valueOf(plugin.getRewardManager().countClaimable(p, data))
                    : "0";
            case "next_reward" -> {
                RewardMilestone next = plugin.getRewardManager().getNextMilestone(data);
                yield next == null ? "-" : next.getId();
            }
            case "next_reward_time" -> {
                RewardMilestone next = plugin.getRewardManager().getNextMilestone(data);
                yield next == null ? "-" : plugin.getMessageManager().formatTime(plugin.getRewardManager().getRemainingSeconds(data, next));
            }
            case "progress_bar" -> {
                RewardMilestone next = plugin.getRewardManager().getNextMilestone(data);
                double progress = next == null ? 1.0 : plugin.getRewardManager().getProgress(data, next);
                yield TimeFormatter.buildProgressBar(
                        progress,
                        plugin.getConfigManager().getProgressBarLength(),
                        plugin.getConfigManager().getProgressBarFilledSymbol(),
                        plugin.getConfigManager().getProgressBarEmptySymbol(),
                        plugin.getConfigManager().getProgressBarFilledColor(),
                        plugin.getConfigManager().getProgressBarEmptyColor()
                );
            }
            default -> null;
        };
    }

    private String handleTopPlaceholder(String key) {
        String[] parts = key.split("_");
        if (parts.length < 3) {
            return "";
        }
        int position;
        try {
            position = Integer.parseInt(parts[1]);
        } catch (NumberFormatException ignored) {
            return "";
        }
        List<LeaderboardEntry> entries = plugin.getLeaderboardManager().getEntries();
        if (position < 1 || position > entries.size()) {
            return "-";
        }
        LeaderboardEntry entry = entries.get(position - 1);
        return switch (parts[2]) {
            case "name" -> entry.playerName();
            case "time" -> plugin.getMessageManager().formatTime(entry.totalSeconds());
            case "seconds" -> String.valueOf(entry.totalSeconds());
            default -> "";
        };
    }
}
