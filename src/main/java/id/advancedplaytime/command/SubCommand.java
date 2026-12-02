package id.advancedplaytime.command;

import org.bukkit.command.CommandSender;

import java.util.Collections;
import java.util.List;

public interface SubCommand {

    String getName();

    default List<String> getAliases() {
        return Collections.emptyList();
    }

    String getPermission();

    default boolean isPlayerOnly() {
        return false;
    }

    void execute(CommandSender sender, String[] args);

    default List<String> tabComplete(CommandSender sender, String[] args) {
        return Collections.emptyList();
    }
}
