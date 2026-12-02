package id.advancedplaytime.manager;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class AfkManager {

    private final AdvancedPlaytimePlugin plugin;
    private final Map<UUID, Long> lastActivity;
    private final Map<UUID, float[]> lastAngles;
    private final Set<UUID> afkPlayers;

    public AfkManager(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
        this.lastActivity = new ConcurrentHashMap<>();
        this.lastAngles = new ConcurrentHashMap<>();
        this.afkPlayers = ConcurrentHashMap.newKeySet();
    }

    public void recordActivity(Player player) {
        if (player == null) {
            return;
        }
        UUID uuid = player.getUniqueId();
        lastActivity.put(uuid, System.currentTimeMillis());
        if (afkPlayers.remove(uuid) && plugin.getConfigManager().isAfkNotifyPlayer()) {
            plugin.getScheduler().runForPlayer(player, () -> plugin.getMessageManager().send(player, "afk.returned"));
        }
    }

    public void recordMove(Player player, float yaw, float pitch) {
        if (player == null) {
            return;
        }
        UUID uuid = player.getUniqueId();
        if (plugin.getConfigManager().isAfkCheckHeadRotation()) {
            float[] previous = lastAngles.get(uuid);
            if (previous != null && Math.abs(previous[0] - yaw) < 0.01f && Math.abs(previous[1] - pitch) < 0.01f) {
                return;
            }
            lastAngles.put(uuid, new float[]{yaw, pitch});
        }
        recordActivity(player);
    }

    public void checkAll() {
        if (!plugin.getConfigManager().isAfkEnabled()) {
            afkPlayers.clear();
            return;
        }
        long timeoutMillis = plugin.getConfigManager().getAfkTimeoutSeconds() * 1000L;
        long now = System.currentTimeMillis();
        for (Player player : Bukkit.getOnlinePlayers()) {
            UUID uuid = player.getUniqueId();
            if (player.hasPermission("advancedplaytime.afk.bypass")) {
                afkPlayers.remove(uuid);
                continue;
            }
            long last = lastActivity.computeIfAbsent(uuid, ignored -> now);
            if (now - last >= timeoutMillis && afkPlayers.add(uuid)) {
                if (plugin.getConfigManager().isAfkNotifyPlayer()) {
                    plugin.getScheduler().runForPlayer(player, () -> plugin.getMessageManager().send(player, "afk.entered"));
                }
            }
        }
    }

    public boolean isAfk(UUID uuid) {
        return plugin.getConfigManager().isAfkEnabled() && afkPlayers.contains(uuid);
    }

    public void removePlayer(UUID uuid) {
        lastActivity.remove(uuid);
        lastAngles.remove(uuid);
        afkPlayers.remove(uuid);
    }

    public void clear() {
        lastActivity.clear();
        lastAngles.clear();
        afkPlayers.clear();
    }
}
