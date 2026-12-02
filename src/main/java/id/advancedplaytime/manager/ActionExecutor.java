package id.advancedplaytime.manager;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import id.advancedplaytime.model.RewardMilestone;
import id.advancedplaytime.util.SoundUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.time.Duration;
import java.util.List;
import java.util.Locale;

public class ActionExecutor {

    private final AdvancedPlaytimePlugin plugin;

    public ActionExecutor(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
    }

    public void executeAll(Player player, RewardMilestone milestone, List<String> actions) {
        if (actions == null || actions.isEmpty()) {
            return;
        }
        for (String raw : actions) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            executeSingle(player, milestone, raw.trim());
        }
    }

    public void executeSingle(Player player, RewardMilestone milestone, String raw) {
        String replaced = raw
                .replace("{player}", player.getName())
                .replace("{uuid}", player.getUniqueId().toString())
                .replace("{reward}", milestone.getId())
                .replace("{display_name}", milestone.getDisplayName());

        if (replaced.startsWith("[")) {
            int closeIdx = replaced.indexOf(']');
            if (closeIdx > 1) {
                String tag = replaced.substring(1, closeIdx).trim().toUpperCase(Locale.ROOT);
                String payload = replaced.substring(closeIdx + 1).trim();
                dispatchTag(player, tag, payload);
                return;
            }
        }

        runConsoleCommand(stripLeadingSlash(replaced));
    }

    private void dispatchTag(Player player, String tag, String payload) {
        switch (tag) {
            case "CONSOLE_COMMAND", "CONSOLE" -> runConsoleCommand(stripLeadingSlash(payload));
            case "PLAYER_COMMAND", "PLAYER" -> runPlayerCommand(player, stripLeadingSlash(payload));
            case "OP_COMMAND", "OP" -> runOpCommand(player, stripLeadingSlash(payload));
            case "MESSAGE", "MSG" -> {
                Component msg = plugin.getMessageManager().parse(payload);
                plugin.getScheduler().runForPlayer(player, () -> player.sendMessage(msg));
            }
            case "BROADCAST", "BC" -> {
                Component msg = plugin.getMessageManager().parse(payload);
                plugin.getScheduler().runGlobal(() -> Bukkit.broadcast(msg));
            }
            case "TITLE" -> sendTitle(player, payload);
            case "ACTIONBAR", "ACTION_BAR" -> {
                Component bar = plugin.getMessageManager().parse(payload);
                plugin.getScheduler().runForPlayer(player, () -> player.sendActionBar(bar));
            }
            case "SOUND" -> playSound(player, payload);
            case "GIVE_XP", "XP" -> giveXp(player, payload, false);
            case "GIVE_LEVEL", "LEVEL" -> giveXp(player, payload, true);
            case "EFFECT" -> applyEffect(player, payload);
            case "CLOSE" -> plugin.getScheduler().runForPlayer(player, player::closeInventory);
            default -> runConsoleCommand(stripLeadingSlash(payload.isBlank() ? tag : payload));
        }
    }

    private void runConsoleCommand(String command) {
        if (command.isBlank()) {
            return;
        }
        plugin.getScheduler().runGlobal(() -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command));
    }

    private void runPlayerCommand(Player player, String command) {
        if (command.isBlank()) {
            return;
        }
        plugin.getScheduler().runForPlayer(player, () -> player.performCommand(command));
    }

    private void runOpCommand(Player player, String command) {
        if (command.isBlank()) {
            return;
        }
        plugin.getScheduler().runForPlayer(player, () -> {
            boolean wasOp = player.isOp();
            try {
                if (!wasOp) {
                    player.setOp(true);
                }
                player.performCommand(command);
            } finally {
                if (!wasOp) {
                    player.setOp(false);
                }
            }
        });
    }

    private void sendTitle(Player player, String payload) {
        String[] parts = payload.split("\\|", 2);
        Component mainTitle = plugin.getMessageManager().parse(parts[0].trim());
        Component subTitle = parts.length > 1 ? plugin.getMessageManager().parse(parts[1].trim()) : Component.empty();
        Title title = Title.title(
                mainTitle,
                subTitle,
                Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(2), Duration.ofMillis(500))
        );
        plugin.getScheduler().runForPlayer(player, () -> player.showTitle(title));
    }

    private void playSound(Player player, String payload) {
        String[] parts = payload.split("\\s+");
        if (parts.length == 0 || parts[0].isBlank()) {
            return;
        }
        String key = parts[0];
        float volume = parts.length > 1 ? parseFloat(parts[1], 1.0f) : 1.0f;
        float pitch = parts.length > 2 ? parseFloat(parts[2], 1.0f) : 1.0f;
        plugin.getScheduler().runForPlayer(player, () -> SoundUtil.play(player, true, key, volume, pitch));
    }

    private void giveXp(Player player, String payload, boolean levels) {
        int amount;
        try {
            amount = Integer.parseInt(payload.trim());
        } catch (NumberFormatException ignored) {
            return;
        }
        if (amount == 0) {
            return;
        }
        plugin.getScheduler().runForPlayer(player, () -> {
            if (levels) {
                player.giveExpLevels(amount);
            } else {
                player.giveExp(amount);
            }
        });
    }

    private void applyEffect(Player player, String payload) {
        String[] parts = payload.split("\\s+");
        if (parts.length < 2) {
            return;
        }
        String keyName = parts[0].toLowerCase(Locale.ROOT).replace("minecraft:", "");
        PotionEffectType type = Registry.EFFECT.get(NamespacedKey.minecraft(keyName));
        if (type == null) {
            return;
        }
        int seconds;
        try {
            seconds = Math.max(1, Integer.parseInt(parts[1]));
        } catch (NumberFormatException ignored) {
            return;
        }
        int amplifier = parts.length > 2 ? Math.max(0, parseInt(parts[2], 0)) : 0;
        PotionEffect effect = new PotionEffect(type, seconds * 20, amplifier);
        plugin.getScheduler().runForPlayer(player, () -> player.addPotionEffect(effect));
    }

    private String stripLeadingSlash(String command) {
        return command.startsWith("/") ? command.substring(1).trim() : command.trim();
    }

    private float parseFloat(String raw, float fallback) {
        try {
            return Float.parseFloat(raw);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private int parseInt(String raw, int fallback) {
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
