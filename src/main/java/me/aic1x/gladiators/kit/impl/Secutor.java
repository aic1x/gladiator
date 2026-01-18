package me.aic1x.gladiators.kit.impl;

import me.aic1x.gladiators.Gladiators;
import me.aic1x.gladiators.kit.KitManager;
import me.aic1x.gladiators.util.ItemBuilder;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class Secutor extends AbstractKit {
    private final Map<UUID, Long> bonusHitWindow = new HashMap<>();

    public Secutor(Gladiators plugin, KitManager kitManager) {
        super(plugin, kitManager);
    }

    @Override
    public String getId() {
        return "secutor";
    }

    @Override
    public String getDisplayName() {
        return "Secutor";
    }

    @Override
    public Material getIcon() {
        return Material.IRON_SWORD;
    }

    @Override
    public List<String> getSelectionLore() {
        return List.of(
                "§7Gear: Gladius + shield, medium armor",
                "§7Passive: Nets last half as long, speed after root",
                "§eActive: Pursuit dash, next hit +1 heart"
        );
    }

    @Override
    public List<String> getPassiveInfo() {
        return List.of(
                "Nets last half duration",
                "Speed I for 2s after a root ends",
                "Medium armor + shield"
        );
    }

    @Override
    public List<String> getActiveInfo() {
        return List.of(
                "Pursuit: 0.8s dash forward",
                "Next hit within 2s deals +1 heart",
                "Cooldown: " + (plugin.isSuddenDeath() ? "10s" : "12s")
        );
    }

    @Override
    public void apply(Player player) {
        player.getInventory().clear();
        clearArmor(player);
        ItemStack sword = abilityItem(Material.IRON_SWORD, "§fGladius", "secutor-sword", List.of("Right-click: Pursuit"));
        sword.addEnchantment(Enchantment.SHARPNESS, 1);

        ItemStack shield = new ItemStack(Material.SHIELD);
        ItemStack helmet = new ItemBuilder(Material.LEATHER_HELMET).color(Color.GRAY).hideFlags().build();
        ItemStack chest = new ItemStack(Material.CHAINMAIL_CHESTPLATE);
        ItemStack leggings = new ItemStack(Material.CHAINMAIL_LEGGINGS);
        ItemStack boots = new ItemBuilder(Material.LEATHER_BOOTS).color(Color.GRAY).hideFlags().build();

        player.getInventory().setItem(0, sword);
        player.getInventory().setItemInOffHand(shield);
        player.getInventory().setHelmet(helmet);
        player.getInventory().setChestplate(chest);
        player.getInventory().setLeggings(leggings);
        player.getInventory().setBoots(boots);
    }

    @Override
    public void remove(Player player) {
        bonusHitWindow.remove(player.getUniqueId());
    }

    @Override
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        if (!event.getAction().isRightClick()) {
            return;
        }
        Player player = event.getPlayer();
        if (!isAbility(event.getItem(), "secutor-sword")) {
            return;
        }
        event.setCancelled(true);
        String cdKey = "secutor-dash";
        Duration cooldown = Duration.ofSeconds(plugin.isSuddenDeath() ? 10 : 12);
        if (kitManager.getCooldowns().has(player, cdKey)) {
            long remaining = kitManager.getCooldowns().remaining(player, cdKey) / 1000;
            player.sendMessage("§cCooldown: " + remaining + "s");
            return;
        }
        dash(player);
        kitManager.getCooldowns().set(player, cdKey, cooldown);
    }

    @Override
    public void onDamage(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player player && player.equals(event.getEntity())) {
            return;
        }
        if (event.getDamager() instanceof Player player) {
            Long window = bonusHitWindow.get(player.getUniqueId());
            if (window != null && window > System.currentTimeMillis()) {
                event.setDamage(event.getDamage() + 2.0);
                bonusHitWindow.remove(player.getUniqueId());
                player.sendMessage("§aBonus damage triggered!");
            }
        }
    }

    private void dash(Player player) {
        Vector base = player.getLocation().getDirection().normalize().multiply(1.2);
        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                player.setVelocity(base);
                player.setFallDistance(0);
                ticks += 4;
                if (ticks >= 16) {
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 0L, 4L);
        bonusHitWindow.put(player.getUniqueId(), System.currentTimeMillis() + 2000);
        player.sendMessage("§bPursuit started!");
    }
}
