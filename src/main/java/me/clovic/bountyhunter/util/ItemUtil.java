package me.clovic.bountyhunter.util;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import me.clovic.bountyhunter.text.TextUtil;
import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class ItemUtil {
    private ItemUtil() {
    }

    public static ItemStack item(Material material, String name, List<String> lore, Consumer<ItemMeta> editor) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(TextUtil.format(name));
            if (lore != null && !lore.isEmpty()) {
                List<String> convertedLore = new ArrayList<>(lore.size());
                for (String line : lore) {
                    convertedLore.add(TextUtil.format(line));
                }
                meta.setLore(convertedLore);
            }
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
            if (editor != null) {
                editor.accept(meta);
            }
            item.setItemMeta(meta);
        }
        return item;
    }
}
