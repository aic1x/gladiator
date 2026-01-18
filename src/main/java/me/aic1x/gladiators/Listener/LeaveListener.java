package me.aic1x.gladiators.Listener;

import me.aic1x.gladiators.Core.QueueManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class LeaveListener implements Listener {
    private final QueueManager queueManager;

    public LeaveListener(QueueManager queueManager) {
        this.queueManager = queueManager;
    }

    @EventHandler
    public void leaveListener(PlayerQuitEvent e){
        Player p = e.getPlayer();
        queueManager.removePlayerFromQueue(p.getUniqueId());
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        if (!queueManager.isPlayerInQueue(player.getUniqueId())) {
            return;
        }
        queueManager.removePlayerFromQueue(player.getUniqueId());
    }
}
