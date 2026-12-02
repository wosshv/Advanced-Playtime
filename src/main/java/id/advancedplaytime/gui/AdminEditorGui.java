package id.advancedplaytime.gui;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import id.advancedplaytime.config.ConfigManager;
import id.advancedplaytime.config.MessageManager;
import id.advancedplaytime.model.RewardMilestone;
import id.advancedplaytime.util.ItemBuilder;
import id.advancedplaytime.util.SoundUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class AdminEditorGui {

    private static final List<Integer> EDITOR_SLOTS = List.of(
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34
    );

    private final AdvancedPlaytimePlugin plugin;

    public AdminEditorGui(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        open(player, 1);
    }

    public void open(Player player, int requestedPage) {
        ConfigManager cfgMgr = plugin.getConfigManager();
        MessageManager msg = plugin.getMessageManager();
        FileConfiguration gui = cfgMgr.getGuiConfig();

        List<RewardMilestone> milestones = plugin.getRewardManager().getMilestoneList();
        int perPage = EDITOR_SLOTS.size();
        int maxPage = Math.max(1, (int) Math.ceil((double) milestones.size() / perPage));
        int page = Math.max(1, Math.min(maxPage, requestedPage));

        int rows = Math.max(3, Math.min(6, gui.getInt("editor-menu.rows", 6)));
        Component title = msg.parse(
                gui.getString("editor-menu.title", "<dark_gray><bold>Reward Editor</bold> <dark_gray>| <gray>Page {page}/{max_page}"),
                Map.of("page", String.valueOf(page), "max_page", String.valueOf(maxPage))
        );

        GuiHolder holder = new GuiHolder();
        Inventory inv = Bukkit.createInventory(holder, rows * 9, title);
        holder.setInventory(inv);

        render(player, holder, inv, page, maxPage);
        player.openInventory(inv);
        plugin.getGuiListener().trackViewer(player);
    }

    private void render(Player player, GuiHolder holder, Inventory inv, int page, int maxPage) {
        ConfigManager cfgMgr = plugin.getConfigManager();
        MessageManager msg = plugin.getMessageManager();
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

        List<RewardMilestone> milestones = plugin.getRewardManager().getMilestoneList();
        int start = (page - 1) * EDITOR_SLOTS.size();

        for (int i = 0; i < EDITOR_SLOTS.size(); i++) {
            int idx = start + i;
            if (idx >= milestones.size()) {
                break;
            }
            int slot = EDITOR_SLOTS.get(i);
            RewardMilestone m = milestones.get(idx);

            List<Component> lore = new ArrayList<>();
            lore.add(msg.parse("<gray>ID: <white>" + m.getId()));
            lore.add(msg.parse("<gray>Required: <aqua>" + msg.formatTime(m.getRequiredSeconds())));
            lore.add(msg.parse("<gray>Mode: " + (m.isRepeatable() ? "<yellow>Repeatable" : "<green>One-Time")));
            lore.add(msg.parse("<gray>Permission: <white>" + (m.getPermission().isBlank() ? "None" : m.getPermission())));
            lore.add(msg.parse("<gray>Items: <white>" + m.getItems().size() + " <dark_gray>| <gray>Actions: <white>" + m.getCommands().size()));
            lore.add(Component.empty());
            lore.add(msg.parse("<green>Left-Click <dark_gray>» <gray>Edit reward settings"));
            lore.add(msg.parse("<red>Shift + Right-Click <dark_gray>» <gray>Delete reward"));

            ItemStack item = new ItemBuilder(m.getIcon())
                    .name(msg.parse(m.getDisplayName()))
                    .lore(lore)
                    .glint(m.isRepeatable())
                    .hideAttributes()
                    .build();
            inv.setItem(slot, item);

            holder.setAction(slot, event -> {
                playClick(player);
                if (event.getClick() == ClickType.SHIFT_RIGHT) {
                    plugin.getRewardManager().deleteMilestone(m.getId());
                    msg.send(player, "admin.editor-deleted", Map.of("id", m.getId()));
                    open(player, page);
                    return;
                }
                plugin.getRewardDetailEditorGui().open(player, m);
            });
        }

        int prevSlot = clampSlot(gui.getInt("editor-menu.previous-page-slot", 45), inv.getSize());
        int createSlot = clampSlot(gui.getInt("editor-menu.create-slot", 48), inv.getSize());
        int reloadSlot = clampSlot(gui.getInt("editor-menu.reload-slot", 50), inv.getSize());
        int closeSlot = clampSlot(gui.getInt("editor-menu.close-slot", 52), inv.getSize());
        int nextSlot = clampSlot(gui.getInt("editor-menu.next-page-slot", 53), inv.getSize());

        if (page > 1) {
            inv.setItem(prevSlot, new ItemBuilder(Material.ARROW).name(msg.get("gui.prev-page")).hideAttributes().build());
            holder.setAction(prevSlot, event -> {
                playClick(player);
                open(player, page - 1);
            });
        }

        ItemStack createItem = new ItemBuilder(Material.ANVIL)
                .name(msg.parse("<green><bold>+ Create New Reward</bold>"))
                .lore(List.of(
                        msg.parse("<gray>Add a new playtime reward."),
                        Component.empty(),
                        msg.parse("<green>Left-Click <dark_gray>» <gray>Enter custom ID"),
                        msg.parse("<aqua>Right-Click <dark_gray>» <gray>Quick-create default reward")
                ))
                .hideAttributes()
                .build();
        inv.setItem(createSlot, createItem);
        holder.setAction(createSlot, event -> {
            playClick(player);
            if (event.getClick().isRightClick()) {
                RewardMilestone created = plugin.getRewardManager().createDefaultMilestone();
                if (created != null) {
                    msg.send(player, "admin.editor-created", Map.of("id", created.getId()));
                    plugin.getRewardDetailEditorGui().open(player, created);
                }
                return;
            }
            plugin.getTextInputManager().open(
                    player,
                    "Create New Reward",
                    "Reward ID",
                    "reward_" + (plugin.getRewardManager().getMilestones().size() + 1),
                    "Letters, numbers, and underscores only",
                    input -> {
                        String id = input.trim().toLowerCase().replaceAll("[^a-z0-9_]", "_");
                        if (id.isBlank() || plugin.getRewardManager().exists(id)) {
                            msg.send(player, "admin.editor-id-exists", Map.of("id", id));
                            open(player, page);
                            return;
                        }
                        RewardMilestone created = plugin.getRewardManager().createMilestone(id);
                        if (created != null) {
                            msg.send(player, "admin.editor-created", Map.of("id", created.getId()));
                            plugin.getRewardDetailEditorGui().open(player, created);
                        } else {
                            open(player, page);
                        }
                    },
                    () -> open(player, page)
            );
        });

        ItemStack reloadItem = new ItemBuilder(Material.COMPARATOR)
                .name(msg.parse("<aqua><bold>Reload Configuration</bold>"))
                .lore(List.of(
                        msg.parse("<gray>Reload config, rewards, GUI, and lang files.")
                ))
                .hideAttributes()
                .build();
        inv.setItem(reloadSlot, reloadItem);
        holder.setAction(reloadSlot, event -> {
            playClick(player);
            plugin.reloadAll();
            msg.send(player, "general.reloaded");
            open(player, 1);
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
