package id.advancedplaytime.command.sub;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import id.advancedplaytime.command.SubCommand;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;

public class GuiSubCommand implements SubCommand {

    private final AdvancedPlaytimePlugin plugin;

    public GuiSubCommand(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getName() {
        return "gui";
    }

    @Override
    public List<String> getAliases() {
        return List.of("menu");
    }

    @Override
    public String getPermission() {
        return "advancedplaytime.gui";
    }

    @Override
    public boolean isPlayerOnly() {
        return true;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        plugin.getRewardsGui().open((Player) sender, 1);
    }
}
