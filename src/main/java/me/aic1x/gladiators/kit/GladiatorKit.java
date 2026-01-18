package me.aic1x.gladiators.kit;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerToggleSprintEvent;

import java.util.List;

public interface GladiatorKit {
    String getId();

    String getDisplayName();

    Material getIcon();

    /**
     * Short lore shown in the kit selection menu.
     */
    List<String> getSelectionLore();

    List<String> getPassiveInfo();

    List<String> getActiveInfo();

    void apply(Player player);

    void remove(Player player);

    default void onInteract(PlayerInteractEvent event) {
    }

    default void onDamage(EntityDamageByEntityEvent event) {
    }

    default void onProjectileHit(ProjectileHitEvent event) {
    }

    default void onInventoryClick(InventoryClickEvent event) {
    }

    default void onSwap(PlayerSwapHandItemsEvent event) {
    }

    default void onItemHeld(PlayerItemHeldEvent event) {
    }

    default void onSprintToggle(PlayerToggleSprintEvent event) {
    }

    default void onBowShot(EntityShootBowEvent event) {
    }

    default void onSuddenDeathChange(Player player, boolean active) {
    }
}
