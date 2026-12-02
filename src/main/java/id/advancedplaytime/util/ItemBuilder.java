package id.advancedplaytime.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ItemBuilder {

    private final ItemStack itemStack;

    public ItemBuilder(Material material) {
        this(material, 1);
    }

    public ItemBuilder(Material material, int amount) {
        Material resolved = material == null || material.isAir() ? Material.STONE : material;
        this.itemStack = new ItemStack(resolved, Math.max(1, amount));
    }

    public ItemBuilder name(Component name) {
        ItemMeta meta = itemStack.getItemMeta();
        if (meta != null) {
            meta.displayName(name.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
            itemStack.setItemMeta(meta);
        }
        return this;
    }

    public ItemBuilder lore(List<Component> lore) {
        ItemMeta meta = itemStack.getItemMeta();
        if (meta != null) {
            List<Component> clean = new ArrayList<>(lore.size());
            for (Component line : lore) {
                clean.add(line.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
            }
            meta.lore(clean);
            itemStack.setItemMeta(meta);
        }
        return this;
    }

    public ItemBuilder glint(boolean enabled) {
        ItemMeta meta = itemStack.getItemMeta();
        if (meta != null) {
            meta.setEnchantmentGlintOverride(enabled);
            itemStack.setItemMeta(meta);
        }
        return this;
    }

    public ItemBuilder hideAttributes() {
        ItemMeta meta = itemStack.getItemMeta();
        if (meta != null) {
            meta.addItemFlags(ItemFlag.values());
            itemStack.setItemMeta(meta);
        }
        return this;
    }

    public ItemBuilder skullOwner(UUID uuid) {
        if (uuid != null && itemStack.getItemMeta() instanceof SkullMeta skullMeta) {
            OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(uuid);
            skullMeta.setOwningPlayer(offlinePlayer);
            itemStack.setItemMeta(skullMeta);
        }
        return this;
    }

    public ItemStack build() {
        return itemStack.clone();
    }
}
