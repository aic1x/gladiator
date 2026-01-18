package me.aic1x.gladiators.kit.impl;

import me.aic1x.gladiators.Gladiators;
import me.aic1x.gladiators.kit.GladiatorKit;
import me.aic1x.gladiators.kit.KitManager;
import me.aic1x.gladiators.util.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.List;

public abstract class AbstractKit implements GladiatorKit {
    protected final Gladiators plugin;
    protected final KitManager kitManager;

    protected AbstractKit(Gladiators plugin, KitManager kitManager) {
        this.plugin = plugin;
        this.kitManager = kitManager;
    }

    protected ItemStack abilityItem(Material material, String name, String id, List<String> lore) {
        return new ItemBuilder(material)
                .name(name)
                .lore(lore)
                .tag(abilityKey(), id)
                .hideFlags()
                .build();
    }

    protected boolean isAbility(ItemStack stack, String id) {
        if (stack == null) {
            return false;
        }
        if (stack.getItemMeta() == null) {
            return false;
        }
        return id.equals(stack.getItemMeta().getPersistentDataContainer().get(abilityKey(), org.bukkit.persistence.PersistentDataType.STRING));
    }

    protected NamespacedKey abilityKey() {
        return plugin.key("ability");
    }

    protected NamespacedKey projectileKey() {
        return plugin.key("projectile");
    }

    protected void clearArmor(Player player) {
        PlayerInventory inv = player.getInventory();
        inv.setHelmet(null);
        inv.setChestplate(null);
        inv.setLeggings(null);
        inv.setBoots(null);
    }

    protected void givePotion(Player player, PotionEffectType type, int amplifier) {
        player.addPotionEffect(new PotionEffect(type, Integer.MAX_VALUE, amplifier, true, false, false));
    }

    protected ItemStack leather(Material piece, org.bukkit.Color color) {
        return new ItemBuilder(piece).color(color).hideFlags().build();
    }
}
