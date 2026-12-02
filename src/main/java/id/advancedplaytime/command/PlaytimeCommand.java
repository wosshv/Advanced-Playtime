package id.advancedplaytime.command;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import id.advancedplaytime.command.sub.AddSubCommand;
import id.advancedplaytime.command.sub.AfkSubCommand;
import id.advancedplaytime.command.sub.CheckSubCommand;
import id.advancedplaytime.command.sub.EditorSubCommand;
import id.advancedplaytime.command.sub.GuiSubCommand;
import id.advancedplaytime.command.sub.HelpSubCommand;
import id.advancedplaytime.command.sub.MigrateSubCommand;
import id.advancedplaytime.command.sub.ReloadSubCommand;
import id.advancedplaytime.command.sub.RemoveSubCommand;
import id.advancedplaytime.command.sub.ResetSubCommand;
import id.advancedplaytime.command.sub.RewardSubCommand;
import id.advancedplaytime.command.sub.SetSubCommand;
import id.advancedplaytime.command.sub.TopSubCommand;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class PlaytimeCommand implements CommandExecutor, TabCompleter {

    private final AdvancedPlaytimePlugin plugin;
    private final Map<String, SubCommand> subCommands;
    private final Map<String, SubCommand> lookup;

    public PlaytimeCommand(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
        this.subCommands = new LinkedHashMap<>();
        this.lookup = new LinkedHashMap<>();
        registerDefaults();
    }

    private void registerDefaults() {
        register(new GuiSubCommand(plugin));
        register(new RewardSubCommand(plugin));
        register(new CheckSubCommand(plugin));
        register(new TopSubCommand(plugin));
        register(new AfkSubCommand(plugin));
        register(new EditorSubCommand(plugin));
        register(new SetSubCommand(plugin));
        register(new AddSubCommand(plugin));
        register(new RemoveSubCommand(plugin));
        register(new ResetSubCommand(plugin));
        register(new MigrateSubCommand(plugin));
        register(new ReloadSubCommand(plugin));
        register(new HelpSubCommand(plugin));
    }

    private void register(SubCommand sub) {
        String key = sub.getName().toLowerCase(Locale.ROOT);
        subCommands.put(key, sub);
        lookup.put(key, sub);
        for (String alias : sub.getAliases()) {
            lookup.put(alias.toLowerCase(Locale.ROOT), sub);
        }
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("advancedplaytime.use")) {
            plugin.getMessageManager().send(sender, "general.no-permission");
            return true;
        }

        if (args.length == 0) {
            if (sender instanceof Player player) {
                String defaultAction = plugin.getConfigManager().getDefaultCommandAction();
                if ("GUI".equals(defaultAction) && player.hasPermission("advancedplaytime.gui")) {
                    plugin.getRewardsGui().open(player, 1);
                } else {
                    lookup.get("check").execute(sender, new String[0]);
                }
            } else {
                lookup.get("help").execute(sender, new String[0]);
            }
            return true;
        }

        SubCommand sub = lookup.get(args[0].toLowerCase(Locale.ROOT));
        if (sub == null) {
            plugin.getMessageManager().send(sender, "general.unknown-subcommand");
            return true;
        }

        if (sub.isPlayerOnly() && !(sender instanceof Player)) {
            plugin.getMessageManager().send(sender, "general.player-only");
            return true;
        }

        if (sub.getPermission() != null && !sub.getPermission().isBlank() && !sender.hasPermission(sub.getPermission())) {
            plugin.getMessageManager().send(sender, "general.no-permission");
            return true;
        }

        String[] subArgs = Arrays.copyOfRange(args, 1, args.length);
        sub.execute(sender, subArgs);
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            List<String> matches = new ArrayList<>();
            for (SubCommand sub : subCommands.values()) {
                if (sub.getPermission() != null && !sub.getPermission().isBlank() && !sender.hasPermission(sub.getPermission())) {
                    continue;
                }
                if (sub.getName().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                    matches.add(sub.getName());
                }
            }
            return matches;
        }
        SubCommand sub = lookup.get(args[0].toLowerCase(Locale.ROOT));
        if (sub == null) {
            return List.of();
        }
        if (sub.getPermission() != null && !sub.getPermission().isBlank() && !sender.hasPermission(sub.getPermission())) {
            return List.of();
        }
        String[] subArgs = Arrays.copyOfRange(args, 1, args.length);
        return sub.tabComplete(sender, subArgs);
    }
}
