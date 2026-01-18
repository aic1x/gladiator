package me.aic1x.gladiators.kit.impl;

import me.aic1x.gladiators.Gladiators;
import me.aic1x.gladiators.kit.KitManager;
import me.aic1x.gladiators.util.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerToggleSprintEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.time.Duration;
import java.util.List;

public class Hoplomachus extends AbstractKit {
    public Hoplomachus(Gladiators plugin, KitManager kitManager) {
        super(plugin, kitManager);
    }

    @Override
    public String getId() {
        return "hoplomachus";
    }

    @Override
    public String getDisplayName() {
        return "Hoplomachus";
    }

    @Override
    public Material getIcon() {
        return Material.NETHERITE_HELMET;
    }

    @Override
    public List<String> getSelectionLore() {
        return List.of(
                "§7Gear: Iron sword, shield, plate armor",
                "§7Passive: Resistance I, cannot sprint (Slow I)",
                "§eActive: Turtle Stance for brief heavy protection"
        );
    }

    @Override
    public List<String> getPassiveInfo() {
        return List.of(
                "Permanent Resistance I",
                "Cannot sprint (Slow I)"
        );
    }

    @Override
    public List<String> getActiveInfo() {
        return List.of(
                "Turtle Stance: 3s Resistance III + Slowness IV + Weakness II",
                "Cooldown: 22s (duration -1s in Sudden Death)"
        );
    }

    @Override
    public void apply(Player player) {
        player.getInventory().clear();
        clearArmor(player);

        ItemStack sword = new ItemStack(Material.IRON_SWORD);
        ItemStack shield = new ItemStack(Material.SHIELD);
        ItemStack stance = abilityItem(Material.IRON_BLOCK, "§fTurtle Stance", "hoplomachus-stance",
                List.of("Sneak + right-click to activate"));

        ItemStack helmet = new ItemBuilder(Material.IRON_HELMET).hideFlags().build();
        ItemStack chest = new ItemBuilder(Material.IRON_CHESTPLATE).hideFlags().build();
        ItemStack leggings = new ItemBuilder(Material.CHAINMAIL_LEGGINGS).hideFlags().build();
        ItemStack boots = new ItemBuilder(Material.CHAINMAIL_BOOTS).hideFlags().build();

        player.getInventory().setItem(0, sword);
        player.getInventory().setItemInOffHand(shield);
        player.getInventory().setItem(1, stance);
        player.getInventory().setHelmet(helmet);
        player.getInventory().setChestplate(chest);
        player.getInventory().setLeggings(leggings);
        player.getInventory().setBoots(boots);

        givePotion(player, PotionEffectType.RESISTANCE, 0);
        givePotion(player, PotionEffectType.SLOWNESS, 0);
    }

    @Override
    public void remove(Player player) {
        player.removePotionEffect(PotionEffectType.RESISTANCE);
        player.removePotionEffect(PotionEffectType.SLOWNESS);
    }

    @Override
    public void onSprintToggle(PlayerToggleSprintEvent event) {
        if (event.isSprinting()) {
            event.setCancelled(true);
        }
    }

    @Override
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || !event.getAction().isRightClick()) {
            return;
        }
        Player player = event.getPlayer();
        if (!isAbility(event.getItem(), "hoplomachus-stance")) {
            return;
        }
        if (!player.isSneaking()) {
            player.sendMessage("§7Sneak to activate Turtle Stance.");
            return;
        }
        String key = "hoplomachus-stance";
        Duration cooldown = Duration.ofSeconds(22);
        if (kitManager.getCooldowns().has(player, key)) {
            long remaining = kitManager.getCooldowns().remaining(player, key) / 1000;
            player.sendMessage("§cCooldown: " + remaining + "s");
            return;
        }
        int duration = plugin.isSuddenDeath() ? 40 : 60;
        player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, duration, 2, true, true, true));
        player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, duration, 3, true, true, true));
        player.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, duration, 1, true, true, true));
        kitManager.getCooldowns().set(player, key, cooldown);
        player.sendMessage("§bTurtle Stance activated.");
    }

    @Override
    public void onDamage(EntityDamageByEntityEvent event) {
        if (event.getEntity() instanceof Player player && kitManager.getKit(player) instanceof Hoplomachus) {
            event.setDamage(event.getDamage() * 0.9);
        }
    }
}
