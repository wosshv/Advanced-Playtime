package id.advancedplaytime.gui;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import id.advancedplaytime.config.ConfigManager;
import id.advancedplaytime.config.MessageManager;
import id.advancedplaytime.manager.RewardManager;
import id.advancedplaytime.model.PlayerPlaytime;
import id.advancedplaytime.model.RewardMilestone;
import id.advancedplaytime.util.ItemBuilder;
import id.advancedplaytime.util.SoundUtil;
import id.advancedplaytime.util.TimeFormatter;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RewardsGui {

    private static final List<Integer> DEFAULT_SLOTS = List.of(
            10, 11, 12, 13, 14, 15, 16,
            25, 24, 23, 22, 21, 20, 19,
            28, 29, 30, 31, 32, 33, 34
    );

    private final AdvancedPlaytimePlugin plugin;

    public RewardsGui(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player player, int requestedPage) {
        ConfigManager cfgMgr = plugin.getConfigManager();
        MessageManager msg = plugin.getMessageManager();
        FileConfiguration gui = cfgMgr.getGuiConfig();

        List<RewardMilestone> milestones = plugin.getRewardManager().getMilestoneList();
        List<Integer> slots = cfgMgr.getIntList(gui, "rewards-menu.reward-slots", DEFAULT_SLOTS);
        int perPage = Math.max(1, slots.size());
        int maxPage = Math.max(1, (int) Math.ceil((double) milestones.size() / perPage));
        int page = Math.max(1, Math.min(maxPage, requestedPage));

        int rows = Math.max(3, Math.min(6, gui.getInt("rewards-menu.rows", 6)));
        Component title = msg.parse(
                gui.getString("rewards-menu.title", "<dark_gray><bold>Playtime Rewards</bold>"),
                Map.of("page", String.valueOf(page), "max_page", String.valueOf(maxPage))
        );

        GuiHolder holder = new GuiHolder();
        Inventory inv = Bukkit.createInventory(holder, rows * 9, title);
        holder.setInventory(inv);
        holder.setRefreshAction(() -> render(player, holder, inv, page, maxPage, slots));

        render(player, holder, inv, page, maxPage, slots);
        player.openInventory(inv);
        plugin.getGuiListener().trackViewer(player);
    }

    private void render(Player player, GuiHolder holder, Inventory inv, int page, int maxPage, List<Integer> slots) {
        ConfigManager cfgMgr = plugin.getConfigManager();
        MessageManager msg = plugin.getMessageManager();
        RewardManager rewardManager = plugin.getRewardManager();
        FileConfiguration gui = cfgMgr.getGuiConfig();

        holder.clearActions();
        if (gui.getBoolean("filler.enabled", true)) {
            Material fillerMat = cfgMgr.parseMaterial(gui.getString("filler.material", "GRAY_STAINED_GLASS_PANE"), Material.GRAY_STAINED_GLASS_PANE);
            ItemStack filler = new ItemBuilder(fillerMat)
                    .name(msg.parse(gui.getString("filler.name", " ")))
                    .hideAttributes()
                    .build();
            for (int i = 0; i < inv.getSize(); i++) {
                inv.setItem(i, filler);
            }
        } else {
            inv.clear();
        }

        PlayerPlaytime data = plugin.getPlaytimeManager().getOnlineData(player.getUniqueId());
        if (data == null) {
            return;
        }

        List<RewardMilestone> milestones = rewardManager.getMilestoneList();
        int startIndex = (page - 1) * slots.size();
        Material lockedMat = cfgMgr.parseMaterial(gui.getString("rewards-menu.status-icons.locked-material", "RED_STAINED_GLASS_PANE"), Material.RED_STAINED_GLASS_PANE);
        Material claimedMat = cfgMgr.parseMaterial(gui.getString("rewards-menu.status-icons.claimed-material", "LIME_STAINED_GLASS_PANE"), Material.LIME_STAINED_GLASS_PANE);
        boolean glintClaimable = gui.getBoolean("rewards-menu.status-icons.glint-when-claimable", true);

        for (int i = 0; i < slots.size(); i++) {
            int idx = startIndex + i;
            if (idx >= milestones.size()) {
                break;
            }
            int slot = slots.get(i);
            if (slot < 0 || slot >= inv.getSize()) {
                continue;
            }
            RewardMilestone milestone = milestones.get(idx);
            RewardManager.RewardStatus status = rewardManager.getStatus(data, milestone);
            double progress = rewardManager.getProgress(data, milestone);
            long remaining = rewardManager.getRemainingSeconds(data, milestone);
            int percent = (int) Math.round(progress * 100.0);

            String progressBar = TimeFormatter.buildProgressBar(
                    progress,
                    cfgMgr.getProgressBarLength(),
                    cfgMgr.getProgressBarFilledSymbol(),
                    cfgMgr.getProgressBarEmptySymbol(),
                    cfgMgr.getProgressBarFilledColor(),
                    cfgMgr.getProgressBarEmptyColor()
            );

            List<Component> lore = new ArrayList<>(msg.parseLines(milestone.getLore(), Map.of()));
            lore.add(Component.empty());
            lore.add(msg.get("reward.target-label", Map.of("time", msg.formatTime(milestone.getRequiredSeconds()))));
            lore.add(msg.get("reward.progress-label", Map.of("bar", progressBar, "percent", String.valueOf(percent))));
            if (status == RewardManager.RewardStatus.LOCKED) {
                lore.add(msg.get("reward.remaining-label", Map.of("time", msg.formatTime(remaining))));
                lore.add(Component.empty());
                lore.add(msg.get("reward.status-locked"));
            } else if (status == RewardManager.RewardStatus.CLAIMABLE) {
                if (milestone.isRepeatable()) {
                    int available = rewardManager.getAvailableClaims(data, milestone);
                    lore.add(msg.get("reward.available-label", Map.of("count", String.valueOf(available))));
                }
                lore.add(Component.empty());
                lore.add(msg.get("reward.status-claimable"));
            } else {
                lore.add(Component.empty());
                lore.add(msg.get("reward.status-claimed"));
            }

            Material displayMaterial = switch (status) {
                case CLAIMABLE -> milestone.getIcon();
                case CLAIMED -> claimedMat;
                case LOCKED -> lockedMat;
            };

            ItemStack item = new ItemBuilder(displayMaterial)
                    .name(msg.parse(milestone.getDisplayName()))
                    .lore(lore)
                    .glint(status == RewardManager.RewardStatus.CLAIMABLE && glintClaimable)
                    .hideAttributes()
                    .build();

            inv.setItem(slot, item);
            holder.setAction(slot, event -> {
                rewardManager.claim(player, milestone, true);
                render(player, holder, inv, page, maxPage, slots);
            });
        }

        int claimableCount = rewardManager.countClaimable(player, data);
        String rank = plugin.getLeaderboardManager().getRankFormatted(player.getUniqueId());
        String afkStatus = plugin.getAfkManager().isAfk(player.getUniqueId())
                ? msg.getRaw("afk.status-yes")
                : msg.getRaw("afk.status-no");

        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("player", player.getName());
        placeholders.put("total", msg.formatTime(data.getTotalSeconds()));
        placeholders.put("session", msg.formatTime(data.getSessionSeconds()));
        placeholders.put("daily", msg.formatTime(data.getDailySeconds()));
        placeholders.put("weekly", msg.formatTime(data.getWeeklySeconds()));
        placeholders.put("rank", rank);
        placeholders.put("afk_status", afkStatus);
        placeholders.put("claimable", String.valueOf(claimableCount));

        int prevSlot = clampSlot(gui.getInt("rewards-menu.previous-page-slot", 45), inv.getSize());
        int profileSlot = clampSlot(gui.getInt("rewards-menu.profile-slot", 46), inv.getSize());
        int claimAllSlot = clampSlot(gui.getInt("rewards-menu.claim-all-slot", 48), inv.getSize());
        int leaderboardSlot = clampSlot(gui.getInt("rewards-menu.leaderboard-slot", 50), inv.getSize());
        int closeSlot = clampSlot(gui.getInt("rewards-menu.close-slot", 52), inv.getSize());
        int nextSlot = clampSlot(gui.getInt("rewards-menu.next-page-slot", 53), inv.getSize());

        if (page > 1) {
            inv.setItem(prevSlot, new ItemBuilder(Material.ARROW).name(msg.get("gui.prev-page")).hideAttributes().build());
            holder.setAction(prevSlot, event -> {
                playClick(player);
                open(player, page - 1);
            });
        }

        ItemStack profileItem = new ItemBuilder(Material.PLAYER_HEAD)
                .skullOwner(player.getUniqueId())
                .name(msg.get("gui.profile-name", placeholders))
                .lore(msg.getList("gui.profile-lore", placeholders))
                .hideAttributes()
                .build();
        inv.setItem(profileSlot, profileItem);
        holder.setAction(profileSlot, event -> {
            playClick(player);
            player.closeInventory();
            msg.sendList(player, "playtime.check-self", placeholders);
        });

        ItemStack claimAllItem = new ItemBuilder(claimableCount > 0 ? Material.EMERALD : Material.GRAY_DYE)
                .name(msg.get("gui.claim-all-name"))
                .lore(msg.getList("gui.claim-all-lore", placeholders))
                .glint(claimableCount > 0)
                .hideAttributes()
                .build();
        inv.setItem(claimAllSlot, claimAllItem);
        holder.setAction(claimAllSlot, event -> {
            int count = rewardManager.claimAll(player);
            if (count > 0) {
                msg.send(player, "reward.claimed-all", Map.of("count", String.valueOf(count)));
            } else {
                msg.send(player, "reward.none-claimable");
            }
            render(player, holder, inv, page, maxPage, slots);
        });

        ItemStack leaderboardItem = new ItemBuilder(Material.GOLDEN_HELMET)
                .name(msg.get("gui.leaderboard-button-name", placeholders))
                .lore(msg.getList("gui.leaderboard-button-lore", placeholders))
                .hideAttributes()
                .build();
        inv.setItem(leaderboardSlot, leaderboardItem);
        holder.setAction(leaderboardSlot, event -> {
            playClick(player);
            plugin.getLeaderboardGui().open(player, 1);
        });

        inv.setItem(closeSlot, new ItemBuilder(Material.BARRIER).name(msg.get("gui.close-button")).hideAttributes().build());
        holder.setAction(closeSlot, event -> {
            playClick(player);
            player.closeInventory();
        });

        if (page < maxPage) {
            inv.setItem(nextSlot, new ItemBuilder(Material.ARROW).name(msg.get("gui.next-page")).hideAttributes().build());
            holder.setAction(nextSlot, event -> {
                playClick(player);
                open(player, page + 1);
            });
        }
    }

    private int clampSlot(int slot, int size) {
        return Math.max(0, Math.min(size - 1, slot));
    }

    private void playClick(Player player) {
        SoundUtil.play(
                player,
                plugin.getConfigManager().isSoundsEnabled(),
                plugin.getConfigManager().getSoundKey("click"),
                0.7f,
                1.0f
        );
    }
}
