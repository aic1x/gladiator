package me.aic1x.gladiators.Commands;

import me.aic1x.gladiators.Core.MatchManager;
import me.aic1x.gladiators.Core.QueueManager;
import me.aic1x.gladiators.Core.QueueType;
import me.aic1x.gladiators.util.MessageStyler;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class AddPlayerToQueueCommand implements CommandExecutor {
    private final QueueManager queueManager;
    private final MatchManager matchManager;

    public AddPlayerToQueueCommand(QueueManager queueManager, MatchManager matchManager) {
        this.queueManager = queueManager;
        this.matchManager = matchManager;
    }

    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String s,  String [] strings) {
        if(!(commandSender instanceof Player p)){
            return true;
        }else{
            if (matchManager.isPlayerInMatch(p.getUniqueId())) {
                p.sendMessage(MessageStyler.prefixed("You are already in a match and cannot join the queue."));
                return true;
            }
            queueManager.addPlayerToQueue(p.getUniqueId(), QueueType.RANKED);
            //p.sendMessage("You are in the queue.");
        }
        return true;
    }
}
