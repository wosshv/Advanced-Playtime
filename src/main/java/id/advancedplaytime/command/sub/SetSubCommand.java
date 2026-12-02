package id.advancedplaytime.command.sub;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import id.advancedplaytime.command.SubCommand;
import id.advancedplaytime.config.MessageManager;
import id.advancedplaytime.model.PlayerPlaytime;
import id.advancedplaytime.util.TimeFormatter;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public class SetSubCommand implements SubCommand {

    private final AdvancedPlaytimePlugin plugin;

    public SetSubCommand(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getName() {
        return "set";
    }

    @Override
    public String getPermission() {
        return "advancedplaytime.admin.modify";
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        MessageManager msg = plugin.getMessageManager();
        if (args.length < 2) {
            msg.send(sender, "general.invalid-time");
            return;
        }
        long seconds = TimeFormatter.parseDurationSeconds(args[1]);
        if (seconds < 0L) {
            msg.send(sender, "general.invalid-time");
            return;
        }
        String targetName = args[0];
        plugin.getScheduler().runAsync(() -> {
            Optional<PlayerPlaytime> found = plugin.getPlaytimeManager().findPlayerSync(targetName);
            if (found.isEmpty()) {
                sendSafe(sender, () -> msg.send(sender, "general.player-not-found", Map.of("player", targetName)));
                return;
            }
            PlayerPlaytime data = found.get();
            data.setTotalSeconds(seconds);
            plugin.getStorageProvider().savePlayer(data);
            plugin.getLeaderboardManager().refreshNow();
            sendSafe(sender, () -> msg.send(sender, "admin.set", Map.of(
                    "player", data.getPlayerName(),
                    "time", msg.formatTime(seconds)
            )));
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
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(prefix))
                    .toList();
        }
        if (args.length == 2) {
            return List.of("30m", "1h", "5h", "1d");
        }
        return List.of();
    }
}
