package me.aic1x.gladiators.listener;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.entity.Player;
import java.util.Set;

public class ArenaProtectionListener implements Listener {
    private final Set<String> arenaWorldNames;

    public ArenaProtectionListener(Iterable<String> arenaWorldNames) {
        this.arenaWorldNames = new java.util.HashSet<>();
        for (String name : arenaWorldNames) {
            if (name != null) {
                this.arenaWorldNames.add(name.toLowerCase());
            }
        }
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        if (isArenaWorld(event.getBlock().getWorld().getName())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        if (isArenaWorld(event.getBlock().getWorld().getName())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        if (!isArenaWorld(event.getLocation().getWorld().getName())) return;
        if (event.getSpawnReason() == SpawnReason.CUSTOM) return;
        event.setCancelled(true);
    }

    @EventHandler
    public void onRegain(EntityRegainHealthEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (!isArenaWorld(player.getWorld().getName())) {
            return;
        }
        event.setCancelled(true);
    }

    private boolean isArenaWorld(String name) {
        return name != null && arenaWorldNames.contains(name.toLowerCase());
    }
}
