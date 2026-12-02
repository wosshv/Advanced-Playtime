package id.advancedplaytime.command.sub;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import id.advancedplaytime.command.SubCommand;
import id.advancedplaytime.config.MessageManager;
import id.advancedplaytime.model.PlayerPlaytime;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public class ResetSubCommand implements SubCommand {

    private final AdvancedPlaytimePlugin plugin;

    public ResetSubCommand(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getName() {
        return "reset";
    }

    @Override
    public String getPermission() {
        return "advancedplaytime.admin.reset";
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        MessageManager msg = plugin.getMessageManager();
        if (args.length == 0) {
            msg.send(sender, "general.player-not-found", Map.of("player", "?"));
            return;
        }
        if ("all".equalsIgnoreCase(args[0])) {
            if (args.length < 2 || !"confirm".equalsIgnoreCase(args[1])) {
                msg.send(sender, "admin.reset-all-confirm");
                return;
            }
            plugin.getPlaytimeManager().resetAll();
            msg.send(sender, "admin.reset-all-done");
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
            plugin.getPlaytimeManager().resetPlayer(data);
            plugin.getLeaderboardManager().refreshNow();
            sendSafe(sender, () -> msg.send(sender, "admin.reset-player", Map.of("player", data.getPlayerName())));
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
            List<String> list = new ArrayList<>();
            if ("all".startsWith(prefix)) {
                list.add("all");
            }
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                    list.add(p.getName());
                }
            }
            return list;
        }
        if (args.length == 2 && "all".equalsIgnoreCase(args[0])) {
            return List.of("confirm");
        }
        return List.of();
    }
}
