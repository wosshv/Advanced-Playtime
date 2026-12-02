package id.advancedplaytime.gui;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import id.advancedplaytime.config.MessageManager;
import id.advancedplaytime.model.RewardMilestone;
import id.advancedplaytime.util.ItemBuilder;
import id.advancedplaytime.util.SoundUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class RewardSubEditorGui {

    private final AdvancedPlaytimePlugin plugin;

    public RewardSubEditorGui(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
    }

    public void openItemsEditor(Player player, RewardMilestone m) {
        MessageManager msg = plugin.getMessageManager();
        FileConfiguration gui = plugin.getConfigManager().getGuiConfig();

        Component title = msg.parse(
                gui.getString("editor-menu.items-title", "<dark_gray><bold>Items Editor:</bold> <aqua>{id}"),
                Map.of("id", m.getId())
        );

        GuiHolder holder = new GuiHolder();
        Inventory inv = Bukkit.createInventory(holder, 54, title);
        holder.setInventory(inv);
        holder.setEditableRange(0, 45);
        holder.setAllowBottomInventory(true);

        int slot = 0;
        for (String spec : m.getItems()) {
            if (slot >= 45) {
                break;
            }
            ItemStack parsed = plugin.getRewardManager().parseItemSpec(spec);
            if (parsed != null) {
                inv.setItem(slot++, parsed);
            }
        }

        ItemStack filler = new ItemBuilder(Material.GRAY_STAINED_GLASS_PANE).name(msg.parse(" ")).hideAttributes().build();
        for (int i = 45; i < 54; i++) {
            inv.setItem(i, filler);
        }

        inv.setItem(45, new ItemBuilder(Material.ARROW)
                .name(msg.get("gui.back-button"))
                .lore(List.of(msg.parse("<gray>Return without saving changes.")))
                .hideAttributes()
                .build());
        holder.setAction(45, event -> {
            playClick(player);
            plugin.getRewardDetailEditorGui().open(player, m);
        });

        inv.setItem(48, new ItemBuilder(Material.LIME_CONCRETE)
                .name(msg.parse("<green><bold>Save Items</bold>"))
                .lore(List.of(
                        msg.parse("<gray>Place or remove items in the slots above."),
                        msg.parse("<yellow>Click <dark_gray>» <gray>Save items to rewards.yml")
                ))
                .hideAttributes()
                .build());
        holder.setAction(48, event -> {
            List<String> updated = new ArrayList<>();
            for (int i = 0; i < 45; i++) {
                ItemStack stack = inv.getItem(i);
                if (stack != null && !stack.getType().isAir()) {
                    updated.add(stack.getType().name() + ":" + stack.getAmount());
                }
            }
            m.setItems(updated);
            plugin.getRewardManager().saveToConfig();
            playClick(player);
            msg.send(player, "admin.editor-items-saved", Map.of(
                    "count", String.valueOf(updated.size()),
                    "id", m.getId()
            ));
            plugin.getRewardDetailEditorGui().open(player, m);
        });

        inv.setItem(50, new ItemBuilder(Material.ORANGE_CONCRETE)
                .name(msg.parse("<gold><bold>Clear All Slots</bold>"))
                .lore(List.of(msg.parse("<gray>Removes all items from the grid above.")))
                .hideAttributes()
                .build());
        holder.setAction(50, event -> {
            playClick(player);
            for (int i = 0; i < 45; i++) {
                inv.setItem(i, null);
            }
        });

        inv.setItem(53, new ItemBuilder(Material.BARRIER).name(msg.get("gui.close-button")).hideAttributes().build());
        holder.setAction(53, event -> {
            playClick(player);
            player.closeInventory();
        });

        player.openInventory(inv);
        plugin.getGuiListener().trackViewer(player);
    }

    public void openCommandsEditor(Player player, RewardMilestone m) {
        MessageManager msg = plugin.getMessageManager();
        FileConfiguration gui = plugin.getConfigManager().getGuiConfig();

        Component title = msg.parse(
                gui.getString("editor-menu.commands-title", "<dark_gray><bold>Commands Editor:</bold> <aqua>{id}"),
                Map.of("id", m.getId())
        );

        GuiHolder holder = new GuiHolder();
        Inventory inv = Bukkit.createInventory(holder, 54, title);
        holder.setInventory(inv);

        renderCommands(player, holder, inv, m);
        player.openInventory(inv);
        plugin.getGuiListener().trackViewer(player);
    }

    private void renderCommands(Player player, GuiHolder holder, Inventory inv, RewardMilestone m) {
        MessageManager msg = plugin.getMessageManager();
        holder.clearActions();
        inv.clear();

        ItemStack filler = new ItemBuilder(Material.GRAY_STAINED_GLASS_PANE).name(msg.parse(" ")).hideAttributes().build();
        for (int i = 45; i < 54; i++) {
            inv.setItem(i, filler);
        }

        List<String> commands = m.getCommands();
        int max = Math.min(45, commands.size());
        for (int i = 0; i < max; i++) {
            int index = i;
            String cmd = commands.get(i);
            inv.setItem(i, new ItemBuilder(Material.PAPER)
                    .name(msg.parse("<gold><bold>Action #" + (i + 1) + "</bold>"))
                    .lore(List.of(
                            msg.parse("<white>" + cmd),
                            Component.empty(),
                            msg.parse("<green>Left-Click <dark_gray>» <gray>Edit action"),
                            msg.parse("<red>Right-Click <dark_gray>» <gray>Remove action")
                    ))
                    .hideAttributes()
                    .build());
            holder.setAction(i, event -> {
                playClick(player);
                if (event.getClick().isRightClick()) {
                    commands.remove(index);
                    plugin.getRewardManager().saveToConfig();
                    msg.send(player, "admin.editor-updated", Map.of("id", m.getId()));
                    renderCommands(player, holder, inv, m);
                    return;
                }
                plugin.getTextInputManager().open(
                        player,
                        "Edit Action #" + (index + 1),
                        "Command or Action Tag",
                        cmd,
                        "e.g. [CONSOLE_COMMAND] give {player} diamond 1",
                        input -> {
                            if (!input.isBlank()) {
                                commands.set(index, input);
                                plugin.getRewardManager().saveToConfig();
                                msg.send(player, "admin.editor-updated", Map.of("id", m.getId()));
                            }
                            openCommandsEditor(player, m);
                        },
                        () -> openCommandsEditor(player, m)
                );
            });
        }

        inv.setItem(45, new ItemBuilder(Material.ARROW).name(msg.get("gui.back-button")).hideAttributes().build());
        holder.setAction(45, event -> {
            playClick(player);
            plugin.getRewardDetailEditorGui().open(player, m);
        });

        inv.setItem(47, new ItemBuilder(Material.BOOK)
                .name(msg.parse("<aqua><bold>Supported Action Tags</bold>"))
                .lore(List.of(
                        msg.parse("<yellow>[CONSOLE_COMMAND] <gray><cmd>"),
                        msg.parse("<yellow>[PLAYER_COMMAND] <gray><cmd>"),
                        msg.parse("<yellow>[OP_COMMAND] <gray><cmd>"),
                        msg.parse("<yellow>[MESSAGE] <gray><text>"),
                        msg.parse("<yellow>[BROADCAST] <gray><text>"),
                        msg.parse("<yellow>[TITLE] <gray><title> | <subtitle>"),
                        msg.parse("<yellow>[ACTIONBAR] <gray><text>"),
                        msg.parse("<yellow>[SOUND] <gray><key> [vol] [pitch]"),
                        msg.parse("<yellow>[GIVE_XP] <gray><amount>"),
                        msg.parse("<yellow>[GIVE_LEVEL] <gray><levels>"),
                        msg.parse("<yellow>[EFFECT] <gray><effect> <sec> [amp]"),
                        msg.parse("<yellow>[CLOSE]")
                ))
                .hideAttributes()
                .build());

        inv.setItem(49, new ItemBuilder(Material.EMERALD)
                .name(msg.parse("<green><bold>+ Add Action / Command</bold>"))
                .lore(List.of(
                        msg.parse("<gray>Placeholders: <white>{player}<gray>, <white>{uuid}<gray>, <white>{reward}"),
                        msg.parse("<yellow>Click <dark_gray>» <gray>Add new command or action")
                ))
                .hideAttributes()
                .build());
        holder.setAction(49, event -> {
            playClick(player);
            plugin.getTextInputManager().open(
                    player,
                    "Add Action",
                    "Action Tag & Payload",
                    "[CONSOLE_COMMAND] ",
                    "e.g. [PLAYER_COMMAND] spawn",
                    input -> {
                        if (!input.isBlank()) {
                            commands.add(input);
                            plugin.getRewardManager().saveToConfig();
                            msg.send(player, "admin.editor-updated", Map.of("id", m.getId()));
                        }
                        openCommandsEditor(player, m);
                    },
                    () -> openCommandsEditor(player, m)
            );
        });

        inv.setItem(53, new ItemBuilder(Material.BARRIER).name(msg.get("gui.close-button")).hideAttributes().build());
        holder.setAction(53, event -> {
            playClick(player);
            player.closeInventory();
        });
    }

    public void openLoreEditor(Player player, RewardMilestone m) {
        MessageManager msg = plugin.getMessageManager();
        FileConfiguration gui = plugin.getConfigManager().getGuiConfig();

        Component title = msg.parse(
                gui.getString("editor-menu.lore-title", "<dark_gray><bold>Lore Editor:</bold> <aqua>{id}"),
                Map.of("id", m.getId())
        );

        GuiHolder holder = new GuiHolder();
        Inventory inv = Bukkit.createInventory(holder, 54, title);
        holder.setInventory(inv);

        renderLore(player, holder, inv, m);
        player.openInventory(inv);
        plugin.getGuiListener().trackViewer(player);
    }

    private void renderLore(Player player, GuiHolder holder, Inventory inv, RewardMilestone m) {
        MessageManager msg = plugin.getMessageManager();
        holder.clearActions();
        inv.clear();

        ItemStack filler = new ItemBuilder(Material.GRAY_STAINED_GLASS_PANE).name(msg.parse(" ")).hideAttributes().build();
        for (int i = 45; i < 54; i++) {
            inv.setItem(i, filler);
        }

        List<String> lore = m.getLore();
        int max = Math.min(45, lore.size());
        for (int i = 0; i < max; i++) {
            int index = i;
            String line = lore.get(i);
            inv.setItem(i, new ItemBuilder(Material.PAPER)
                    .name(msg.parse("<aqua><bold>Line #" + (i + 1) + "</bold>"))
                    .lore(List.of(
                            msg.parse("<gray>Preview: <reset>" + (line.isBlank() ? "<dark_gray>(empty)" : line)),
                            Component.empty(),
                            msg.parse("<green>Left-Click <dark_gray>» <gray>Edit line"),
                            msg.parse("<red>Right-Click <dark_gray>» <gray>Remove line")
                    ))
                    .hideAttributes()
                    .build());
            holder.setAction(i, event -> {
                playClick(player);
                if (event.getClick().isRightClick()) {
                    lore.remove(index);
                    plugin.getRewardManager().saveToConfig();
                    msg.send(player, "admin.editor-updated", Map.of("id", m.getId()));
                    renderLore(player, holder, inv, m);
                    return;
                }
                plugin.getTextInputManager().open(
                        player,
                        "Edit Lore Line #" + (index + 1),
                        "Lore Text (type 'empty' for blank line)",
                        line,
                        "Supports MiniMessage color tags",
                        input -> {
                            lore.set(index, input.equalsIgnoreCase("empty") ? "" : input);
                            plugin.getRewardManager().saveToConfig();
                            msg.send(player, "admin.editor-updated", Map.of("id", m.getId()));
                            openLoreEditor(player, m);
                        },
                        () -> openLoreEditor(player, m)
                );
            });
        }

        inv.setItem(45, new ItemBuilder(Material.ARROW).name(msg.get("gui.back-button")).hideAttributes().build());
        holder.setAction(45, event -> {
            playClick(player);
            plugin.getRewardDetailEditorGui().open(player, m);
        });

        inv.setItem(49, new ItemBuilder(Material.EMERALD)
                .name(msg.parse("<green><bold>+ Add Lore Line</bold>"))
                .lore(List.of(
                        msg.parse("<gray>Supports MiniMessage formatting."),
                        msg.parse("<yellow>Click <dark_gray>» <gray>Add new lore line")
                ))
                .hideAttributes()
                .build());
        holder.setAction(49, event -> {
            playClick(player);
            plugin.getTextInputManager().open(
                    player,
                    "Add Lore Line",
                    "Lore Text (type 'empty' for blank line)",
                    "",
                    "Example: <gray>Reach <white>1 hour <gray>playtime",
                    input -> {
                        lore.add(input.equalsIgnoreCase("empty") ? "" : input);
                        plugin.getRewardManager().saveToConfig();
                        msg.send(player, "admin.editor-updated", Map.of("id", m.getId()));
                        openLoreEditor(player, m);
                    },
                    () -> openLoreEditor(player, m)
            );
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
