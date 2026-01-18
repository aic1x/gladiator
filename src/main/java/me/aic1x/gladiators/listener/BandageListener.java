package me.aic1x.gladiators.listener;

import org.bukkit.ChatColor;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

public class BandageListener implements Listener {
    private final NamespacedKey bandageKey;

    public BandageListener(Plugin plugin) {
        this.bandageKey = new NamespacedKey(plugin, "healing-bandage");
    }

    @EventHandler
    public void onUse(PlayerInteractEvent event) {
        EquipmentSlot hand = event.getHand();
        if (hand != EquipmentSlot.HAND && hand != EquipmentSlot.OFF_HAND) {
            return;
        }
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        ItemStack item = event.getItem();
        if (!isBandage(item)) {
            return;
        }
        event.setCancelled(true);
        Player player = event.getPlayer();
        double maxHealth = player.getAttribute(Attribute.MAX_HEALTH) != null
                ? player.getAttribute(Attribute.MAX_HEALTH).getValue()
                : player.getMaxHealth();
        double healed = Math.min(maxHealth, player.getHealth() + 10.0);
        player.setHealth(healed);
        player.sendMessage(ChatColor.GREEN + "The bandage heals you for 5 hearts!");

        if (item.getAmount() > 1) {
            item.setAmount(item.getAmount() - 1);
        } else if (hand == EquipmentSlot.HAND) {
            player.getInventory().setItemInMainHand(null);
        } else {
            player.getInventory().setItemInOffHand(null);
        }
    }

    private boolean isBandage(ItemStack stack) {
        if (stack == null || stack.getItemMeta() == null) {
            return false;
        }
        ItemMeta meta = stack.getItemMeta();
        PersistentDataContainer container = meta.getPersistentDataContainer();
        Byte marker = container.get(bandageKey, PersistentDataType.BYTE);
        return marker != null && marker == (byte) 1;
    }
}
