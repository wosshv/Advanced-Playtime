package id.advancedplaytime.gui;

import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

public class GuiHolder implements InventoryHolder {

    private Inventory inventory;
    private final Map<Integer, Consumer<InventoryClickEvent>> actions;
    private final Set<Integer> editableSlots;
    private boolean allowBottomInventory;
    private Runnable refreshAction;
    private Consumer<Inventory> closeAction;

    public GuiHolder() {
        this.actions = new HashMap<>();
        this.editableSlots = new HashSet<>();
        this.allowBottomInventory = false;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    public void clearActions() {
        actions.clear();
    }

    public void setAction(int slot, Consumer<InventoryClickEvent> action) {
        actions.put(slot, action);
    }

    public void handleClick(InventoryClickEvent event) {
        Consumer<InventoryClickEvent> action = actions.get(event.getRawSlot());
        if (action != null) {
            action.accept(event);
        }
    }

    public void setEditableRange(int startInclusive, int endExclusive) {
        editableSlots.clear();
        for (int i = startInclusive; i < endExclusive; i++) {
            editableSlots.add(i);
        }
    }

    public boolean isEditableSlot(int rawSlot) {
        return editableSlots.contains(rawSlot);
    }

    public boolean isAllowBottomInventory() {
        return allowBottomInventory;
    }

    public void setAllowBottomInventory(boolean allowBottomInventory) {
        this.allowBottomInventory = allowBottomInventory;
    }

    public void setRefreshAction(Runnable refreshAction) {
        this.refreshAction = refreshAction;
    }

    public void refresh() {
        if (refreshAction != null) {
            refreshAction.run();
        }
    }

    public void setCloseAction(Consumer<Inventory> closeAction) {
        this.closeAction = closeAction;
    }

    public void handleClose() {
        if (closeAction != null && inventory != null) {
            closeAction.accept(inventory);
        }
    }
}
