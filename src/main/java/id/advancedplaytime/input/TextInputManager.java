package id.advancedplaytime.input;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;
import java.util.UUID;
import java.util.function.Consumer;

public class TextInputManager {

    private static final int PROTOCOL_1_21_6 = 771;

    private final AdvancedPlaytimePlugin plugin;
    private final AnvilTextInput anvilTextInput;
    private final boolean dialogApiPresent;
    private final boolean floodgatePresent;

    public TextInputManager(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
        this.anvilTextInput = new AnvilTextInput(plugin);
        this.dialogApiPresent = hasClass("io.papermc.paper.dialog.Dialog");
        this.floodgatePresent = hasClass("org.geysermc.floodgate.api.FloodgateApi")
                && hasClass("org.geysermc.cumulus.form.CustomForm");
    }

    public AnvilTextInput getAnvilTextInput() {
        return anvilTextInput;
    }

    public void open(
            Player player,
            String title,
            String label,
            String initialValue,
            String placeholder,
            Consumer<String> onSubmit,
            Runnable onCancel
    ) {
        if (floodgatePresent && BedrockFormInput.isBedrockPlayer(player.getUniqueId())) {
            boolean sent = BedrockFormInput.open(plugin, player, title, label, initialValue, placeholder, onSubmit, onCancel);
            if (sent) {
                return;
            }
        }

        if (canUseJavaDialog(player)) {
            try {
                JavaDialogInput.open(plugin, player, title, label, initialValue, placeholder, onSubmit, onCancel);
                return;
            } catch (Throwable ignored) {
            }
        }

        anvilTextInput.open(player, title, initialValue, placeholder, onSubmit, onCancel);
    }

    public void clear() {
        anvilTextInput.clear();
    }

    private boolean canUseJavaDialog(Player player) {
        if (!dialogApiPresent) {
            return false;
        }
        int clientProtocol = resolveClientProtocol(player);
        if (clientProtocol > 0) {
            return clientProtocol >= PROTOCOL_1_21_6;
        }
        return true;
    }

    private int resolveClientProtocol(Player player) {
        if (Bukkit.getPluginManager().isPluginEnabled("ViaVersion")) {
            try {
                Class<?> viaClass = Class.forName("com.viaversion.viaversion.api.Via");
                Method getApi = viaClass.getMethod("getAPI");
                Object api = getApi.invoke(null);
                Method getPlayerVersion = api.getClass().getMethod("getPlayerVersion", UUID.class);
                Object result = getPlayerVersion.invoke(api, player.getUniqueId());
                if (result instanceof Integer version && version > 0) {
                    return version;
                }
            } catch (Throwable ignored) {
            }
        }
        try {
            Method method = player.getClass().getMethod("getProtocolVersion");
            Object result = method.invoke(player);
            if (result instanceof Integer version && version > 0) {
                return version;
            }
        } catch (Throwable ignored) {
        }
        return -1;
    }

    private boolean hasClass(String className) {
        try {
            Class.forName(className);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }
}
