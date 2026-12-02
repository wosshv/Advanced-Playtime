package id.advancedplaytime.command.sub;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import id.advancedplaytime.command.SubCommand;
import id.advancedplaytime.model.RewardMilestone;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class RewardSubCommand implements SubCommand {

    private final AdvancedPlaytimePlugin plugin;

    public RewardSubCommand(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getName() {
        return "reward";
    }

    @Override
    public List<String> getAliases() {
        return List.of("rewards");
    }

    @Override
    public String getPermission() {
        return "advancedplaytime.reward";
    }

    @Override
    public boolean isPlayerOnly() {
        return true;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        Player player = (Player) sender;
        if (args.length == 0) {
            plugin.getRewardsGui().open(player, 1);
            return;
        }
        String action = args[0].toLowerCase(Locale.ROOT);
        if ("claimall".equals(action)) {
            int count = plugin.getRewardManager().claimAll(player);
            if (count > 0) {
                plugin.getMessageManager().send(player, "reward.claimed-all", Map.of("count", String.valueOf(count)));
            } else {
                plugin.getMessageManager().send(player, "reward.none-claimable");
            }
            return;
        }
        if ("claim".equals(action) && args.length >= 2) {
            RewardMilestone milestone = plugin.getRewardManager().getMilestone(args[1]);
            if (milestone == null) {
                plugin.getMessageManager().send(player, "reward.not-found", Map.of("id", args[1]));
                return;
            }
            plugin.getRewardManager().claim(player, milestone, true);
            return;
        }
        plugin.getRewardsGui().open(player, 1);
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return List.of("claim", "claimall").stream().filter(s -> s.startsWith(prefix)).toList();
        }
        if (args.length == 2 && "claim".equalsIgnoreCase(args[0])) {
            String prefix = args[1].toLowerCase(Locale.ROOT);
            List<String> ids = new ArrayList<>();
            for (RewardMilestone m : plugin.getRewardManager().getMilestones()) {
                if (m.getId().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                    ids.add(m.getId());
                }
            }
            return ids;
        }
        return List.of();
    }
}
