package id.advancedplaytime.listener;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class PlayerSessionListener implements Listener {

    private final AdvancedPlaytimePlugin plugin;

    public PlayerSessionListener(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        plugin.getPlaytimeManager().handleJoin(event.getPlayer());
        plugin.getUpdateChecker().notifyIfAvailable(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        plugin.getPlaytimeManager().handleQuit(event.getPlayer());
    }
}
