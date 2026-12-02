package id.advancedplaytime.gui;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import id.advancedplaytime.config.ConfigManager;
import id.advancedplaytime.config.MessageManager;
import id.advancedplaytime.model.LeaderboardEntry;
import id.advancedplaytime.util.ItemBuilder;
import id.advancedplaytime.util.SoundUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Map;

public class LeaderboardGui {

    private static final List<Integer> DEFAULT_SLOTS = List.of(
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34
    );

    private final AdvancedPlaytimePlugin plugin;

    public LeaderboardGui(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player player, int requestedPage) {
        ConfigManager cfgMgr = plugin.getConfigManager();
        MessageManager msg = plugin.getMessageManager();
        FileConfiguration gui = cfgMgr.getGuiConfig();

        List<LeaderboardEntry> entries = plugin.getLeaderboardManager().getEntries();
        List<Integer> slots = cfgMgr.getIntList(gui, "leaderboard-menu.entry-slots", DEFAULT_SLOTS);
        int perPage = Math.max(1, slots.size());
        int maxPage = Math.max(1, (int) Math.ceil((double) entries.size() / perPage));
        int page = Math.max(1, Math.min(maxPage, requestedPage));

        int rows = Math.max(3, Math.min(6, gui.getInt("leaderboard-menu.rows", 6)));
        Component title = msg.parse(
                gui.getString("leaderboard-menu.title", "<dark_gray><bold>Top Playtime</bold>"),
                Map.of("page", String.valueOf(page), "max_page", String.valueOf(maxPage))
        );

        GuiHolder holder = new GuiHolder();
        Inventory inv = Bukkit.createInventory(holder, rows * 9, title);
        holder.setInventory(inv);

        if (gui.getBoolean("filler.enabled", true)) {
            Material fillerMat = cfgMgr.parseMaterial(gui.getString("filler.material", "GRAY_STAINED_GLASS_PANE"), Material.GRAY_STAINED_GLASS_PANE);
            ItemStack filler = new ItemBuilder(fillerMat)
                    .name(msg.parse(gui.getString("filler.name", " ")))
                    .hideAttributes()
                    .build();
            for (int i = 0; i < inv.getSize(); i++) {
                inv.setItem(i, filler);
            }
        }

        int start = (page - 1) * perPage;
        for (int i = 0; i < slots.size(); i++) {
            int idx = start + i;
            if (idx >= entries.size()) {
                break;
            }
            int slot = slots.get(i);
            if (slot < 0 || slot >= inv.getSize()) {
                continue;
            }
            LeaderboardEntry entry = entries.get(idx);
            String rankColor = switch (entry.rank()) {
                case 1 -> "<gold>";
                case 2 -> "<white>";
                case 3 -> "<yellow>";
                default -> "<aqua>";
            };
            ItemStack head = new ItemBuilder(Material.PLAYER_HEAD)
                    .skullOwner(entry.uuid())
                    .name(msg.parse(rankColor + "<bold>#" + entry.rank() + "</bold> <white>" + entry.playerName()))
                    .lore(List.of(
                            msg.parse("<gray>Playtime: <aqua>" + msg.formatTime(entry.totalSeconds()))
                    ))
                    .glint(entry.rank() <= 3)
                    .hideAttributes()
                    .build();
            inv.setItem(slot, head);
        }

        int prevSlot = clampSlot(gui.getInt("leaderboard-menu.previous-page-slot", 45), inv.getSize());
        int backSlot = clampSlot(gui.getInt("leaderboard-menu.back-slot", 49), inv.getSize());
        int nextSlot = clampSlot(gui.getInt("leaderboard-menu.next-page-slot", 53), inv.getSize());

        if (page > 1) {
            inv.setItem(prevSlot, new ItemBuilder(Material.ARROW).name(msg.get("gui.prev-page")).hideAttributes().build());
            holder.setAction(prevSlot, event -> {
                playClick(player);
                open(player, page - 1);
            });
        }

        inv.setItem(backSlot, new ItemBuilder(Material.SPECTRAL_ARROW).name(msg.get("gui.back-button")).hideAttributes().build());
        holder.setAction(backSlot, event -> {
            playClick(player);
            plugin.getRewardsGui().open(player, 1);
        });

        if (page < maxPage) {
            inv.setItem(nextSlot, new ItemBuilder(Material.ARROW).name(msg.get("gui.next-page")).hideAttributes().build());
            holder.setAction(nextSlot, event -> {
                playClick(player);
                open(player, page + 1);
            });
        }

        player.openInventory(inv);
        plugin.getGuiListener().trackViewer(player);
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
