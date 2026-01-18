package me.aic1x.gladiators.kit.impl;

import me.aic1x.gladiators.Gladiators;
import me.aic1x.gladiators.kit.KitManager;
import me.aic1x.gladiators.util.ItemBuilder;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Trident;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.List;

public class Veles extends AbstractKit {
    public Veles(Gladiators plugin, KitManager kitManager) {
        super(plugin, kitManager);
    }

    @Override
    public String getId() {
        return "veles";
    }

    @Override
    public String getDisplayName() {
        return "Veles";
    }

    @Override
    public Material getIcon() {
        return Material.TRIDENT;
    }

    @Override
    public List<String> getSelectionLore() {
        return List.of(
                "§7Gear: Diamond sword, shield, 3 tridents",
                "§7Passive: Speed with tridents, Weakness when empty",
                "§eActive: Tridents apply Slow I, no cooldown"
        );
    }

    @Override
    public List<String> getPassiveInfo() {
        return List.of(
                "Speed I while tridents > 0",
                "Weakness I when tridents = 0 (removed in Sudden Death)"
        );
    }

    @Override
    public List<String> getActiveInfo() {
        return List.of(
                "Trident: 3 throws, Slowness I 1.5s on hit",
                "No global cooldown"
        );
    }

    @Override
    public void apply(Player player) {
        player.getInventory().clear();
        clearArmor(player);

        ItemStack trident = abilityItem(Material.TRIDENT, "§fTrident", "veles-trident",
                List.of("Wirf bis zu 3 Dreizacke"));
        trident.setAmount(3);

        ItemStack shield = new ItemStack(Material.SHIELD);
        ItemStack sword = new ItemBuilder(Material.DIAMOND_SWORD)
                .enchant(org.bukkit.enchantments.Enchantment.UNBREAKING, 3)
                .hideFlags()
                .build();

        ItemStack helmet = new ItemStack(Material.CHAINMAIL_HELMET);
        ItemStack chest = new ItemStack(Material.LEATHER_CHESTPLATE);
        ItemStack leggings = new ItemBuilder(Material.CHAINMAIL_LEGGINGS).color(Color.WHITE).hideFlags().build();
        ItemStack boots = new ItemBuilder(Material.LEATHER_BOOTS).color(Color.WHITE).hideFlags().build();

        player.getInventory().setItem(0, sword);
        player.getInventory().setItem(1, trident);
        player.getInventory().setItemInOffHand(shield);
        player.getInventory().setHelmet(helmet);
        player.getInventory().setChestplate(chest);
        player.getInventory().setLeggings(leggings);
        player.getInventory().setBoots(boots);
        updatePassives(player);
    }

    @Override
    public void remove(Player player) {
        player.removePotionEffect(PotionEffectType.SPEED);
        player.removePotionEffect(PotionEffectType.WEAKNESS);
    }

    @Override
    public void onSuddenDeathChange(Player player, boolean active) {
        updatePassives(player);
    }

    @Override
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || !event.getAction().isRightClick()) {
            return;
        }
        ItemStack item = event.getItem();
        Player player = event.getPlayer();
        if (!isAbility(item, "veles-trident")) {
            return;
        }
        event.setCancelled(true);
        if (item.getAmount() <= 0) {
            player.sendMessage("§7No tridents remaining!");
            updatePassives(player);
            return;
        }
        Trident trident = player.launchProjectile(Trident.class);
        trident.getPersistentDataContainer().set(projectileKey(), org.bukkit.persistence.PersistentDataType.STRING, "veles-trident");
        trident.setPickupStatus(AbstractArrow.PickupStatus.CREATIVE_ONLY);
        trident.setDamage(6.0);
        item.setAmount(item.getAmount() - 1);
        updatePassives(player);
    }

    @Override
    public void onProjectileHit(ProjectileHitEvent event) {
        Projectile projectile = event.getEntity();
        String key = projectile.getPersistentDataContainer().get(projectileKey(), org.bukkit.persistence.PersistentDataType.STRING);
        if (!"veles-trident".equals(key)) {
            return;
        }
        if (!(projectile.getShooter() instanceof Player)) {
            return;
        }
        if (event.getHitEntity() instanceof org.bukkit.entity.LivingEntity living) {
            living.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 30, 0, true, true, true));
        }
        projectile.remove();
    }

    @Override
    public void onSwap(PlayerSwapHandItemsEvent event) {
        updatePassives(event.getPlayer());
    }

    private void updatePassives(Player player) {
        int ammo = countAmmo(player);
        player.removePotionEffect(PotionEffectType.SPEED);
        player.removePotionEffect(PotionEffectType.WEAKNESS);
        if (ammo > 0) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 0, true, false, false));
        } else if (!plugin.isSuddenDeath()) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, Integer.MAX_VALUE, 0, true, false, false));
        }
    }

    private int countAmmo(Player player) {
        int total = 0;
        for (ItemStack stack : player.getInventory().getContents()) {
            if (isAbility(stack, "veles-trident")) {
                total += stack.getAmount();
            }
        }
        return total;
    }
}
