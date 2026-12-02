package id.advancedplaytime.input;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.List;
import java.util.function.Consumer;

public final class JavaDialogInput {

    private JavaDialogInput() {
    }

    public static void open(
            AdvancedPlaytimePlugin plugin,
            Player player,
            String title,
            String label,
            String initialValue,
            String placeholder,
            Consumer<String> onSubmit,
            Runnable onCancel
    ) {
        Component titleComp = plugin.getMessageManager().parse("<aqua><bold>" + (title == null ? "Editor" : title) + "</bold>");
        Component labelComp = plugin.getMessageManager().parse("<white>" + (label == null ? "Value" : label));
        Component bodyComp = plugin.getMessageManager().parse(
                placeholder == null || placeholder.isBlank()
                        ? "<gray>Enter the new value below and click Confirm."
                        : "<gray>" + placeholder
        );
        Component confirmComp = plugin.getMessageManager().parse("<green><bold>Confirm</bold>");
        Component cancelComp = plugin.getMessageManager().parse("<red><bold>Cancel</bold>");

        String safeInitial = initialValue == null ? "" : initialValue;
        ClickCallback.Options options = ClickCallback.Options.builder()
                .uses(1)
                .lifetime(Duration.ofMinutes(5))
                .build();

        Dialog dialog = Dialog.create(factory -> factory.empty()
                .base(DialogBase.builder(titleComp)
                        .canCloseWithEscape(true)
                        .afterAction(DialogBase.DialogAfterAction.CLOSE)
                        .body(List.of(DialogBody.plainMessage(bodyComp, 260)))
                        .inputs(List.of(
                                DialogInput.text("value", labelComp)
                                        .width(260)
                                        .maxLength(256)
                                        .initial(safeInitial)
                                        .build()
                        ))
                        .build())
                .type(DialogType.confirmation(
                        ActionButton.create(
                                confirmComp,
                                null,
                                120,
                                DialogAction.customClick((view, audience) -> {
                                    String raw = view.getText("value");
                                    String cleaned = raw == null ? "" : raw.trim();
                                    plugin.getScheduler().runForPlayer(player, () -> onSubmit.accept(cleaned));
                                }, options)
                        ),
                        ActionButton.create(
                                cancelComp,
                                null,
                                120,
                                DialogAction.customClick((view, audience) -> {
                                    if (onCancel != null) {
                                        plugin.getScheduler().runForPlayer(player, onCancel);
                                    }
                                }, options)
                        )
                ))
        );

        player.closeInventory();
        player.showDialog(dialog);
    }
}
