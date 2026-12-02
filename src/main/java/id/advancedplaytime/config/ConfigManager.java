package id.advancedplaytime.config;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.List;

public class ConfigManager {

    private final AdvancedPlaytimePlugin plugin;
    private FileConfiguration config;
    private File rewardsFile;
    private FileConfiguration rewardsConfig;
    private File guiFile;
    private FileConfiguration guiConfig;

    public ConfigManager(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        this.config = plugin.getConfig();

        this.rewardsFile = new File(plugin.getDataFolder(), "rewards.yml");
        if (!rewardsFile.exists()) {
            plugin.saveResource("rewards.yml", false);
        }
        this.rewardsConfig = YamlConfiguration.loadConfiguration(rewardsFile);

        this.guiFile = new File(plugin.getDataFolder(), "gui.yml");
        if (!guiFile.exists()) {
            plugin.saveResource("gui.yml", false);
        }
        this.guiConfig = YamlConfiguration.loadConfiguration(guiFile);
    }

    public void saveMainConfig() {
        plugin.saveConfig();
    }

    public void saveRewardsConfig() {
        try {
            rewardsConfig.save(rewardsFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save rewards.yml: " + e.getMessage());
        }
    }

    public FileConfiguration getConfig() {
        return config;
    }

    public FileConfiguration getRewardsConfig() {
        return rewardsConfig;
    }

    public FileConfiguration getGuiConfig() {
        return guiConfig;
    }

    public String getLanguage() {
        return config.getString("language", "en_US");
    }

    public String getDefaultCommandAction() {
        return config.getString("default-command-action", "GUI").toUpperCase();
    }

    public String getStorageType() {
        return config.getString("storage.type", "SQLITE").toUpperCase();
    }

    public void setStorageType(String type) {
        config.set("storage.type", type.toUpperCase());
        saveMainConfig();
    }

    public int getAutoSaveIntervalSeconds() {
        return Math.max(30, config.getInt("storage.auto-save-interval-seconds", 300));
    }

    public boolean isAfkEnabled() {
        return config.getBoolean("afk.enabled", true);
    }

    public long getAfkTimeoutSeconds() {
        return Math.max(10L, config.getLong("afk.timeout-seconds", 300L));
    }

    public boolean isAfkPausePlaytime() {
        return config.getBoolean("afk.pause-playtime", true);
    }

    public boolean isAfkNotifyPlayer() {
        return config.getBoolean("afk.notify-player", true);
    }

    public boolean isAfkCheckHeadRotation() {
        return config.getBoolean("afk.check-head-rotation", true);
    }

    public boolean isAutoClaimEnabled() {
        return config.getBoolean("rewards.auto-claim", false);
    }

    public boolean isNotifyWhenClaimable() {
        return config.getBoolean("rewards.notify-when-claimable", true);
    }

    public int getRewardCheckIntervalSeconds() {
        return Math.max(2, config.getInt("rewards.check-interval-seconds", 10));
    }

    public boolean isSoundsEnabled() {
        return config.getBoolean("rewards.sounds.enabled", true);
    }

    public String getSoundKey(String name) {
        return config.getString("rewards.sounds." + name, "minecraft:ui.button.click");
    }

    public int getLeaderboardMaxEntries() {
        return Math.max(10, config.getInt("leaderboard.max-entries", 100));
    }

    public int getLeaderboardRefreshSeconds() {
        return Math.max(10, config.getInt("leaderboard.refresh-interval-seconds", 60));
    }

    public int getLeaderboardChatEntriesPerPage() {
        return Math.max(1, config.getInt("leaderboard.chat-entries-per-page", 10));
    }

    public boolean isLeaderboardGuiByDefault() {
        return config.getBoolean("leaderboard.open-gui-by-default", true);
    }

    public int getProgressBarLength() {
        return Math.max(5, config.getInt("progress-bar.length", 14));
    }

    public String getProgressBarFilledSymbol() {
        return config.getString("progress-bar.filled-symbol", "|");
    }

    public String getProgressBarEmptySymbol() {
        return config.getString("progress-bar.empty-symbol", "|");
    }

    public String getProgressBarFilledColor() {
        return config.getString("progress-bar.filled-color", "<green>");
    }

    public String getProgressBarEmptyColor() {
        return config.getString("progress-bar.empty-color", "<dark_gray>");
    }

    public boolean isUpdateCheckerEnabled() {
        return config.getBoolean("update-checker.enabled", true);
    }

    public boolean isUpdateCheckerNotifyOps() {
        return config.getBoolean("update-checker.notify-ops-on-join", true);
    }

    public Material parseMaterial(String name, Material fallback) {
        if (name == null || name.isBlank()) {
            return fallback;
        }
        Material mat = Material.matchMaterial(name.trim().toUpperCase());
        return mat == null || mat.isAir() ? fallback : mat;
    }

    public List<Integer> getIntList(FileConfiguration cfg, String path, List<Integer> defaults) {
        List<Integer> values = cfg.getIntegerList(path);
        return values.isEmpty() ? defaults : values;
    }
}
