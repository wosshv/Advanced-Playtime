package id.advancedplaytime.gui;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import id.advancedplaytime.config.ConfigManager;
import id.advancedplaytime.config.MessageManager;
import id.advancedplaytime.model.RewardMilestone;
import id.advancedplaytime.util.ItemBuilder;
import id.advancedplaytime.util.SoundUtil;
import id.advancedplaytime.util.TimeFormatter;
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

public class RewardDetailEditorGui {

    private final AdvancedPlaytimePlugin plugin;

    public RewardDetailEditorGui(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player player, RewardMilestone milestone) {
        ConfigManager cfgMgr = plugin.getConfigManager();
        MessageManager msg = plugin.getMessageManager();
        FileConfiguration gui = cfgMgr.getGuiConfig();

        Component title = msg.parse(
                gui.getString("editor-menu.detail-title", "<dark_gray><bold>Editing:</bold> <aqua>{id}"),
                Map.of("id", milestone.getId())
        );

        GuiHolder holder = new GuiHolder();
        Inventory inv = Bukkit.createInventory(holder, 54, title);
        holder.setInventory(inv);

        render(player, holder, inv, milestone);
        player.openInventory(inv);
        plugin.getGuiListener().trackViewer(player);
    }

    private void render(Player player, GuiHolder holder, Inventory inv, RewardMilestone m) {
        ConfigManager cfgMgr = plugin.getConfigManager();
        MessageManager msg = plugin.getMessageManager();
        FileConfiguration gui = cfgMgr.getGuiConfig();

        holder.clearActions();
        Material fillerMat = cfgMgr.parseMaterial(gui.getString("filler.material", "GRAY_STAINED_GLASS_PANE"), Material.GRAY_STAINED_GLASS_PANE);
        ItemStack filler = new ItemBuilder(fillerMat).name(msg.parse(" ")).hideAttributes().build();
        for (int i = 0; i < inv.getSize(); i++) {
            inv.setItem(i, filler);
        }

        List<Component> previewLore = new ArrayList<>(msg.parseLines(m.getLore(), Map.of()));
        previewLore.add(Component.empty());
        previewLore.add(msg.parse("<gray>ID: <white>" + m.getId()));
        previewLore.add(msg.parse("<gray>Required: <aqua>" + msg.formatTime(m.getRequiredSeconds())));
        previewLore.add(msg.parse("<yellow>[Live Preview]"));
        inv.setItem(4, new ItemBuilder(m.getIcon())
                .name(msg.parse(m.getDisplayName()))
                .lore(previewLore)
                .glint(true)
                .hideAttributes()
                .build());

        inv.setItem(11, new ItemBuilder(Material.NAME_TAG)
                .name(msg.parse("<aqua><bold>Display Name</bold>"))
                .lore(List.of(
                        msg.parse("<gray>Current: <reset>" + m.getDisplayName()),
                        Component.empty(),
                        msg.parse("<yellow>Click <dark_gray>» <gray>Edit display name")
                ))
                .hideAttributes()
                .build());
        holder.setAction(11, event -> {
            playClick(player);
            plugin.getTextInputManager().open(
                    player,
                    "Edit Display Name",
                    "Display Name (MiniMessage supported)",
                    m.getDisplayName(),
                    "Example: <white><bold>Reward #1</bold>",
                    input -> {
                        if (!input.isBlank()) {
                            m.setDisplayName(input);
                            plugin.getRewardManager().saveToConfig();
                            msg.send(player, "admin.editor-updated", Map.of("id", m.getId()));
                        }
                        open(player, m);
                    },
                    () -> open(player, m)
            );
        });

        inv.setItem(13, new ItemBuilder(Material.CLOCK)
                .name(msg.parse("<gold><bold>Required Playtime</bold>"))
                .lore(List.of(
                        msg.parse("<gray>Current: <white>" + msg.formatTime(m.getRequiredSeconds())),
                        Component.empty(),
                        msg.parse("<green>Left-Click <dark_gray>» <gray>Set exact duration"),
                        msg.parse("<aqua>Right-Click <dark_gray>» <gray>+5 minutes"),
                        msg.parse("<yellow>Shift + Right-Click <dark_gray>» <gray>-5 minutes")
                ))
                .hideAttributes()
                .build());
        holder.setAction(13, event -> {
            playClick(player);
            if (event.getClick() == ClickType.RIGHT) {
                m.setRequiredSeconds(m.getRequiredSeconds() + 300L);
                plugin.getRewardManager().saveToConfig();
                render(player, holder, inv, m);
                return;
            }
            if (event.getClick() == ClickType.SHIFT_RIGHT) {
                m.setRequiredSeconds(Math.max(60L, m.getRequiredSeconds() - 300L));
                plugin.getRewardManager().saveToConfig();
                render(player, holder, inv, m);
                return;
            }
            plugin.getTextInputManager().open(
                    player,
                    "Required Playtime",
                    "Duration (e.g. 15m, 2h30m, 1d)",
                    String.valueOf(m.getRequiredSeconds()) + "s",
                    "Examples: 30m, 2h, 1d",
                    input -> {
                        long seconds = TimeFormatter.parseDurationSeconds(input);
                        if (seconds <= 0L) {
                            msg.send(player, "general.invalid-time");
                        } else {
                            m.setRequiredSeconds(seconds);
                            plugin.getRewardManager().saveToConfig();
                            msg.send(player, "admin.editor-updated", Map.of("id", m.getId()));
                        }
                        open(player, m);
                    },
                    () -> open(player, m)
            );
        });

        inv.setItem(15, new ItemBuilder(m.getIcon())
                .name(msg.parse("<green><bold>Display Icon</bold>"))
                .lore(List.of(
                        msg.parse("<gray>Current: <white>" + m.getIcon().name()),
                        Component.empty(),
                        msg.parse("<green>Left-Click <dark_gray>» <gray>Use item held in hand"),
                        msg.parse("<aqua>Right-Click <dark_gray>» <gray>Enter material name")
                ))
                .hideAttributes()
                .build());
        holder.setAction(15, event -> {
            playClick(player);
            if (event.getClick().isLeftClick()) {
                ItemStack hand = player.getInventory().getItemInMainHand();
                if (!hand.getType().isAir()) {
                    m.setIcon(hand.getType());
                    plugin.getRewardManager().saveToConfig();
                    msg.send(player, "admin.editor-updated", Map.of("id", m.getId()));
                    render(player, holder, inv, m);
                    return;
                }
            }
            plugin.getTextInputManager().open(
                    player,
                    "Display Icon",
                    "Minecraft Material Name",
                    m.getIcon().name(),
                    "Example: DIAMOND, EMERALD, CHEST",
                    input -> {
                        Material mat = Material.matchMaterial(input.trim().toUpperCase());
                        if (mat == null || mat.isAir()) {
                            msg.send(player, "admin.editor-invalid-material", Map.of("value", input));
                        } else {
                            m.setIcon(mat);
                            plugin.getRewardManager().saveToConfig();
                            msg.send(player, "admin.editor-updated", Map.of("id", m.getId()));
                        }
                        open(player, m);
                    },
                    () -> open(player, m)
            );
        });

        inv.setItem(20, new ItemBuilder(Material.CHEST)
                .name(msg.parse("<yellow><bold>Edit Items</bold>"))
                .lore(List.of(
                        msg.parse("<gray>Configured items: <white>" + m.getItems().size()),
                        Component.empty(),
                        msg.parse("<yellow>Click <dark_gray>» <gray>Open Drag & Drop Items Editor")
                ))
                .hideAttributes()
                .build());
        holder.setAction(20, event -> {
            playClick(player);
            plugin.getRewardSubEditorGui().openItemsEditor(player, m);
        });

        inv.setItem(22, new ItemBuilder(Material.COMMAND_BLOCK)
                .name(msg.parse("<gold><bold>Edit Actions & Commands</bold>"))
                .lore(List.of(
                        msg.parse("<gray>Configured actions: <white>" + m.getCommands().size()),
                        Component.empty(),
                        msg.parse("<yellow>Click <dark_gray>» <gray>Manage commands & actions")
                ))
                .hideAttributes()
                .build());
        holder.setAction(22, event -> {
            playClick(player);
            plugin.getRewardSubEditorGui().openCommandsEditor(player, m);
        });

        inv.setItem(24, new ItemBuilder(Material.WRITABLE_BOOK)
                .name(msg.parse("<aqua><bold>Edit Lore</bold>"))
                .lore(List.of(
                        msg.parse("<gray>Configured lines: <white>" + m.getLore().size()),
                        Component.empty(),
                        msg.parse("<yellow>Click <dark_gray>» <gray>Manage description lines")
                ))
                .hideAttributes()
                .build());
        holder.setAction(24, event -> {
            playClick(player);
            plugin.getRewardSubEditorGui().openLoreEditor(player, m);
        });

        inv.setItem(29, new ItemBuilder(Material.REPEATER)
                .name(msg.parse("<green><bold>Reward Mode</bold>"))
                .lore(List.of(
                        msg.parse("<gray>Current: " + (m.isRepeatable() ? "<yellow>Repeatable" : "<green>One-Time")),
                        Component.empty(),
                        msg.parse("<yellow>Click <dark_gray>» <gray>Toggle One-Time / Repeatable")
                ))
                .glint(m.isRepeatable())
                .hideAttributes()
                .build());
        holder.setAction(29, event -> {
            playClick(player);
            m.setRepeatable(!m.isRepeatable());
            plugin.getRewardManager().saveToConfig();
            msg.send(player, "admin.editor-updated", Map.of("id", m.getId()));
            render(player, holder, inv, m);
        });

        inv.setItem(31, new ItemBuilder(Material.TRIPWIRE_HOOK)
                .name(msg.parse("<aqua><bold>Permission Requirement</bold>"))
                .lore(List.of(
                        msg.parse("<gray>Current: <white>" + (m.getPermission().isBlank() ? "None" : m.getPermission())),
                        Component.empty(),
                        msg.parse("<green>Left-Click <dark_gray>» <gray>Set permission"),
                        msg.parse("<red>Right-Click <dark_gray>» <gray>Clear permission")
                ))
                .hideAttributes()
                .build());
        holder.setAction(31, event -> {
            playClick(player);
            if (event.getClick().isRightClick()) {
                m.setPermission("");
                plugin.getRewardManager().saveToConfig();
                msg.send(player, "admin.editor-updated", Map.of("id", m.getId()));
                render(player, holder, inv, m);
                return;
            }
            plugin.getTextInputManager().open(
                    player,
                    "Permission Requirement",
                    "Permission Node",
                    m.getPermission(),
                    "Example: advancedplaytime.vip",
                    input -> {
                        m.setPermission(input);
                        plugin.getRewardManager().saveToConfig();
                        msg.send(player, "admin.editor-updated", Map.of("id", m.getId()));
                        open(player, m);
                    },
                    () -> open(player, m)
            );
        });

        inv.setItem(33, new ItemBuilder(Material.BELL)
                .name(msg.parse("<gold><bold>Broadcast Message</bold>"))
                .lore(List.of(
                        msg.parse("<gray>Current: <white>" + (m.getBroadcast().isBlank() ? "Disabled" : m.getBroadcast())),
                        Component.empty(),
                        msg.parse("<green>Left-Click <dark_gray>» <gray>Set broadcast message"),
                        msg.parse("<red>Right-Click <dark_gray>» <gray>Disable broadcast")
                ))
                .hideAttributes()
                .build());
        holder.setAction(33, event -> {
            playClick(player);
            if (event.getClick().isRightClick()) {
                m.setBroadcast("");
                plugin.getRewardManager().saveToConfig();
                msg.send(player, "admin.editor-updated", Map.of("id", m.getId()));
                render(player, holder, inv, m);
                return;
            }
            plugin.getTextInputManager().open(
                    player,
                    "Broadcast Message",
                    "Announcement ({player}, {reward})",
                    m.getBroadcast(),
                    "Example: <white>{player} <gray>claimed {reward}",
                    input -> {
                        m.setBroadcast(input);
                        plugin.getRewardManager().saveToConfig();
                        msg.send(player, "admin.editor-updated", Map.of("id", m.getId()));
                        open(player, m);
                    },
                    () -> open(player, m)
            );
        });

        inv.setItem(45, new ItemBuilder(Material.ARROW).name(msg.get("gui.back-button")).hideAttributes().build());
        holder.setAction(45, event -> {
            playClick(player);
            plugin.getAdminEditorGui().open(player, 1);
        });

        inv.setItem(49, new ItemBuilder(Material.REDSTONE_BLOCK)
                .name(msg.parse("<red><bold>Delete Reward</bold>"))
                .lore(List.of(
                        msg.parse("<gray>Permanently remove this reward."),
                        Component.empty(),
                        msg.parse("<red>Shift + Click <dark_gray>» <gray>Confirm deletion")
                ))
                .hideAttributes()
                .build());
        holder.setAction(49, event -> {
            if (!event.isShiftClick()) {
                return;
            }
            playClick(player);
            plugin.getRewardManager().deleteMilestone(m.getId());
            msg.send(player, "admin.editor-deleted", Map.of("id", m.getId()));
            plugin.getAdminEditorGui().open(player, 1);
        });

        inv.setItem(53, new ItemBuilder(Material.BARRIER).name(msg.get("gui.close-button")).hideAttributes().build());
        holder.setAction(53, event -> {
            playClick(player);
            player.closeInventory();
        });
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
