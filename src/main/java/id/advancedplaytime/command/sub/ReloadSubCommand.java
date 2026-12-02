package id.advancedplaytime.command.sub;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import id.advancedplaytime.command.SubCommand;
import org.bukkit.command.CommandSender;

public class ReloadSubCommand implements SubCommand {

    private final AdvancedPlaytimePlugin plugin;

    public ReloadSubCommand(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getName() {
        return "reload";
    }

    @Override
    public String getPermission() {
        return "advancedplaytime.admin.reload";
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        plugin.reloadAll();
        plugin.getMessageManager().send(sender, "general.reloaded");
    }
}
