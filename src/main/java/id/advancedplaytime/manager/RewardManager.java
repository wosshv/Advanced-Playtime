package id.advancedplaytime.manager;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import id.advancedplaytime.api.event.PlaytimeMilestoneUnlockEvent;
import id.advancedplaytime.api.event.PlaytimeRewardClaimEvent;
import id.advancedplaytime.model.PlayerPlaytime;
import id.advancedplaytime.model.RewardMilestone;
import id.advancedplaytime.util.SoundUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class RewardManager {

    public enum RewardStatus {
        LOCKED,
        CLAIMABLE,
        CLAIMED
    }

    private final AdvancedPlaytimePlugin plugin;
    private final Map<String, RewardMilestone> milestones;

    public RewardManager(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
        this.milestones = new LinkedHashMap<>();
    }

    public void load() {
        milestones.clear();
        FileConfiguration cfg = plugin.getConfigManager().getRewardsConfig();
        ConfigurationSection section = cfg.getConfigurationSection("rewards");
        if (section == null) {
            return;
        }
        for (String id : section.getKeys(false)) {
            ConfigurationSection sub = section.getConfigurationSection(id);
            if (sub == null) {
                continue;
            }
            long requiredSeconds = Math.max(1L, sub.getLong("required-seconds", 600L));
            boolean repeatable = sub.getBoolean("repeatable", false);
            String permission = sub.getString("permission", "");
            String displayName = sub.getString("display-name", id);
            Material icon = plugin.getConfigManager().parseMaterial(sub.getString("icon", "CHEST"), Material.CHEST);
            List<String> lore = sub.getStringList("lore");
            List<String> commands = sub.getStringList("commands");
            List<String> items = sub.getStringList("items");
            String broadcast = sub.getString("broadcast", "");
            milestones.put(id, new RewardMilestone(
                    id,
                    requiredSeconds,
                    repeatable,
                    permission,
                    displayName,
                    icon,
                    lore,
                    commands,
                    items,
                    broadcast
            ));
        }
    }

    public void saveToConfig() {
        FileConfiguration cfg = plugin.getConfigManager().getRewardsConfig();
        cfg.set("rewards", null);
        for (RewardMilestone m : milestones.values()) {
            String path = "rewards." + m.getId() + ".";
            cfg.set(path + "required-seconds", m.getRequiredSeconds());
            cfg.set(path + "repeatable", m.isRepeatable());
            cfg.set(path + "permission", m.getPermission());
            cfg.set(path + "display-name", m.getDisplayName());
            cfg.set(path + "icon", m.getIcon().name());
            cfg.set(path + "lore", m.getLore());
            cfg.set(path + "commands", m.getCommands());
            cfg.set(path + "items", m.getItems());
            cfg.set(path + "broadcast", m.getBroadcast());
        }
        plugin.getConfigManager().saveRewardsConfig();
    }

    public Collection<RewardMilestone> getMilestones() {
        return Collections.unmodifiableCollection(milestones.values());
    }

    public List<RewardMilestone> getMilestoneList() {
        return new ArrayList<>(milestones.values());
    }

    public RewardMilestone getMilestone(String id) {
        return milestones.get(id);
    }

    public boolean exists(String id) {
        return milestones.containsKey(id);
    }

    public RewardMilestone createMilestone(String rawId) {
        String id = rawId.trim().toLowerCase().replaceAll("[^a-z0-9_]", "_");
        if (id.isBlank() || milestones.containsKey(id)) {
            return null;
        }
        int number = milestones.size() + 1;
        RewardMilestone milestone = new RewardMilestone(
                id,
                1800L,
                false,
                "",
                "<white><bold>Reward #" + number + "</bold>",
                Material.CHEST,
                List.of("<gray>Custom playtime reward."),
                List.of(),
                List.of("DIAMOND:1"),
                ""
        );
        milestones.put(id, milestone);
        saveToConfig();
        return milestone;
    }

    public RewardMilestone createDefaultMilestone() {
        int index = milestones.size() + 1;
        String id = "reward_" + index;
        while (milestones.containsKey(id)) {
            index++;
            id = "reward_" + index;
        }
        return createMilestone(id);
    }

    public boolean deleteMilestone(String id) {
        if (milestones.remove(id) != null) {
            saveToConfig();
            return true;
        }
        return false;
    }

    public RewardStatus getStatus(PlayerPlaytime data, RewardMilestone milestone) {
        int claimed = data.getClaimCount(milestone.getId());
        if (milestone.isRepeatable()) {
            long earned = data.getTotalSeconds() / milestone.getRequiredSeconds();
            return earned > claimed ? RewardStatus.CLAIMABLE : RewardStatus.LOCKED;
        }
        if (claimed > 0) {
            return RewardStatus.CLAIMED;
        }
        return data.getTotalSeconds() >= milestone.getRequiredSeconds() ? RewardStatus.CLAIMABLE : RewardStatus.LOCKED;
    }

    public int getAvailableClaims(PlayerPlaytime data, RewardMilestone milestone) {
        int claimed = data.getClaimCount(milestone.getId());
        if (milestone.isRepeatable()) {
            long earned = data.getTotalSeconds() / milestone.getRequiredSeconds();
            return (int) Math.max(0L, earned - claimed);
        }
        return claimed == 0 && data.getTotalSeconds() >= milestone.getRequiredSeconds() ? 1 : 0;
    }

    public long getRemainingSeconds(PlayerPlaytime data, RewardMilestone milestone) {
        if (milestone.isRepeatable()) {
            int claimed = data.getClaimCount(milestone.getId());
            long nextTarget = (claimed + 1L) * milestone.getRequiredSeconds();
            return Math.max(0L, nextTarget - data.getTotalSeconds());
        }
        return Math.max(0L, milestone.getRequiredSeconds() - data.getTotalSeconds());
    }

    public double getProgress(PlayerPlaytime data, RewardMilestone milestone) {
        if (milestone.isRepeatable()) {
            long target = (data.getClaimCount(milestone.getId()) + 1L) * milestone.getRequiredSeconds();
            long prev = data.getClaimCount(milestone.getId()) * milestone.getRequiredSeconds();
            long span = Math.max(1L, target - prev);
            return Math.max(0.0, Math.min(1.0, (double) (data.getTotalSeconds() - prev) / span));
        }
        return Math.max(0.0, Math.min(1.0, (double) data.getTotalSeconds() / milestone.getRequiredSeconds()));
    }

    public int countClaimable(Player player, PlayerPlaytime data) {
        int total = 0;
        for (RewardMilestone milestone : milestones.values()) {
            if (!milestone.getPermission().isBlank() && !player.hasPermission(milestone.getPermission())) {
                continue;
            }
            if (getStatus(data, milestone) == RewardStatus.CLAIMABLE) {
                total++;
            }
        }
        return total;
    }

    public RewardMilestone getNextMilestone(PlayerPlaytime data) {
        RewardMilestone best = null;
        long smallestRemaining = Long.MAX_VALUE;
        for (RewardMilestone milestone : milestones.values()) {
            if (getStatus(data, milestone) == RewardStatus.CLAIMED) {
                continue;
            }
            long rem = getRemainingSeconds(data, milestone);
            if (rem < smallestRemaining) {
                smallestRemaining = rem;
                best = milestone;
            }
        }
        return best;
    }

    public boolean claim(Player player, RewardMilestone milestone, boolean notifyFailure) {
        PlayerPlaytime data = plugin.getPlaytimeManager().getOnlineData(player.getUniqueId());
        if (data == null) {
            return false;
        }
        if (!milestone.getPermission().isBlank() && !player.hasPermission(milestone.getPermission())) {
            if (notifyFailure) {
                plugin.getMessageManager().send(player, "reward.no-reward-permission");
                playSound(player, "error");
            }
            return false;
        }
        RewardStatus status = getStatus(data, milestone);
        if (status == RewardStatus.CLAIMED) {
            if (notifyFailure) {
                plugin.getMessageManager().send(player, "reward.already-claimed");
                playSound(player, "error");
            }
            return false;
        }
        if (status == RewardStatus.LOCKED) {
            if (notifyFailure) {
                String rem = plugin.getMessageManager().formatTime(getRemainingSeconds(data, milestone));
                plugin.getMessageManager().send(player, "reward.locked", Map.of("remaining", rem));
                playSound(player, "error");
            }
            return false;
        }

        PlaytimeRewardClaimEvent event = new PlaytimeRewardClaimEvent(player, milestone);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return false;
        }

        data.incrementClaimCount(milestone.getId());
        data.clearNotified(milestone.getId());
        plugin.getPlaytimeManager().savePlayerAsync(data);

        grantRewards(player, milestone);
        plugin.getMessageManager().send(player, "reward.claimed", Map.of("reward", milestone.getDisplayName()));
        playSound(player, "claim");

        if (!milestone.getBroadcast().isBlank()) {
            String msg = plugin.getMessageManager().applyPlaceholders(
                    milestone.getBroadcast(),
                    Map.of("player", player.getName(), "reward", milestone.getDisplayName())
            );
            Bukkit.broadcast(plugin.getMessageManager().parse(msg));
        }
        return true;
    }

    public int claimAll(Player player) {
        PlayerPlaytime data = plugin.getPlaytimeManager().getOnlineData(player.getUniqueId());
        if (data == null) {
            return 0;
        }
        int claimedCount = 0;
        for (RewardMilestone milestone : milestones.values()) {
            while (getStatus(data, milestone) == RewardStatus.CLAIMABLE) {
                if (!milestone.getPermission().isBlank() && !player.hasPermission(milestone.getPermission())) {
                    break;
                }
                if (claim(player, milestone, false)) {
                    claimedCount++;
                } else {
                    break;
                }
                if (!milestone.isRepeatable()) {
                    break;
                }
            }
        }
        return claimedCount;
    }

    public void checkOnlinePlayers() {
        boolean autoClaim = plugin.getConfigManager().isAutoClaimEnabled();
        boolean notify = plugin.getConfigManager().isNotifyWhenClaimable();
        if (!autoClaim && !notify) {
            return;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            PlayerPlaytime data = plugin.getPlaytimeManager().getOnlineData(player.getUniqueId());
            if (data == null) {
                continue;
            }
            for (RewardMilestone milestone : milestones.values()) {
                if (!milestone.getPermission().isBlank() && !player.hasPermission(milestone.getPermission())) {
                    continue;
                }
                if (getStatus(data, milestone) != RewardStatus.CLAIMABLE) {
                    continue;
                }
                if (autoClaim) {
                    plugin.getScheduler().runForPlayer(player, () -> claim(player, milestone, false));
                } else if (notify && data.markNotified(milestone.getId())) {
                    plugin.getScheduler().runForPlayer(player, () -> {
                        Bukkit.getPluginManager().callEvent(new PlaytimeMilestoneUnlockEvent(player, milestone));
                        plugin.getMessageManager().send(player, "reward.unlocked-notify", Map.of("reward", milestone.getDisplayName()));
                        playSound(player, "unlock");
                    });
                }
            }
        }
    }

    public ItemStack parseItemSpec(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String[] parts = raw.trim().split(":");
        Material material = Material.matchMaterial(parts[0].trim().toUpperCase());
        if (material == null || material.isAir()) {
            return null;
        }
        int amount = 1;
        if (parts.length > 1) {
            try {
                amount = Math.max(1, Integer.parseInt(parts[1].trim()));
            } catch (NumberFormatException ignored) {
            }
        }
        return new ItemStack(material, amount);
    }

    private void grantRewards(Player player, RewardMilestone milestone) {
        plugin.getActionExecutor().executeAll(player, milestone, milestone.getCommands());

        if (!milestone.getItems().isEmpty()) {
            plugin.getScheduler().runForPlayer(player, () -> {
                for (String rawItem : milestone.getItems()) {
                    ItemStack stack = parseItemSpec(rawItem);
                    if (stack == null) {
                        continue;
                    }
                    Map<Integer, ItemStack> overflow = player.getInventory().addItem(stack);
                    for (ItemStack drop : overflow.values()) {
                        player.getWorld().dropItemNaturally(player.getLocation(), drop);
                    }
                }
            });
        }
    }

    private void playSound(Player player, String type) {
        SoundUtil.play(
                player,
                plugin.getConfigManager().isSoundsEnabled(),
                plugin.getConfigManager().getSoundKey(type),
                0.8f,
                1.0f
        );
    }
}
