package me.aic1x.gladiators.kit;

import me.aic1x.gladiators.Gladiators;
import me.aic1x.gladiators.kit.impl.*;
import me.aic1x.gladiators.util.CooldownManager;
import me.aic1x.gladiators.util.MessageStyler;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerToggleSprintEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class KitManager implements Listener {
    private final Gladiators plugin;
    private final CooldownManager cooldowns = new CooldownManager();
    private final Map<String, GladiatorKit> kits = new LinkedHashMap<>();
    private final Map<UUID, GladiatorKit> activeKits = new HashMap<>();
    private final Map<UUID, Double> originalMaxHealth = new HashMap<>();
    private static final double KIT_MAX_HEALTH = 40.0;

    public KitManager(Gladiators plugin) {
        this.plugin = plugin;
        register(new Retiarius(plugin, this));
        register(new Secutor(plugin, this));
        register(new Murmillo(plugin, this));
        register(new Dimachaerus(plugin, this));
        register(new Thraex(plugin, this));
        register(new Veles(plugin, this));
        register(new Hoplomachus(plugin, this));
        register(new Sagittarius(plugin, this));
    }

    public Collection<GladiatorKit> getAvailableKits() {
        return new ArrayList<>(kits.values());
    }

    public CooldownManager getCooldowns() {
        return cooldowns;
    }

    private void register(GladiatorKit kit) {
        kits.put(kit.getId(), kit);
    }

    public void handleSuddenDeathChange(boolean active) {
        activeKits.forEach((uuid, kit) -> {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                kit.onSuddenDeathChange(player, active);
                sendInfo(player, kit);
            }
        });
    }

    public GladiatorKit getKit(Player player) {
        return activeKits.get(player.getUniqueId());
    }

    public boolean setKit(Player player, String id) {
        GladiatorKit kit = kits.get(id.toLowerCase());
        if (kit == null) {
            return false;
        }
        GladiatorKit previous = activeKits.put(player.getUniqueId(), kit);
        if (previous != null) {
            previous.remove(player);
        }
        storeOriginalMaxHealth(player);
        applyKitBaseHealth(player);
        kit.apply(player);
        sendInfo(player, kit);
        return true;
    }

    public void clearKit(Player player) {
        GladiatorKit kit = activeKits.remove(player.getUniqueId());
        cooldowns.clear(player);
        resetBaseHealth(player);
        if (kit != null) {
            kit.remove(player);
        }
    }

    public void openKitList(Player player) {
        player.sendMessage(MessageStyler.sectionTitle("Available Kits"));
        kits.values().forEach(kit ->
                player.sendMessage(ChatColor.DARK_GRAY + "• " + ChatColor.AQUA + kit.getId() + ChatColor.GRAY + " (" + kit.getDisplayName() + ")"));
        player.sendMessage(ChatColor.DARK_GRAY + "Use " + ChatColor.YELLOW + "/kit <name>" + ChatColor.DARK_GRAY + " to choose a kit.");
    }

    private void sendInfo(Player player, GladiatorKit kit) {
        player.sendMessage("");
        player.sendMessage(MessageStyler.sectionTitle(kit.getDisplayName()));
        player.sendMessage(ChatColor.GOLD + "Passive");
        kit.getPassiveInfo().forEach(line -> player.sendMessage(ChatColor.DARK_GRAY + "• " + ChatColor.GRAY + line));
        player.sendMessage(ChatColor.GOLD + "Active");
        kit.getActiveInfo().forEach(line -> player.sendMessage(ChatColor.DARK_GRAY + "• " + ChatColor.GRAY + line));
        player.sendMessage(ChatColor.DARK_GRAY + "Sudden Death: " + ChatColor.AQUA + (plugin.isSuddenDeath() ? "Enabled" : "Off"));
        player.sendMessage("");
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        GladiatorKit kit = activeKits.get(event.getPlayer().getUniqueId());
        if (kit != null) {
            kit.onInteract(event);
        }
    }

    @EventHandler
    public void onDamage(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player player) {
            GladiatorKit kit = activeKits.get(player.getUniqueId());
            if (kit != null) {
                kit.onDamage(event);
            }
        }
        if (event.getEntity() instanceof Player player) {
            GladiatorKit kit = activeKits.get(player.getUniqueId());
            if (kit != null) {
                kit.onDamage(event);
            }
        }
    }

    @EventHandler
    public void onProjectileHit(ProjectileHitEvent event) {
        if (event.getEntity().getShooter() instanceof Player player) {
            GladiatorKit kit = activeKits.get(player.getUniqueId());
            if (kit != null) {
                kit.onProjectileHit(event);
            }
        }
    }

    @EventHandler
    public void onInventory(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player player) {
            GladiatorKit kit = activeKits.get(player.getUniqueId());
            if (kit != null) {
                kit.onInventoryClick(event);
            }
        }
    }

    @EventHandler
    public void onSwap(PlayerSwapHandItemsEvent event) {
        GladiatorKit kit = activeKits.get(event.getPlayer().getUniqueId());
        if (kit != null) {
            kit.onSwap(event);
        }
    }

    @EventHandler
    public void onHeld(PlayerItemHeldEvent event) {
        GladiatorKit kit = activeKits.get(event.getPlayer().getUniqueId());
        if (kit != null) {
            kit.onItemHeld(event);
        }
    }

    @EventHandler
    public void onBow(EntityShootBowEvent event) {
        if (event.getEntity() instanceof Player player) {
            GladiatorKit kit = activeKits.get(player.getUniqueId());
            if (kit != null) {
                kit.onBowShot(event);
            }
        }
    }

    @EventHandler
    public void onSprint(PlayerToggleSprintEvent event) {
        GladiatorKit kit = activeKits.get(event.getPlayer().getUniqueId());
        if (kit != null) {
            kit.onSprintToggle(event);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        GladiatorKit kit = activeKits.remove(player.getUniqueId());
        cooldowns.clear(player);
        resetBaseHealth(player);
        if (kit != null) {
            Bukkit.getScheduler().runTask(plugin, () -> kit.remove(player));
        }
    }

    private void storeOriginalMaxHealth(Player player) {
        UUID uuid = player.getUniqueId();
        originalMaxHealth.computeIfAbsent(uuid, id -> {
            AttributeInstance attribute = player.getAttribute(Attribute.MAX_HEALTH);
            if (attribute != null) {
                return attribute.getBaseValue();
            }
            return player.getMaxHealth();
        });
    }

    private void applyKitBaseHealth(Player player) {
        AttributeInstance attribute = player.getAttribute(Attribute.MAX_HEALTH);
        if (attribute == null) {
            return;
        }
        attribute.setBaseValue(KIT_MAX_HEALTH);
        player.setHealth(attribute.getValue());
    }

    private void resetBaseHealth(Player player) {
        UUID uuid = player.getUniqueId();
        AttributeInstance attribute = player.getAttribute(Attribute.MAX_HEALTH);
        Double original = originalMaxHealth.remove(uuid);
        if (attribute == null || original == null) {
            return;
        }
        attribute.setBaseValue(original);
        player.setHealth(Math.min(player.getHealth(), attribute.getValue()));
    }
}
