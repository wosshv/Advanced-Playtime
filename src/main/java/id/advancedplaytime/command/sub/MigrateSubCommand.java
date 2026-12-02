package id.advancedplaytime.command.sub;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import id.advancedplaytime.command.SubCommand;
import id.advancedplaytime.config.MessageManager;
import id.advancedplaytime.storage.StorageProvider;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MigrateSubCommand implements SubCommand {

    private final AdvancedPlaytimePlugin plugin;

    public MigrateSubCommand(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getName() {
        return "migrate";
    }

    @Override
    public String getPermission() {
        return "advancedplaytime.admin.migrate";
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        MessageManager msg = plugin.getMessageManager();
        if (args.length < 1) {
            msg.send(sender, "admin.migrate-failed", Map.of("error", "Specify yaml, sqlite, or mysql"));
            return;
        }
        String targetType = args[0].toUpperCase(Locale.ROOT);
        if (!List.of("YAML", "SQLITE", "MYSQL").contains(targetType)) {
            msg.send(sender, "admin.migrate-failed", Map.of("error", "Invalid storage type: " + targetType));
            return;
        }
        StorageProvider current = plugin.getStorageProvider();
        if (current.getType().equalsIgnoreCase(targetType)) {
            msg.send(sender, "admin.migrate-same", Map.of("target", targetType));
            return;
        }
        msg.send(sender, "admin.migrate-started", Map.of("target", targetType));
        plugin.getScheduler().runAsync(() -> {
            StorageProvider target = plugin.getStorageMigrator().createProvider(targetType);
            try {
                plugin.getPlaytimeManager().saveAllOnlineSync();
                int count = plugin.getStorageMigrator().migrate(current, target);
                plugin.swapStorageProvider(target);
                plugin.getConfigManager().setStorageType(targetType);
                plugin.getLeaderboardManager().refreshNow();
                sendSafe(sender, () -> msg.send(sender, "admin.migrate-done", Map.of(
                        "count", String.valueOf(count),
                        "target", targetType
                )));
            } catch (Exception e) {
                target.close();
                sendSafe(sender, () -> msg.send(sender, "admin.migrate-failed", Map.of(
                        "error", e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()
                )));
            }
        });
    }

    private void sendSafe(CommandSender sender, Runnable task) {
        if (sender instanceof Player player) {
            plugin.getScheduler().runForPlayer(player, task);
        } else {
            plugin.getScheduler().runGlobal(task);
        }
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return List.of("yaml", "sqlite", "mysql").stream()
                    .filter(s -> s.startsWith(prefix))
                    .toList();
        }
        return List.of();
    }
}
