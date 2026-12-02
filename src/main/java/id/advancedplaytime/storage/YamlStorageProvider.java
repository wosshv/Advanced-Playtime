package id.advancedplaytime.storage;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import id.advancedplaytime.model.LeaderboardEntry;
import id.advancedplaytime.model.PlayerPlaytime;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class YamlStorageProvider implements StorageProvider {

    private final AdvancedPlaytimePlugin plugin;
    private File dataDir;

    public YamlStorageProvider(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getType() {
        return "YAML";
    }

    @Override
    public void init() {
        this.dataDir = new File(plugin.getDataFolder(), "data");
        if (!dataDir.exists()) {
            dataDir.mkdirs();
        }
    }

    @Override
    public void close() {
    }

    @Override
    public synchronized PlayerPlaytime loadPlayer(UUID uuid, String fallbackName) {
        File file = new File(dataDir, uuid.toString() + ".yml");
        if (!file.exists()) {
            return new PlayerPlaytime(uuid, fallbackName);
        }
        return readFile(file, uuid, fallbackName);
    }

    @Override
    public synchronized Optional<PlayerPlaytime> findByName(String playerName) {
        File[] files = dataDir.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) {
            return Optional.empty();
        }
        for (File file : files) {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
            String storedName = yaml.getString("name", "");
            if (storedName.equalsIgnoreCase(playerName)) {
                try {
                    UUID uuid = UUID.fromString(file.getName().replace(".yml", ""));
                    return Optional.of(readFromYaml(yaml, uuid, storedName));
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public synchronized void savePlayer(PlayerPlaytime data) {
        File file = new File(dataDir, data.getUuid().toString() + ".yml");
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("name", data.getPlayerName());
        yaml.set("total-seconds", data.getTotalSeconds());
        yaml.set("daily-seconds", data.getDailySeconds());
        yaml.set("weekly-seconds", data.getWeeklySeconds());
        yaml.set("last-day-key", data.getLastDayKey());
        yaml.set("last-week-key", data.getLastWeekKey());
        for (Map.Entry<String, Integer> entry : data.getClaimedRewards().entrySet()) {
            yaml.set("claimed." + entry.getKey(), entry.getValue());
        }
        try {
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save YAML player data for " + data.getUuid() + ": " + e.getMessage());
        }
    }

    @Override
    public synchronized void deletePlayer(UUID uuid) {
        File file = new File(dataDir, uuid.toString() + ".yml");
        if (file.exists()) {
            file.delete();
        }
    }

    @Override
    public synchronized void wipeAll() {
        File[] files = dataDir.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files != null) {
            for (File file : files) {
                file.delete();
            }
        }
    }

    @Override
    public synchronized List<PlayerPlaytime> loadAll() {
        List<PlayerPlaytime> list = new ArrayList<>();
        File[] files = dataDir.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) {
            return list;
        }
        for (File file : files) {
            try {
                UUID uuid = UUID.fromString(file.getName().replace(".yml", ""));
                list.add(readFile(file, uuid, "Unknown"));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return list;
    }

    @Override
    public synchronized List<LeaderboardEntry> getTop(int limit) {
        List<PlayerPlaytime> all = loadAll();
        all.sort(Comparator.comparingLong(PlayerPlaytime::getTotalSeconds).reversed());
        List<LeaderboardEntry> entries = new ArrayList<>();
        int max = Math.min(limit, all.size());
        for (int i = 0; i < max; i++) {
            PlayerPlaytime data = all.get(i);
            entries.add(new LeaderboardEntry(data.getUuid(), data.getPlayerName(), data.getTotalSeconds(), i + 1));
        }
        return entries;
    }

    private PlayerPlaytime readFile(File file, UUID uuid, String fallbackName) {
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        return readFromYaml(yaml, uuid, fallbackName);
    }

    private PlayerPlaytime readFromYaml(YamlConfiguration yaml, UUID uuid, String fallbackName) {
        String name = yaml.getString("name", fallbackName);
        long total = yaml.getLong("total-seconds", 0L);
        long daily = yaml.getLong("daily-seconds", 0L);
        long weekly = yaml.getLong("weekly-seconds", 0L);
        long lastDay = yaml.getLong("last-day-key", PlayerPlaytime.currentDayKey());
        long lastWeek = yaml.getLong("last-week-key", PlayerPlaytime.currentWeekKey());
        Map<String, Integer> claims = new HashMap<>();
        ConfigurationSection section = yaml.getConfigurationSection("claimed");
        if (section != null) {
            for (String key : section.getKeys(false)) {
                claims.put(key, section.getInt(key, 0));
            }
        }
        return new PlayerPlaytime(uuid, name, total, daily, weekly, lastDay, lastWeek, claims);
    }
}
