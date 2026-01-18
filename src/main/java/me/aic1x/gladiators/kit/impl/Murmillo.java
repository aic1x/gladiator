package me.aic1x.gladiators.kit.impl;

import me.aic1x.gladiators.Gladiators;
import me.aic1x.gladiators.kit.KitManager;
import me.aic1x.gladiators.kit.GladiatorKit;
import me.aic1x.gladiators.kit.impl.Thraex;
import me.aic1x.gladiators.util.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.time.Duration;
import java.util.List;

public class Murmillo extends AbstractKit {
    public Murmillo(Gladiators plugin, KitManager kitManager) {
        super(plugin, kitManager);
    }

    @Override
    public String getId() {
        return "murmillo";
    }

    @Override
    public String getDisplayName() {
        return "Murmillo";
    }

    @Override
    public Material getIcon() {
        return Material.SHIELD;
    }

    @Override
    public List<String> getSelectionLore() {
        return List.of(
                "§7Gear: Gladius + sturdy shield",
                "§7Passive: Projectile resistance, permanent Slow I",
                "§eActive: Kick knockback + Slow II"
        );
    }

    @Override
    public List<String> getPassiveInfo() {
        return List.of(
                "Projectile resistance",
                "Permanent Slow I",
                "Sturdy shield"
        );
    }

    @Override
    public List<String> getActiveInfo() {
        return List.of(
                "Kick: Knockback + 2s Slow II (<3 blocks)",
                "Cooldown: " + (plugin.isSuddenDeath() ? "12s" : "14s")
        );
    }

    @Override
    public void apply(Player player) {
        player.getInventory().clear();
        clearArmor(player);

        ItemStack sword = new ItemBuilder(Material.IRON_SWORD)
                .enchant(Enchantment.SHARPNESS, 1)
                .name("§fGladius")
                .hideFlags()
                .build();

        ItemStack kick = abilityItem(Material.IRON_NUGGET, "§fKick", "murmillo-kick",
                List.of("Knockback + Slow II"));

        ItemStack shield = new ItemStack(Material.SHIELD);
        ItemStack helmet = new ItemStack(Material.IRON_HELMET);
        ItemStack chest = new ItemBuilder(Material.IRON_CHESTPLATE)
                .enchant(Enchantment.PROTECTION, 1)
                .hideFlags()
                .build();

        player.getInventory().setItem(0, sword);
        player.getInventory().setItemInOffHand(shield);
        player.getInventory().setItem(1, kick);
        player.getInventory().setHelmet(helmet);
        player.getInventory().setChestplate(chest);
        givePotion(player, PotionEffectType.SLOWNESS, 0);
    }

    @Override
    public void remove(Player player) {
        player.removePotionEffect(PotionEffectType.SLOWNESS);
    }

    @Override
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        if (!event.getAction().isRightClick()) {
            return;
        }
        if (!isAbility(event.getItem(), "murmillo-kick")) {
            return;
        }
        Player player = event.getPlayer();
        String key = "murmillo-kick";
        Duration cooldown = Duration.ofSeconds(plugin.isSuddenDeath() ? 12 : 14);
        if (kitManager.getCooldowns().has(player, key)) {
            long remaining = kitManager.getCooldowns().remaining(player, key) / 1000;
            player.sendMessage("§cCooldown: " + remaining + "s");
            return;
        }
        Player target = nearestTarget(player, 3);
        if (target == null) {
            player.sendMessage("§7No opponent in range.");
            return;
        }
        Vector knockback = target.getLocation().toVector().subtract(player.getLocation().toVector()).normalize().multiply(0.6).setY(0.3);
        target.setVelocity(knockback);
        int duration = 40;
        GladiatorKit kit = kitManager.getKit(target);
        if (kit instanceof Thraex thraex) {
            duration = (int) thraex.reduceDuration(duration);
        }
        target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, duration, 1, true, true, true));
        kitManager.getCooldowns().set(player, key, cooldown);
        player.sendMessage("§aKick landed!");
    }

    @Override
    public void onDamage(EntityDamageByEntityEvent event) {
        if (event.getEntity() instanceof Player player && kitManager.getKit(player) instanceof Murmillo) {
            if (event.getDamager() instanceof org.bukkit.entity.Projectile) {
                event.setDamage(event.getDamage() * 0.7);
            }
        }
    }

    private Player nearestTarget(Player player, double range) {
        double best = Double.MAX_VALUE;
        Player bestEntity = null;
        for (Entity entity : player.getNearbyEntities(range, range, range)) {
            if (entity instanceof Player nearby && !entity.getUniqueId().equals(player.getUniqueId())) {
                double dist = entity.getLocation().distanceSquared(player.getLocation());
                if (dist < best) {
                    best = dist;
                    bestEntity = nearby;
                }
            }
        }
        return bestEntity;
    }
}
