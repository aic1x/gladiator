package me.aic1x.gladiators.Commands;

import me.aic1x.gladiators.Core.QueueManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class RemovePlayerFromQueueCommand implements CommandExecutor {
    private final QueueManager queueManager;

    public RemovePlayerFromQueueCommand(QueueManager queueManager) {
        this.queueManager = queueManager;
    }

    @Override
    public boolean onCommand(CommandSender commandSender,Command command,String s,String [] strings) {
        if(!(commandSender instanceof Player p)){
            return true;
        }else{
            queueManager.removePlayerFromQueue(p.getUniqueId());
            //p.sendMessage("You are in the queue.");
        }
        return true;

    }
}
