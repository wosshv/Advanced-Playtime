package id.advancedplaytime.command.sub;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import id.advancedplaytime.command.SubCommand;
import id.advancedplaytime.config.MessageManager;
import id.advancedplaytime.model.PlayerPlaytime;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public class CheckSubCommand implements SubCommand {

    private final AdvancedPlaytimePlugin plugin;

    public CheckSubCommand(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getName() {
        return "check";
    }

    @Override
    public List<String> getAliases() {
        return List.of("info", "stats");
    }

    @Override
    public String getPermission() {
        return "advancedplaytime.check";
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        MessageManager msg = plugin.getMessageManager();
        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                msg.send(sender, "general.player-only");
                return;
            }
            PlayerPlaytime data = plugin.getPlaytimeManager().getOnlineData(player.getUniqueId());
            if (data == null) {
                return;
            }
            sendStats(sender, data, true);
            return;
        }

        if (!sender.hasPermission("advancedplaytime.check.others")) {
            msg.send(sender, "general.no-permission");
            return;
        }

        String targetName = args[0];
        plugin.getScheduler().runAsync(() -> {
            Optional<PlayerPlaytime> found = plugin.getPlaytimeManager().findPlayerSync(targetName);
            if (found.isEmpty()) {
                sendSafe(sender, () -> msg.send(sender, "general.player-not-found", Map.of("player", targetName)));
                return;
            }
            sendSafe(sender, () -> sendStats(sender, found.get(), false));
        });
    }

    private void sendStats(CommandSender sender, PlayerPlaytime data, boolean self) {
        MessageManager msg = plugin.getMessageManager();
        Map<String, String> ph = new HashMap<>();
        ph.put("player", data.getPlayerName());
        ph.put("total", msg.formatTime(data.getTotalSeconds()));
        ph.put("session", msg.formatTime(data.getSessionSeconds()));
        ph.put("daily", msg.formatTime(data.getDailySeconds()));
        ph.put("weekly", msg.formatTime(data.getWeeklySeconds()));
        ph.put("rank", plugin.getLeaderboardManager().getRankFormatted(data.getUuid()));
        ph.put("afk_status", plugin.getAfkManager().isAfk(data.getUuid()) ? msg.getRaw("afk.status-yes") : msg.getRaw("afk.status-no"));
        msg.sendList(sender, self ? "playtime.check-self" : "playtime.check-other", ph);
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
        if (args.length == 1 && sender.hasPermission("advancedplaytime.check.others")) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(prefix))
                    .toList();
        }
        return List.of();
    }
}
