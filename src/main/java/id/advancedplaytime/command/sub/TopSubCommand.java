package id.advancedplaytime.command.sub;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import id.advancedplaytime.command.SubCommand;
import id.advancedplaytime.config.MessageManager;
import id.advancedplaytime.model.LeaderboardEntry;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;

public class TopSubCommand implements SubCommand {

    private final AdvancedPlaytimePlugin plugin;

    public TopSubCommand(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getName() {
        return "top";
    }

    @Override
    public List<String> getAliases() {
        return List.of("leaderboard", "lb");
    }

    @Override
    public String getPermission() {
        return "advancedplaytime.top";
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        int page = 1;
        if (args.length >= 1) {
            try {
                page = Math.max(1, Integer.parseInt(args[0]));
            } catch (NumberFormatException ignored) {
            }
        }

        if (sender instanceof Player player && plugin.getConfigManager().isLeaderboardGuiByDefault()) {
            plugin.getLeaderboardGui().open(player, page);
            return;
        }

        MessageManager msg = plugin.getMessageManager();
        List<LeaderboardEntry> entries = plugin.getLeaderboardManager().getEntries();
        if (entries.isEmpty()) {
            msg.send(sender, "leaderboard.empty");
            return;
        }

        int perPage = plugin.getConfigManager().getLeaderboardChatEntriesPerPage();
        int maxPage = Math.max(1, (int) Math.ceil((double) entries.size() / perPage));
        page = Math.min(page, maxPage);

        sender.sendMessage(msg.get("leaderboard.header", Map.of(
                "page", String.valueOf(page),
                "max_page", String.valueOf(maxPage)
        )));

        int start = (page - 1) * perPage;
        int end = Math.min(entries.size(), start + perPage);
        for (int i = start; i < end; i++) {
            LeaderboardEntry e = entries.get(i);
            sender.sendMessage(msg.get("leaderboard.entry", Map.of(
                    "rank", String.valueOf(e.rank()),
                    "player", e.playerName(),
                    "time", msg.formatTime(e.totalSeconds())
            )));
        }
    }
}
