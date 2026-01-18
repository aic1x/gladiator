package me.aic1x.gladiators.game;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record Kit(String id, String displayName, Material icon, ArmorSet armor,
                  List<ItemStack> contents) {

    public static Map<String, Kit> loadKits(ConfigurationSection kitsSection, Plugin plugin) {
        Map<String, Kit> kits = new LinkedHashMap<>();
        if (kitsSection == null) return kits;

        for (String key : kitsSection.getKeys(false)) {
            ConfigurationSection section = kitsSection.getConfigurationSection(key);
            if (section == null) continue;
            String name = section.getString("name", key);
            Material icon = Material.matchMaterial(section.getString("icon", "STONE"));
            ArmorSet armor = loadArmor(section.getConfigurationSection("armor"));
            List<ItemStack> items = loadItems(section.getConfigurationSection("items"));
            kits.put(key.toLowerCase(), new Kit(key.toLowerCase(), name, icon == null ? Material.STONE : icon, armor, items));
        }
        return kits;
    }

    private static ArmorSet loadArmor(ConfigurationSection section) {
        if (section == null) {
            return new ArmorSet(null, null, null, null);
        }
        return new ArmorSet(
                materialItem(section.getString("helmet")),
                materialItem(section.getString("chestplate")),
                materialItem(section.getString("leggings")),
                materialItem(section.getString("boots"))
        );
    }

    private static List<ItemStack> loadItems(ConfigurationSection section) {
        List<ItemStack> items = new ArrayList<>();
        if (section == null) return items;
        for (String key : section.getKeys(false)) {
            String raw = section.getString(key);
            if (raw == null) continue;
            String[] parts = raw.split(":");
            Material material = Material.matchMaterial(parts[0]);
            if (material == null) continue;
            int amount = parts.length > 1 ? Integer.parseInt(parts[1]) : 1;
            ItemStack item = new ItemStack(material, amount);
            items.add(item);
        }
        return items;
    }

    private static ItemStack materialItem(String name) {
        if (name == null) return null;
        Material material = Material.matchMaterial(name);
        if (material == null) return null;
        return new ItemStack(material);
    }

    public ItemStack iconItem() {
        ItemStack iconItem = new ItemStack(icon);
        ItemMeta meta = iconItem.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', displayName));
            iconItem.setItemMeta(meta);
        }
        return iconItem;
    }

    public record ArmorSet(ItemStack helmet, ItemStack chestplate, ItemStack leggings, ItemStack boots) {}
}
