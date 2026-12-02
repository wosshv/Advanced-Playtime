package id.advancedplaytime.listener;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import io.papermc.paper.event.player.AsyncChatEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;

public class AfkActivityListener implements Listener {

    private final AdvancedPlaytimePlugin plugin;

    public AfkActivityListener(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (!plugin.getConfigManager().isAfkEnabled()) {
            return;
        }
        if (event.hasChangedBlock() || event.hasChangedOrientation()) {
            plugin.getAfkManager().recordMove(event.getPlayer(), event.getTo().getYaw(), event.getTo().getPitch());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        if (plugin.getConfigManager().isAfkEnabled()) {
            plugin.getAfkManager().recordActivity(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (plugin.getConfigManager().isAfkEnabled()) {
            plugin.getAfkManager().recordActivity(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        if (plugin.getConfigManager().isAfkEnabled()) {
            plugin.getAfkManager().recordActivity(event.getPlayer());
        }
    }
}
