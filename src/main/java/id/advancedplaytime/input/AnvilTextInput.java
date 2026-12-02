package id.advancedplaytime.input;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import id.advancedplaytime.util.ItemBuilder;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MenuType;
import org.bukkit.inventory.view.AnvilView;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public class AnvilTextInput implements Listener {

    private record AnvilSession(
            AnvilView view,
            String initialValue,
            Consumer<String> onSubmit,
            Runnable onCancel
    ) {
    }

    private final AdvancedPlaytimePlugin plugin;
    private final Map<UUID, AnvilSession> activeSessions;

    public AnvilTextInput(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
        this.activeSessions = new ConcurrentHashMap<>();
    }

    public void open(
            Player player,
            String title,
            String initialValue,
            String placeholder,
            Consumer<String> onSubmit,
            Runnable onCancel
    ) {
        String safeTitle = title == null || title.isBlank() ? "Enter Value" : title;
        String safeInitial = initialValue == null || initialValue.isBlank() ? " " : initialValue;

        AnvilView view = MenuType.ANVIL.builder()
                .title(plugin.getMessageManager().parse("<dark_gray>" + safeTitle))
                .build(player);

        ItemStack paper = new ItemBuilder(Material.PAPER)
                .name(Component.text(safeInitial))
                .lore(placeholder == null || placeholder.isBlank()
                        ? List.of(plugin.getMessageManager().parse("<gray>Rename this item and click the output."))
                        : List.of(plugin.getMessageManager().parse("<gray>" + placeholder)))
                .hideAttributes()
                .build();

        view.setRepairCost(0);
        view.getTopInventory().setItem(0, paper);

        activeSessions.put(player.getUniqueId(), new AnvilSession(view, initialValue == null ? "" : initialValue, onSubmit, onCancel));
        player.openInventory(view);
    }

    public void clear() {
        activeSessions.clear();
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPrepareAnvil(PrepareAnvilEvent event) {
        if (!(event.getView().getPlayer() instanceof Player player)) {
            return;
        }
        AnvilSession session = activeSessions.get(player.getUniqueId());
        if (session == null || event.getView() != session.view()) {
            return;
        }
        AnvilView anvilView = session.view();
        anvilView.setRepairCost(0);
        String typed = anvilView.getRenameText();
        String preview = typed == null || typed.isBlank() ? " " : typed.trim();
        ItemStack confirmItem = new ItemBuilder(Material.LIME_DYE)
                .name(Component.text(preview))
                .lore(List.of(plugin.getMessageManager().parse("<green>Click to confirm")))
                .hideAttributes()
                .build();
        event.setResult(confirmItem);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        AnvilSession session = activeSessions.get(player.getUniqueId());
        if (session == null || event.getView() != session.view()) {
            return;
        }
        event.setCancelled(true);
        if (event.getRawSlot() != 2) {
            return;
        }
        activeSessions.remove(player.getUniqueId());
        String raw = session.view().getRenameText();
        String result = raw == null ? session.initialValue() : raw.trim();
        session.view().getTopInventory().setItem(0, null);
        session.view().getTopInventory().setItem(1, null);
        session.view().getTopInventory().setItem(2, null);
        player.closeInventory();
        plugin.getScheduler().runForPlayerDelayed(player, () -> session.onSubmit().accept(result), 1L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }
        AnvilSession session = activeSessions.get(player.getUniqueId());
        if (session == null || event.getView() != session.view()) {
            return;
        }
        activeSessions.remove(player.getUniqueId());
        session.view().getTopInventory().setItem(0, null);
        session.view().getTopInventory().setItem(1, null);
        session.view().getTopInventory().setItem(2, null);
        if (session.onCancel() != null) {
            plugin.getScheduler().runForPlayerDelayed(player, session.onCancel(), 1L);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        activeSessions.remove(event.getPlayer().getUniqueId());
    }
}
