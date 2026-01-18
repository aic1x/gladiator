package me.aic1x.gladiators.kit.impl;

import me.aic1x.gladiators.Gladiators;
import me.aic1x.gladiators.kit.KitManager;
import me.aic1x.gladiators.util.ItemBuilder;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class Sagittarius extends AbstractKit {
    private final Set<UUID> aimedReady = new HashSet<>();
    private final Set<UUID> channeling = new HashSet<>();

    public Sagittarius(Gladiators plugin, KitManager kitManager) {
        super(plugin, kitManager);
    }

    @Override
    public String getId() {
        return "sagittarius";
    }

    @Override
    public String getDisplayName() {
        return "Sagittarius";
    }

    @Override
    public Material getIcon() {
        return Material.BOW;
    }

    @Override
    public List<String> getSelectionLore() {
        return List.of(
                "§7Gear: Infinity bow, wooden sword, arrow",
                "§7Passive: Bonus damage at range, Weakness in melee",
                "§eActive: Aimed Shot after 1.2s powerful arrow"
        );
    }

    @Override
    public List<String> getPassiveInfo() {
        return List.of(
                "Bonus arrow damage beyond 6 blocks",
                "In melee: Weakness I"
        );
    }

    @Override
    public List<String> getActiveInfo() {
        return List.of(
                "Aimed Shot: aim 1.2s, next arrow +2 hearts/pierce",
                "Cooldown: 16s",
                "Sudden Death: +3 arrows"
        );
    }

    @Override
    public void apply(Player player) {
        player.getInventory().clear();
        clearArmor(player);

        ItemStack bow = new ItemBuilder(Material.BOW)
                .enchant(Enchantment.POWER, 1)
                .enchant(Enchantment.INFINITY, 1)
                .enchant(Enchantment.UNBREAKING, 3)
                .name("§bEndless War Bow")
                .hideFlags()
                .build();
        ItemStack sword = new ItemStack(Material.WOODEN_SWORD);
        ItemStack aimed = abilityItem(Material.PRISMARINE_CRYSTALS, "§fAimed Shot", "sagittarius-aim",
                List.of("Keep your distance, then fire!"));

        ItemStack arrows = new ItemStack(Material.ARROW, plugin.isSuddenDeath() ? 4 : 1);

        ItemStack helmet = new ItemBuilder(Material.LEATHER_HELMET).color(Color.BLUE).hideFlags().build();
        ItemStack chest = new ItemStack(Material.CHAINMAIL_CHESTPLATE);
        ItemStack legs = new ItemBuilder(Material.LEATHER_LEGGINGS).color(Color.BLUE).hideFlags().build();
        ItemStack boots = new ItemBuilder(Material.CHAINMAIL_BOOTS).hideFlags().build();

        player.getInventory().setItem(0, bow);
        player.getInventory().setItem(1, sword);
        player.getInventory().setItem(2, aimed);
        player.getInventory().setItem(9, arrows);
        player.getInventory().setHelmet(helmet);
        player.getInventory().setChestplate(chest);
        player.getInventory().setLeggings(legs);
        player.getInventory().setBoots(boots);
    }

    @Override
    public void remove(Player player) {
        aimedReady.remove(player.getUniqueId());
        channeling.remove(player.getUniqueId());
    }

    @Override
    public void onSuddenDeathChange(Player player, boolean active) {
        if (active) {
            player.getInventory().addItem(new ItemStack(Material.ARROW, 3));
        }
    }

    @Override
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || !event.getAction().isRightClick()) {
            return;
        }
        if (!isAbility(event.getItem(), "sagittarius-aim")) {
            return;
        }
        Player player = event.getPlayer();
        String key = "sagittarius-aim";
        if (kitManager.getCooldowns().has(player, key)) {
            long remaining = kitManager.getCooldowns().remaining(player, key) / 1000;
            player.sendMessage("§cCooldown: " + remaining + "s");
            return;
        }
        channeling.add(player.getUniqueId());
        player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 24, 1, true, true, true));
        player.sendMessage("§7Aiming...");
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            channeling.remove(player.getUniqueId());
            aimedReady.add(player.getUniqueId());
            player.sendMessage("§aAimed Shot ready!");
        }, 24L);
        kitManager.getCooldowns().set(player, key, Duration.ofSeconds(16));
    }

    @Override
    public void onBowShot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (aimedReady.remove(player.getUniqueId())) {
            event.getProjectile().getPersistentDataContainer().set(projectileKey(), org.bukkit.persistence.PersistentDataType.STRING, "sagittarius-aimed");
            player.sendMessage("§bAimed arrow fired!");
        }
    }

    @Override
    public void onDamage(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Arrow arrow && arrow.getShooter() instanceof Player shooter && kitManager.getKit(shooter) instanceof Sagittarius) {
            double distance = arrow.getLocation().distance(event.getEntity().getLocation());
            if (distance > 6) {
                event.setDamage(event.getDamage() + 2.0);
            } else {
                shooter.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 40, 0, true, true, true));
            }
            String key = arrow.getPersistentDataContainer().get(projectileKey(), org.bukkit.persistence.PersistentDataType.STRING);
            if ("sagittarius-aimed".equals(key)) {
                event.setDamage(event.getDamage() + 4.0);
            }
        }
        if (event.getDamager() instanceof Player player && kitManager.getKit(player) instanceof Sagittarius && !(event.getDamager() instanceof Arrow)) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 60, 0, true, true, true));
        }
    }
}
