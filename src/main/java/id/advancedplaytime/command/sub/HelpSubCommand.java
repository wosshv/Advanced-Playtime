package id.advancedplaytime.command.sub;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import id.advancedplaytime.command.SubCommand;
import id.advancedplaytime.config.MessageManager;
import org.bukkit.command.CommandSender;

import java.util.Map;

public class HelpSubCommand implements SubCommand {

    private final AdvancedPlaytimePlugin plugin;

    public HelpSubCommand(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getName() {
        return "help";
    }

    @Override
    public String getPermission() {
        return "advancedplaytime.use";
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        MessageManager msg = plugin.getMessageManager();
        sender.sendMessage(msg.get("help.header"));
        msg.sendList(sender, "help.entries", Map.of());
        if (sender.hasPermission("advancedplaytime.admin")) {
            msg.sendList(sender, "help.admin-entries", Map.of());
        }
    }
}
