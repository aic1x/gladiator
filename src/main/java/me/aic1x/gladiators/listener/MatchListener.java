package me.aic1x.gladiators.listener;

import me.aic1x.gladiators.Core.MatchManager;
import me.aic1x.gladiators.game.Match;
import me.aic1x.gladiators.state.MatchState;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.Location;

public class MatchListener implements Listener {
    private final MatchManager matchManager;

    public MatchListener(MatchManager matchManager) {
        this.matchManager = matchManager;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        Match match = matchManager.getMatchForPlayer(player.getUniqueId());
        if (match == null) return;
        if (match.handleKitSelectionClick(event, player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        Match match = matchManager.getMatchForPlayer(player.getUniqueId());
        if (match == null) return;
        match.handleKitInventoryClose(event, player);
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player dead = event.getEntity();
        Match match = matchManager.getMatchForPlayer(dead.getUniqueId());
        if (match == null) return;
        event.setDeathMessage(null);
        event.getDrops().clear();
        event.setKeepInventory(true);
        dead.spigot().respawn();
        match.handlePlayerDeath(dead.getUniqueId());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onLethalDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        Match match = matchManager.getMatchForPlayer(player.getUniqueId());
        if (match == null) return;
        if (match.getState() == MatchState.IDLE || match.getState() == MatchState.ENDED || match.getState() == MatchState.KIT_SELECT) return;
        double finalHealth = player.getHealth() - event.getFinalDamage();
        if (finalHealth > 0) return;
        event.setCancelled(true);
        player.setHealth(player.getMaxHealth());
        match.handlePlayerDefeat(player.getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        Match match = matchManager.getMatchForPlayer(player.getUniqueId());
        if (match == null) return;
        match.handlePlayerQuit(player.getUniqueId());
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        Match match = matchManager.getMatchForPlayer(player.getUniqueId());
        if (match == null) return;
        if (match.getState() != MatchState.KIT_SELECT) return;

        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null) return;
        boolean moved =
                from.getBlockX() != to.getBlockX()
                        || from.getBlockY() != to.getBlockY()
                        || from.getBlockZ() != to.getBlockZ();
        if (moved) {
            event.setTo(new Location(from.getWorld(), from.getX(), from.getY(), from.getZ(), to.getYaw(), to.getPitch()));
        }
    }
}
