package me.aic1x.gladiators.Core;

import me.aic1x.gladiators.game.Match;
import me.aic1x.gladiators.config.PluginConfig;
import me.aic1x.gladiators.elo.EloService;
import me.aic1x.gladiators.util.MessageStyler;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class QueueManager {

    private final Map<QueueType, List<QueueEntry>> queues = new EnumMap<>(QueueType.class);
    private final EloService eloService;
    private final int startRange;
    private final int rangeStep;
    private final int expandSeconds;
    private final int maxRange;
    private MatchManager matchManager;

    public QueueManager(EloService eloService, PluginConfig config) {
        this.eloService = eloService;
        this.startRange = config.matchmakingStartRange();
        this.rangeStep = config.matchmakingRangeStep();
        this.expandSeconds = config.matchmakingExpandSeconds();
        this.maxRange = config.matchmakingMaxRange();
        for (QueueType type : QueueType.values()) {
            queues.put(type, new ArrayList<>());
        }
    }

    public void setMatchManager(MatchManager matchManager) {
        this.matchManager = matchManager;
    }

    public void addPlayerToQueue(UUID uuid, QueueType queueType) {
        if (isPlayerInActiveMatch(uuid)) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                player.sendMessage(MessageStyler.prefixed("You cannot join a queue while in an active match."));
            }
            return;
        }
        QueueType currentQueue = getQueueType(uuid);
        if (currentQueue == queueType) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                player.sendMessage(MessageStyler.prefixed("You are already in the " + queueLabel(queueType) + " queue."));
            }
            return;
        }
        removePlayerFromQueue(uuid, false);
        queues.get(queueType).add(new QueueEntry(uuid, System.currentTimeMillis()));
        Player player = Bukkit.getPlayer(uuid);
        if (player != null) {
            if (currentQueue != null) {
                player.sendMessage(MessageStyler.prefixed("Swapped from the " + queueLabel(currentQueue) + " queue to the " + queueLabel(queueType) + " queue."));
            } else {
                player.sendMessage(MessageStyler.prefixed("Joined the " + queueLabel(queueType) + " queue."));
            }
        }
    }

    public void removePlayerFromQueue(UUID uuid) {
        removePlayerFromQueue(uuid, true);
    }

    private void removePlayerFromQueue(UUID uuid, boolean notify) {
        boolean removed = false;
        for (List<QueueEntry> queue : queues.values()) {
            removed |= queue.removeIf(entry -> entry.playerId().equals(uuid));
        }
        if (!notify) {
            return;
        }
        Player player = Bukkit.getPlayer(uuid);
        if (player != null && removed) {
            player.sendMessage(MessageStyler.prefixed("You have been removed from the queue."));
        } else if (player != null) {
            player.sendMessage(MessageStyler.prefixed("You are not currently in a queue."));
        }
    }

    public ReadyMatch pollReadyMatch() {
        ReadyMatch rankedMatch = pollReadyMatch(QueueType.RANKED);
        if (rankedMatch != null) {
            return rankedMatch;
        }
        return pollReadyMatch(QueueType.NORMAL);
    }

    public boolean isPlayerInQueue(UUID uuid) {
        return getQueueType(uuid) != null;
    }

    private ReadyMatch pollReadyMatch(QueueType queueType) {
        if (queueType == QueueType.RANKED) {
            return pollRankedMatch();
        }
        return pollSimpleMatch(queueType);
    }

    public record ReadyMatch(QueueType queueType, UUID playerOne, UUID playerTwo) {
    }

    private boolean isPlayerInActiveMatch(UUID uuid) {
        Match match = matchManager != null ? matchManager.getMatchForPlayer(uuid) : null;
        return match != null;
    }

    private QueueType getQueueType(UUID uuid) {
        return queues.entrySet().stream()
                .filter(entry -> entry.getValue().stream().anyMatch(queueEntry -> queueEntry.playerId().equals(uuid)))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(null);
    }

    private ReadyMatch pollSimpleMatch(QueueType queueType) {
        List<QueueEntry> queue = queues.get(queueType);
        cleanQueue(queue);
        if (queue.size() < 2) {
            return null;
        }
        QueueEntry first = queue.remove(0);
        QueueEntry second = queue.remove(0);
        return new ReadyMatch(queueType, first.playerId(), second.playerId());
    }

    private ReadyMatch pollRankedMatch() {
        List<QueueEntry> queue = queues.get(QueueType.RANKED);
        cleanQueue(queue);
        if (queue.size() < 2) {
            return null;
        }

        long now = System.currentTimeMillis();
        queue.sort(Comparator.comparingLong(QueueEntry::joinedAt));

        QueueEntry bestA = null;
        QueueEntry bestB = null;
        int bestDiff = Integer.MAX_VALUE;

        for (int i = 0; i < queue.size(); i++) {
            QueueEntry entryA = queue.get(i);
            int ratingA = eloService.getRating(entryA.playerId());
            int rangeA = currentRange(now, entryA.joinedAt());
            for (int j = i + 1; j < queue.size(); j++) {
                QueueEntry entryB = queue.get(j);
                int ratingB = eloService.getRating(entryB.playerId());
                int diff = Math.abs(ratingA - ratingB);
                int allowedRange = Math.max(rangeA, currentRange(now, entryB.joinedAt()));
                if (diff <= allowedRange && diff < bestDiff) {
                    bestDiff = diff;
                    bestA = entryA;
                    bestB = entryB;
                }
            }
        }

        if (bestA != null && bestB != null) {
            queue.removeAll(List.of(bestA, bestB));
            return new ReadyMatch(QueueType.RANKED, bestA.playerId(), bestB.playerId());
        }
        return null;
    }

    private int currentRange(long now, long joinedAt) {
        long waitedSeconds = Math.max(0, (now - joinedAt) / 1000);
        long expansions = expandSeconds > 0 ? waitedSeconds / expandSeconds : 0;
        int range = startRange + (int) (expansions * rangeStep);
        return Math.min(range, maxRange);
    }

    private void cleanQueue(List<QueueEntry> queue) {
        queue.removeIf(entry -> !isValidPlayer(entry.playerId()));
    }

    private boolean isValidPlayer(UUID playerId) {
        Player player = Bukkit.getPlayer(playerId);
        if (player == null || !player.isOnline()) {
            return false;
        }
        return !isPlayerInActiveMatch(playerId);
    }

    private String queueLabel(QueueType type) {
        return type.name().toLowerCase();
    }

    private record QueueEntry(UUID playerId, long joinedAt) {}
}
