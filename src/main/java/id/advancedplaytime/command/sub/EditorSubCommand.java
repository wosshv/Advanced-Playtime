package id.advancedplaytime.command.sub;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import id.advancedplaytime.command.SubCommand;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class EditorSubCommand implements SubCommand {

    private final AdvancedPlaytimePlugin plugin;

    public EditorSubCommand(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getName() {
        return "editor";
    }

    @Override
    public String getPermission() {
        return "advancedplaytime.admin.editor";
    }

    @Override
    public boolean isPlayerOnly() {
        return true;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        plugin.getAdminEditorGui().open((Player) sender);
    }
}
