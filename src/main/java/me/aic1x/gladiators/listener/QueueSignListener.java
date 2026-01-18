package me.aic1x.gladiators.listener;

import me.aic1x.gladiators.Core.QueueManager;
import me.aic1x.gladiators.Core.QueueType;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.block.sign.Side;
import org.bukkit.block.sign.SignSide;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

public class QueueSignListener implements Listener {
    private final QueueManager queueManager;

    public QueueSignListener(QueueManager queueManager) {
        this.queueManager = queueManager;
    }

    @EventHandler
    public void onSignInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Block block = event.getClickedBlock();
        if (!(block != null && block.getState() instanceof Sign sign)) {
            return;
        }

        Player player = event.getPlayer();
        QueueType queueType = resolveQueueType(sign);
        if (queueType == null) {
            return;
        }

        event.setCancelled(true);
        queueManager.addPlayerToQueue(player.getUniqueId(), queueType);
    }

    private QueueType resolveQueueType(Sign sign) {
        SignSide front = sign.getSide(Side.FRONT);
        for (var line : front.lines()) {
            String content = PlainTextComponentSerializer.plainText().serialize(line).trim();
            if (content.equalsIgnoreCase("ranked")) {
                return QueueType.RANKED;
            }
            if (content.equalsIgnoreCase("normal")) {
                return QueueType.NORMAL;
            }
        }
        return null;
    }
}
