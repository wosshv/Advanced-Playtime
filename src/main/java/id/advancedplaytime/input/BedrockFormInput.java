package id.advancedplaytime.input;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import org.bukkit.entity.Player;
import org.geysermc.cumulus.form.CustomForm;
import org.geysermc.floodgate.api.FloodgateApi;

import java.util.UUID;
import java.util.function.Consumer;

public final class BedrockFormInput {

    private BedrockFormInput() {
    }

    public static boolean isBedrockPlayer(UUID uuid) {
        try {
            return FloodgateApi.getInstance().isFloodgatePlayer(uuid);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean open(
            AdvancedPlaytimePlugin plugin,
            Player player,
            String title,
            String label,
            String initialValue,
            String placeholder,
            Consumer<String> onSubmit,
            Runnable onCancel
    ) {
        UUID uuid = player.getUniqueId();
        if (!isBedrockPlayer(uuid)) {
            return false;
        }
        String safeTitle = title == null || title.isBlank() ? "Input" : title;
        String safeLabel = label == null || label.isBlank() ? "Value" : label;
        String safePlaceholder = placeholder == null ? "" : placeholder;
        String safeInitial = initialValue == null ? "" : initialValue;

        CustomForm form = CustomForm.builder()
                .title(safeTitle)
                .input(safeLabel, safePlaceholder, safeInitial)
                .validResultHandler(response -> {
                    String value = response.asInput(0);
                    String cleaned = value == null ? "" : value.trim();
                    plugin.getScheduler().runForPlayer(player, () -> onSubmit.accept(cleaned));
                })
                .closedOrInvalidResultHandler(() -> {
                    if (onCancel != null) {
                        plugin.getScheduler().runForPlayer(player, onCancel);
                    }
                })
                .build();

        player.closeInventory();
        return FloodgateApi.getInstance().sendForm(uuid, form);
    }
}
