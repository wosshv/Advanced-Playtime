package id.advancedplaytime.gui;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class GuiListener implements Listener {

    private final AdvancedPlaytimePlugin plugin;
    private final Set<UUID> openViewers;

    public GuiListener(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
        this.openViewers = ConcurrentHashMap.newKeySet();
    }

    public void trackViewer(Player player) {
        openViewers.add(player.getUniqueId());
    }

    public void tickLiveRefresh() {
        for (UUID uuid : openViewers) {
            Player player = Bukkit.getPlayer(uuid);
            if (player == null || !player.isOnline()) {
                openViewers.remove(uuid);
                continue;
            }
            plugin.getScheduler().runForPlayer(player, () -> {
                Inventory top = player.getOpenInventory().getTopInventory();
                if (top.getHolder() instanceof GuiHolder holder) {
                    holder.refresh();
                } else {
                    openViewers.remove(uuid);
                }
            });
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof GuiHolder holder)) {
            return;
        }
        int rawSlot = event.getRawSlot();
        if (holder.isAllowBottomInventory()) {
            if (rawSlot >= top.getSize()) {
                if (event.isShiftClick()) {
                    event.setCancelled(true);
                }
                return;
            }
            if (rawSlot >= 0 && holder.isEditableSlot(rawSlot)) {
                return;
            }
            event.setCancelled(true);
            if (rawSlot >= 0 && rawSlot < top.getSize()) {
                holder.handleClick(event);
            }
            return;
        }
        event.setCancelled(true);
        if (rawSlot >= 0 && rawSlot < top.getSize()) {
            holder.handleClick(event);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrag(InventoryDragEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof GuiHolder holder)) {
            return;
        }
        if (!holder.isAllowBottomInventory()) {
            event.setCancelled(true);
            return;
        }
        for (int rawSlot : event.getRawSlots()) {
            if (rawSlot < top.getSize() && !holder.isEditableSlot(rawSlot)) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof GuiHolder holder) {
            openViewers.remove(event.getPlayer().getUniqueId());
            holder.handleClose();
        }
    }
}
