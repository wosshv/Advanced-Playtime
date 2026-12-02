package id.advancedplaytime.util;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.concurrent.TimeUnit;

public class SchedulerAdapter {

    private final Plugin plugin;

    public SchedulerAdapter(Plugin plugin) {
        this.plugin = plugin;
    }

    public ScheduledTask runAsync(Runnable task) {
        return Bukkit.getAsyncScheduler().runNow(plugin, scheduledTask -> task.run());
    }

    public ScheduledTask runAsyncTimer(Runnable task, long initialDelaySeconds, long periodSeconds) {
        return Bukkit.getAsyncScheduler().runAtFixedRate(
                plugin,
                scheduledTask -> task.run(),
                Math.max(1L, initialDelaySeconds),
                Math.max(1L, periodSeconds),
                TimeUnit.SECONDS
        );
    }

    public ScheduledTask runGlobal(Runnable task) {
        return Bukkit.getGlobalRegionScheduler().run(plugin, scheduledTask -> task.run());
    }

    public ScheduledTask runGlobalTimer(Runnable task, long initialDelayTicks, long periodTicks) {
        return Bukkit.getGlobalRegionScheduler().runAtFixedRate(
                plugin,
                scheduledTask -> task.run(),
                Math.max(1L, initialDelayTicks),
                Math.max(1L, periodTicks)
        );
    }

    public void runForPlayer(Player player, Runnable task) {
        if (player == null || !player.isOnline()) {
            return;
        }
        player.getScheduler().run(plugin, scheduledTask -> task.run(), null);
    }

    public void runForPlayerDelayed(Player player, Runnable task, long delayTicks) {
        if (player == null || !player.isOnline()) {
            return;
        }
        player.getScheduler().runDelayed(plugin, scheduledTask -> task.run(), null, Math.max(1L, delayTicks));
    }

    public void cancelAll() {
        Bukkit.getAsyncScheduler().cancelTasks(plugin);
        Bukkit.getGlobalRegionScheduler().cancelTasks(plugin);
    }
}
