package id.advancedplaytime.config;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import id.advancedplaytime.util.TimeFormatter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class MessageManager {

    private static final List<String> BUILT_IN_LANGUAGES = List.of(
            "en_US",
            "id_ID",
            "es_ES",
            "de_DE",
            "fr_FR",
            "pt_BR",
            "zh_CN",
            "ru_RU"
    );

    private final AdvancedPlaytimePlugin plugin;
    private final MiniMessage miniMessage;
    private FileConfiguration langConfig;

    public MessageManager(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
        this.miniMessage = MiniMessage.miniMessage();
    }

    public void load(String language) {
        for (String code : BUILT_IN_LANGUAGES) {
            saveDefaultLang(code);
        }

        File langFile = new File(new File(plugin.getDataFolder(), "lang"), language + ".yml");
        if (!langFile.exists()) {
            langFile = new File(new File(plugin.getDataFolder(), "lang"), "en_US.yml");
        }
        this.langConfig = YamlConfiguration.loadConfiguration(langFile);
    }

    private void saveDefaultLang(String code) {
        File langDir = new File(plugin.getDataFolder(), "lang");
        if (!langDir.exists()) {
            langDir.mkdirs();
        }
        File target = new File(langDir, code + ".yml");
        if (!target.exists()) {
            plugin.saveResource("lang/" + code + ".yml", false);
        }
    }

    public Component parse(String raw) {
        return miniMessage.deserialize(raw == null ? "" : raw);
    }

    public Component parse(String raw, Map<String, String> placeholders) {
        return miniMessage.deserialize(applyPlaceholders(raw == null ? "" : raw, placeholders));
    }

    public String getRaw(String path) {
        return langConfig.getString(path, "<red>Missing message: " + path);
    }

    public String getRaw(String path, Map<String, String> placeholders) {
        return applyPlaceholders(getRaw(path), placeholders);
    }

    public String getPrefix() {
        return langConfig.getString("prefix", "");
    }

    public Component get(String path) {
        return parse(getRaw(path));
    }

    public Component get(String path, Map<String, String> placeholders) {
        return parse(getRaw(path, placeholders));
    }

    public Component getWithPrefix(String path) {
        return parse(getPrefix() + getRaw(path));
    }

    public Component getWithPrefix(String path, Map<String, String> placeholders) {
        return parse(getPrefix() + getRaw(path, placeholders));
    }

    public List<Component> getList(String path, Map<String, String> placeholders) {
        List<String> lines = langConfig.getStringList(path);
        List<Component> result = new ArrayList<>(lines.size());
        for (String line : lines) {
            result.add(parse(applyPlaceholders(line, placeholders)));
        }
        return result;
    }

    public void send(CommandSender sender, String path) {
        sender.sendMessage(getWithPrefix(path));
    }

    public void send(CommandSender sender, String path, Map<String, String> placeholders) {
        sender.sendMessage(getWithPrefix(path, placeholders));
    }

    public void sendList(CommandSender sender, String path, Map<String, String> placeholders) {
        for (Component line : getList(path, placeholders)) {
            sender.sendMessage(line);
        }
    }

    public String formatTime(long seconds) {
        return TimeFormatter.format(
                seconds,
                langConfig.getString("time.days", "d"),
                langConfig.getString("time.hours", "h"),
                langConfig.getString("time.minutes", "m"),
                langConfig.getString("time.seconds", "s")
        );
    }

    public String applyPlaceholders(String text, Map<String, String> placeholders) {
        if (text == null || placeholders == null || placeholders.isEmpty()) {
            return text == null ? "" : text;
        }
        String result = text;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            result = result.replace("{" + entry.getKey() + "}", entry.getValue() == null ? "" : entry.getValue());
        }
        return result;
    }

    public List<Component> parseLines(List<String> lines, Map<String, String> placeholders) {
        if (lines == null || lines.isEmpty()) {
            return Collections.emptyList();
        }
        List<Component> out = new ArrayList<>(lines.size());
        for (String line : lines) {
            out.add(parse(applyPlaceholders(line, placeholders)));
        }
        return out;
    }
}
