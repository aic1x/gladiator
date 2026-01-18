package me.aic1x.gladiators.kit.impl;

import me.aic1x.gladiators.Gladiators;
import me.aic1x.gladiators.kit.GladiatorKit;
import me.aic1x.gladiators.kit.KitManager;
import me.aic1x.gladiators.kit.impl.Secutor;
import me.aic1x.gladiators.kit.impl.Thraex;
import me.aic1x.gladiators.util.ItemBuilder;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Snowball;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.time.Duration;
import java.util.*;

public class Retiarius extends AbstractKit {
    private final Map<UUID, UUID> activeProjectiles = new HashMap<>();

    public Retiarius(Gladiators plugin, KitManager kitManager) {
        super(plugin, kitManager);
    }

    @Override
    public String getId() {
        return "retiarius";
    }

    @Override
    public String getDisplayName() {
        return "Retiarius";
    }

    @Override
    public Material getIcon() {
        return Material.TRIDENT;
    }

    @Override
    public List<String> getSelectionLore() {
        return List.of(
                "§7Gear: Trident, net",
                "§7Passive: Speed I, no shields, light armor",
                "§eActive: Throw a net to root and slow"
        );
    }

    @Override
    public List<String> getPassiveInfo() {
        return List.of(
                "Permanent Speed I",
                "Shields are removed",
                "Light armor"
        );
    }

    @Override
    public List<String> getActiveInfo() {
        return List.of(
                "Net toss: Root 1.5s, then Slow I for 2s",
                "Cooldown: 16s on hit, 10s on miss",
                "Sudden Death: Root only 1.0s"
        );
    }

    @Override
    public void apply(Player player) {
        player.getInventory().clear();
        clearArmor(player);

        ItemStack trident = new ItemBuilder(Material.TRIDENT)
                .enchant(Enchantment.UNBREAKING, 3)
                .name("§bTrident")
                .hideFlags()
                .build();

        ItemStack net = abilityItem(Material.SNOWBALL, "§fNet", "retiarius-net",
                List.of("Throw a net to root opponents."));

        ItemStack chest = new ItemBuilder(Material.LEATHER_CHESTPLATE).color(Color.RED).hideFlags().build();
        ItemStack boots = new ItemBuilder(Material.LEATHER_BOOTS).color(Color.RED).hideFlags().build();

        player.getInventory().setItem(0, trident);
        player.getInventory().setItem(1, net);
        player.getInventory().setChestplate(chest);
        player.getInventory().setBoots(boots);

        givePotion(player, PotionEffectType.SPEED, 0);
        purgeShield(player);
    }

    @Override
    public void remove(Player player) {
        player.removePotionEffect(PotionEffectType.SPEED);
        activeProjectiles.values().removeIf(uuid -> uuid.equals(player.getUniqueId()));
    }

    @Override
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        ItemStack item = event.getItem();
        Player player = event.getPlayer();
        if (isAbility(item, "retiarius-net")) {
            event.setCancelled(true);
            String key = "retiarius-net";
            if (kitManager.getCooldowns().has(player, key)) {
                long remaining = kitManager.getCooldowns().remaining(player, key) / 1000;
                player.sendMessage("§cCooldown: " + remaining + "s");
                return;
            }
            Snowball snowball = player.launchProjectile(Snowball.class);
            snowball.getPersistentDataContainer().set(projectileKey(), org.bukkit.persistence.PersistentDataType.STRING, key);
            snowball.setVelocity(player.getLocation().getDirection().multiply(1.1));
            activeProjectiles.put(snowball.getUniqueId(), player.getUniqueId());
            player.sendMessage("§bNet cast!");
        }
    }

    @Override
    public void onProjectileHit(ProjectileHitEvent event) {
        Projectile projectile = event.getEntity();
        String marker = projectile.getPersistentDataContainer().get(projectileKey(), org.bukkit.persistence.PersistentDataType.STRING);
        if (!"retiarius-net".equals(marker)) {
            return;
        }
        UUID owner = activeProjectiles.remove(projectile.getUniqueId());
        if (!(owner != null && projectile.getShooter() instanceof Player shooter && shooter.getUniqueId().equals(owner))) {
            return;
        }

        boolean hitPlayer = event.getHitEntity() instanceof Player target;
        Duration cooldown = Duration.ofSeconds(hitPlayer ? 16 : 10);
        kitManager.getCooldowns().set(shooter, "retiarius-net", cooldown);

        if (hitPlayer) {
            applyRoot(shooter, (Player) event.getHitEntity());
        }
    }

    @Override
    public void onInventoryClick(InventoryClickEvent event) {
        purgeShield((Player) event.getWhoClicked());
    }

    @Override
    public void onSwap(PlayerSwapHandItemsEvent event) {
        purgeShield(event.getPlayer());
    }

    @Override
    public void onItemHeld(PlayerItemHeldEvent event) {
        purgeShield(event.getPlayer());
    }

    @Override
    public void onDamage(EntityDamageByEntityEvent event) {
        Player retiarius = null;
        if (event.getDamager() instanceof Player player && kitManager.getKit(player) == this) {
            retiarius = player;
        } else if (event.getEntity() instanceof Player player && kitManager.getKit(player) == this) {
            retiarius = player;
        }
        purgeShield(retiarius);
    }

    private void applyRoot(Player shooter, Player target) {
        int baseRoot = plugin.isSuddenDeath() ? 20 : 30;
        int after = 40;
        GladiatorKit targetKit = kitManager.getKit(target);
        double modifier = 1.0;
        if (targetKit instanceof Secutor) {
            modifier *= 0.5;
        }
        if (targetKit instanceof Thraex) {
            modifier *= 0.7;
        }

        int rootTicks = Math.max(10, (int) Math.round(baseRoot * modifier));
        int afterTicks = Math.max(10, (int) Math.round(after * modifier));

        target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, rootTicks, 9, true, true, true));
        target.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, rootTicks, 249, true, true, true));

        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            target.removePotionEffect(PotionEffectType.JUMP_BOOST);
            target.removePotionEffect(PotionEffectType.SLOWNESS);
            target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, afterTicks, 0, true, true, true));
            if (targetKit instanceof Secutor) {
                target.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 40, 0, true, true, true));
            }
        }, rootTicks);
        shooter.sendMessage("§aNet hit: " + target.getName());
    }

    private void purgeShield(Player player) {
        if (player == null) {
            return;
        }
        ItemStack main = player.getInventory().getItemInMainHand();
        if (main.getType() == Material.SHIELD) {
            player.getInventory().setItemInMainHand(new ItemStack(Material.AIR));
        }
        ItemStack off = player.getInventory().getItemInOffHand();
        if (off.getType() == Material.SHIELD) {
            player.getInventory().setItemInOffHand(new ItemStack(Material.AIR));
        }
        player.getInventory().remove(Material.SHIELD);
    }
}
