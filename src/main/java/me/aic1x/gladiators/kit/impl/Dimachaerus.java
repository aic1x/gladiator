package me.aic1x.gladiators.kit.impl;

import me.aic1x.gladiators.Gladiators;
import me.aic1x.gladiators.kit.KitManager;
import me.aic1x.gladiators.util.ItemBuilder;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class Dimachaerus extends AbstractKit {
    private final Map<UUID, Long> lastHit = new HashMap<>();

    public Dimachaerus(Gladiators plugin, KitManager kitManager) {
        super(plugin, kitManager);
    }

    @Override
    public String getId() {
        return "dimachaerus";
    }

    @Override
    public String getDisplayName() {
        return "Dimachaerus";
    }

    @Override
    public Material getIcon() {
        return Material.IRON_SWORD;
    }

    @Override
    public List<String> getSelectionLore() {
        return List.of(
                "§7Gear: Dual swords, light armor",
                "§7Passive: Combo bonus, +15% projectile damage taken",
                "§eActive: Flurry buff, brief Weakness afterward"
        );
    }

    @Override
    public List<String> getPassiveInfo() {
        return List.of(
                "Combo: 2 hits <1.2s → +1 heart on second hit",
                "Weak to projectiles (+15% damage)"
        );
    }

    @Override
    public List<String> getActiveInfo() {
        return List.of(
                "Flurry: 2s Strength I + Speed I",
                "Then 2s Weakness I (skipped in Sudden Death)",
                "Cooldown: 18s"
        );
    }

    @Override
    public void apply(Player player) {
        player.getInventory().clear();
        clearArmor(player);

        ItemStack main = new ItemBuilder(Material.IRON_SWORD)
                .enchant(Enchantment.SHARPNESS, 1)
                .name("§fShort Sword")
                .hideFlags()
                .build();
        ItemStack off = new ItemBuilder(Material.STONE_SWORD)
                .name("§7Parrying Sword")
                .hideFlags()
                .build();
        ItemStack flurry = abilityItem(Material.FEATHER, "§fFlurry", "dimachaerus-flurry",
                List.of("Activate your flurry combo"));

        ItemStack chest = new ItemBuilder(Material.LEATHER_CHESTPLATE).color(Color.BLACK).hideFlags().build();
        ItemStack legs = new ItemBuilder(Material.LEATHER_LEGGINGS).color(Color.BLACK).hideFlags().build();

        player.getInventory().setItem(0, main);
        player.getInventory().setItem(1, flurry);
        player.getInventory().setItemInOffHand(off);
        player.getInventory().setChestplate(chest);
        player.getInventory().setLeggings(legs);
    }

    @Override
    public void remove(Player player) {
        lastHit.remove(player.getUniqueId());
    }

    @Override
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || !event.getAction().isRightClick()) {
            return;
        }
        if (!isAbility(event.getItem(), "dimachaerus-flurry")) {
            return;
        }
        Player player = event.getPlayer();
        String cdKey = "dimachaerus-flurry";
        if (kitManager.getCooldowns().has(player, cdKey)) {
            long remaining = kitManager.getCooldowns().remaining(player, cdKey) / 1000;
            player.sendMessage("§cCooldown: " + remaining + "s");
            return;
        }
        kitManager.getCooldowns().set(player, cdKey, Duration.ofSeconds(18));
        player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 40, 0, true, true, true));
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 40, 0, true, true, true));
        if (!plugin.isSuddenDeath()) {
            plugin.getServer().getScheduler().runTaskLater(plugin,
                    () -> player.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 40, 0, true, true, true)),
                    40L);
        }
        player.sendMessage("§aFlurry active!");
    }

    @Override
    public void onDamage(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player attacker && kitManager.getKit(attacker) instanceof Dimachaerus) {
            long now = System.currentTimeMillis();
            Long last = lastHit.get(attacker.getUniqueId());
            if (last != null && now - last < 1200) {
                event.setDamage(event.getDamage() + 2.0);
                attacker.sendMessage("§bCombo bonus!");
            }
            lastHit.put(attacker.getUniqueId(), now);
        }

        if (event.getEntity() instanceof Player victim && kitManager.getKit(victim) instanceof Dimachaerus) {
            if (event.getDamager() instanceof org.bukkit.entity.Projectile) {
                event.setDamage(event.getDamage() * 1.15);
            }
        }
    }
}
