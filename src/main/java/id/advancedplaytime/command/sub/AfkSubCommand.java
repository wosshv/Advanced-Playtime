package id.advancedplaytime.command.sub;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import id.advancedplaytime.command.SubCommand;
import id.advancedplaytime.config.MessageManager;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AfkSubCommand implements SubCommand {

    private final AdvancedPlaytimePlugin plugin;

    public AfkSubCommand(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getName() {
        return "afk";
    }

    @Override
    public String getPermission() {
        return "advancedplaytime.admin.afk";
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        MessageManager msg = plugin.getMessageManager();
        Player target;
        if (args.length == 0) {
            if (!(sender instanceof Player p)) {
                msg.send(sender, "general.player-only");
                return;
            }
            target = p;
        } else {
            target = Bukkit.getPlayerExact(args[0]);
            if (target == null) {
                msg.send(sender, "general.player-not-found", Map.of("player", args[0]));
                return;
            }
        }
        String status = plugin.getAfkManager().isAfk(target.getUniqueId())
                ? msg.getRaw("afk.status-yes")
                : msg.getRaw("afk.status-no");
        msg.send(sender, "afk.check-info", Map.of("player", target.getName(), "afk_status", status));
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
        return List.of();
    }
}
