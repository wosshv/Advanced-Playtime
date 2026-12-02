package id.advancedplaytime.model;

import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;

public class RewardMilestone {

    private final String id;
    private long requiredSeconds;
    private boolean repeatable;
    private String permission;
    private String displayName;
    private Material icon;
    private List<String> lore;
    private List<String> commands;
    private List<String> items;
    private String broadcast;

    public RewardMilestone(
            String id,
            long requiredSeconds,
            boolean repeatable,
            String permission,
            String displayName,
            Material icon,
            List<String> lore,
            List<String> commands,
            List<String> items,
            String broadcast
    ) {
        this.id = id;
        this.requiredSeconds = Math.max(1L, requiredSeconds);
        this.repeatable = repeatable;
        this.permission = permission == null ? "" : permission;
        this.displayName = displayName == null || displayName.isBlank() ? id : displayName;
        this.icon = icon == null ? Material.CHEST : icon;
        this.lore = lore == null ? new ArrayList<>() : new ArrayList<>(lore);
        this.commands = commands == null ? new ArrayList<>() : new ArrayList<>(commands);
        this.items = items == null ? new ArrayList<>() : new ArrayList<>(items);
        this.broadcast = broadcast == null ? "" : broadcast;
    }

    public String getId() {
        return id;
    }

    public long getRequiredSeconds() {
        return requiredSeconds;
    }

    public void setRequiredSeconds(long requiredSeconds) {
        this.requiredSeconds = Math.max(1L, requiredSeconds);
    }

    public boolean isRepeatable() {
        return repeatable;
    }

    public void setRepeatable(boolean repeatable) {
        this.repeatable = repeatable;
    }

    public String getPermission() {
        return permission;
    }

    public void setPermission(String permission) {
        this.permission = permission == null ? "" : permission;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName == null || displayName.isBlank() ? id : displayName;
    }

    public Material getIcon() {
        return icon;
    }

    public void setIcon(Material icon) {
        this.icon = icon == null ? Material.CHEST : icon;
    }

    public List<String> getLore() {
        return lore;
    }

    public void setLore(List<String> lore) {
        this.lore = lore == null ? new ArrayList<>() : new ArrayList<>(lore);
    }

    public List<String> getCommands() {
        return commands;
    }

    public void setCommands(List<String> commands) {
        this.commands = commands == null ? new ArrayList<>() : new ArrayList<>(commands);
    }

    public List<String> getItems() {
        return items;
    }

    public void setItems(List<String> items) {
        this.items = items == null ? new ArrayList<>() : new ArrayList<>(items);
    }

    public String getBroadcast() {
        return broadcast;
    }

    public void setBroadcast(String broadcast) {
        this.broadcast = broadcast == null ? "" : broadcast;
    }
}
