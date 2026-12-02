package id.advancedplaytime.manager;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import id.advancedplaytime.model.PlayerPlaytime;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PlaytimeManager {

    private final AdvancedPlaytimePlugin plugin;
    private final Map<UUID, PlayerPlaytime> onlineCache;

    public PlaytimeManager(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
        this.onlineCache = new ConcurrentHashMap<>();
    }

    public void loadOnlinePlayers() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            handleJoin(player);
        }
    }

    public void handleJoin(Player player) {
        UUID uuid = player.getUniqueId();
        String name = player.getName();
        plugin.getAfkManager().recordActivity(player);
        plugin.getScheduler().runAsync(() -> {
            PlayerPlaytime data = plugin.getStorageProvider().loadPlayer(uuid, name);
            data.setPlayerName(name);
            data.resetSessionSeconds();
            onlineCache.put(uuid, data);
        });
    }

    public void handleQuit(Player player) {
        UUID uuid = player.getUniqueId();
        plugin.getAfkManager().removePlayer(uuid);
        PlayerPlaytime data = onlineCache.remove(uuid);
        if (data != null) {
            plugin.getScheduler().runAsync(() -> plugin.getStorageProvider().savePlayer(data));
        }
    }

    public void tickSecond() {
        boolean pauseAfk = plugin.getConfigManager().isAfkEnabled() && plugin.getConfigManager().isAfkPausePlaytime();
        for (Player player : Bukkit.getOnlinePlayers()) {
            UUID uuid = player.getUniqueId();
            if (pauseAfk && plugin.getAfkManager().isAfk(uuid)) {
                continue;
            }
            PlayerPlaytime data = onlineCache.get(uuid);
            if (data != null) {
                data.incrementSeconds(1L);
            }
        }
    }

    public PlayerPlaytime getOnlineData(UUID uuid) {
        return onlineCache.get(uuid);
    }

    public Collection<PlayerPlaytime> getAllOnlineData() {
        return onlineCache.values();
    }

    public Optional<PlayerPlaytime> findPlayerSync(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            PlayerPlaytime cached = onlineCache.get(online.getUniqueId());
            if (cached != null) {
                return Optional.of(cached);
            }
        }
        for (PlayerPlaytime data : onlineCache.values()) {
            if (data.getPlayerName().equalsIgnoreCase(name)) {
                return Optional.of(data);
            }
        }
        return plugin.getStorageProvider().findByName(name);
    }

    public void savePlayerAsync(PlayerPlaytime data) {
        plugin.getScheduler().runAsync(() -> plugin.getStorageProvider().savePlayer(data));
    }

    public void saveAllOnlineSync() {
        for (PlayerPlaytime data : onlineCache.values()) {
            plugin.getStorageProvider().savePlayer(data);
        }
    }

    public void saveAllOnlineAsync() {
        plugin.getScheduler().runAsync(this::saveAllOnlineSync);
    }

    public void resetPlayer(PlayerPlaytime data) {
        data.resetAll();
        savePlayerAsync(data);
    }

    public void resetAll() {
        for (PlayerPlaytime data : onlineCache.values()) {
            data.resetAll();
        }
        plugin.getScheduler().runAsync(() -> {
            plugin.getStorageProvider().wipeAll();
            saveAllOnlineSync();
            plugin.getLeaderboardManager().refreshNow();
        });
    }
}
