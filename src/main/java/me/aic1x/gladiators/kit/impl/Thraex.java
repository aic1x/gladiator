package me.aic1x.gladiators.kit.impl;

import me.aic1x.gladiators.Gladiators;
import me.aic1x.gladiators.kit.GladiatorKit;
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
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class Thraex extends AbstractKit {
    private final Map<UUID, Integer> hitCounter = new HashMap<>();

    public Thraex(Gladiators plugin, KitManager kitManager) {
        super(plugin, kitManager);
    }

    @Override
    public String getId() {
        return "thraex";
    }

    @Override
    public String getDisplayName() {
        return "Thraex";
    }

    @Override
    public Material getIcon() {
        return Material.GOLDEN_SWORD;
    }

    @Override
    public List<String> getSelectionLore() {
        return List.of(
                "§7Gear: Curved sword + shield",
                "§7Passive: -30% root/slow duration, bleed every 3rd/2nd hit",
                "§eActive: Shield Bash short stun + damage"
        );
    }

    @Override
    public List<String> getPassiveInfo() {
        return List.of(
                "Leg guard: -30% slowness/root duration",
                "Every 3rd hit → 0.5 heart bleed (every 2nd in Sudden Death)"
        );
    }

    @Override
    public List<String> getActiveInfo() {
        return List.of(
                "Shield Bash: short stun + light damage",
                "Cooldown: 13s"
        );
    }

    @Override
    public void apply(Player player) {
        player.getInventory().clear();
        clearArmor(player);

        ItemStack sword = new ItemBuilder(Material.IRON_SWORD)
                .enchant(Enchantment.SHARPNESS, 1)
                .name("§6Curved Sword")
                .hideFlags()
                .build();
        ItemStack shield = new ItemStack(Material.SHIELD);
        ItemStack bash = abilityItem(Material.PRISMARINE_SHARD, "§fShield Bash", "thraex-bash",
                List.of("Stun 0.5s + light damage"));

        ItemStack chest = new ItemStack(Material.CHAINMAIL_CHESTPLATE);
        ItemStack leggings = new ItemBuilder(Material.CHAINMAIL_LEGGINGS).color(Color.ORANGE).hideFlags().build();
        ItemStack boots = new ItemBuilder(Material.LEATHER_BOOTS).color(Color.ORANGE).hideFlags().build();

        player.getInventory().setItem(0, sword);
        player.getInventory().setItemInOffHand(shield);
        player.getInventory().setItem(1, bash);
        player.getInventory().setChestplate(chest);
        player.getInventory().setLeggings(leggings);
        player.getInventory().setBoots(boots);
    }

    @Override
    public void remove(Player player) {
        hitCounter.remove(player.getUniqueId());
    }

    @Override
    public void onInteract(PlayerInteractEvent event) {
        if (!event.getAction().isRightClick()) {
            return;
        }
        Player player = event.getPlayer();
        String key = "thraex-bash";
        boolean usingAbility = false;
        if (event.getHand() == EquipmentSlot.HAND) {
            usingAbility = isAbility(event.getItem(), key);
        } else if (event.getHand() == EquipmentSlot.OFF_HAND) {
            usingAbility = isAbility(player.getInventory().getItemInMainHand(), key);
        }
        if (!usingAbility) {
            return;
        }
        if (kitManager.getCooldowns().has(player, key)) {
            long remaining = kitManager.getCooldowns().remaining(player, key) / 1000;
            player.sendMessage("§cCooldown: " + remaining + "s");
            return;
        }
        if (!hasShieldEquipped(player)) {
            player.sendMessage("§7You need a shield equipped to use the bash.");
            return;
        }
        LivingEntity target = targetedEntity(player, 3);
        if (target == null) {
            player.sendMessage("§7No target in sight.");
            return;
        }
        target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 10, 9, true, true, true));
        target.damage(1.0, player);
        kitManager.getCooldowns().set(player, key, Duration.ofSeconds(13));
        player.sendMessage("§aShield Bash landed!");
    }

    @Override
    public void onDamage(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player attacker && kitManager.getKit(attacker) instanceof Thraex) {
            int required = plugin.isSuddenDeath() ? 2 : 3;
            int count = hitCounter.getOrDefault(attacker.getUniqueId(), 0) + 1;
            if (count >= required && event.getEntity() instanceof LivingEntity target) {
                hitCounter.put(attacker.getUniqueId(), 0);
                plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                    if (!target.isDead()) {
                        target.damage(1.0, attacker);
                        target.sendMessage("§cYou are bleeding!");
                    }
                }, 20L);
                attacker.sendMessage("§cBleed triggered!");
            } else {
                hitCounter.put(attacker.getUniqueId(), count);
            }
        }
    }

    public double reduceDuration(double base) {
        return base * 0.7;
    }

    private boolean hasShieldEquipped(Player player) {
        ItemStack offHand = player.getInventory().getItemInOffHand();
        return offHand != null && offHand.getType() == Material.SHIELD;
    }

    private LivingEntity targetedEntity(Player player, double range) {
        RayTraceResult result = player.rayTraceEntities((int)range);
        if (result != null && result.getHitEntity() instanceof LivingEntity living) {
            if (!living.getUniqueId().equals(player.getUniqueId())) {
                return living;
            }
        }
        for (Entity entity : player.getNearbyEntities(range, range, range)) {
            if (entity instanceof LivingEntity living && player.hasLineOfSight(entity)) {
                return living;
            }
        }
        return null;
    }
}
