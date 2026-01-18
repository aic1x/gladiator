package me.aic1x.gladiators.tasks;

import me.aic1x.gladiators.Core.MatchManager;
import me.aic1x.gladiators.Core.QueueManager;
import org.bukkit.scheduler.BukkitRunnable;

public class QueueTask extends BukkitRunnable {

    private final QueueManager queueManager;
    private final MatchManager matchManager;

    public QueueTask(QueueManager queueManager, MatchManager matchManager) {
        this.queueManager = queueManager;
        this.matchManager = matchManager;
    }

    @Override
    public void run() {
        QueueManager.ReadyMatch readyMatch = queueManager.pollReadyMatch();
        matchManager.startNewMatch(readyMatch);
    }
}
