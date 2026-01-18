package me.aic1x.gladiators.Core;

import me.aic1x.gladiators.config.ArenaConfig;
import me.aic1x.gladiators.config.PluginConfig;
import me.aic1x.gladiators.elo.EloService;
import me.aic1x.gladiators.game.Match;
import me.aic1x.gladiators.kit.KitManager;
import me.aic1x.gladiators.util.MessageStyler;
import me.aic1x.gladiators.util.SoundService;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class MatchManager {
    private static final int MIN_KIT_SELECTION_SECONDS = 60;

    private final Plugin plugin;
    private final QueueManager queueManager;
    private final KitManager kitManager;
    private PluginConfig config;
    private final EloService eloService;
    private final SoundService soundService;
    private final Map<UUID, Match> activeMatches = new HashMap<>();
    private final Map<String, Match> arenaAssignments = new ConcurrentHashMap<>();

    public MatchManager(Plugin plugin, QueueManager queueManager, PluginConfig config, EloService eloService, KitManager kitManager, SoundService soundService) {
        this.plugin = plugin;
        this.queueManager = queueManager;
        this.kitManager = kitManager;
        this.config = config;
        this.eloService = eloService;
        this.soundService = soundService;
        this.queueManager.setMatchManager(this);
    }

    public void startNewMatch(QueueManager.ReadyMatch readyMatch) {
        if (readyMatch == null) {
            return;
        }
        reloadConfig();
        UUID p1 = readyMatch.playerOne();
        UUID p2 = readyMatch.playerTwo();
        if (activeMatches.containsKey(p1) || activeMatches.containsKey(p2)) {
            return;
        }

        ArenaConfig arena = selectArena();
        if (arena == null) {
            Bukkit.getPlayer(p1).sendMessage(MessageStyler.prefixed("No free arena is available right now. You remain in the queue."));
            Bukkit.getPlayer(p2).sendMessage(MessageStyler.prefixed("No free arena is available right now. You remain in the queue."));
            queueManager.addPlayerToQueue(p1, readyMatch.queueType());
            queueManager.addPlayerToQueue(p2, readyMatch.queueType());
            return;
        }

        Match match = new Match(
                plugin,
                eloService,
                kitManager,
                arena,
                Math.max(config.kitSelectionSeconds(), MIN_KIT_SELECTION_SECONDS),
                config.fightSeconds(),
                soundService,
                readyMatch.queueType() == QueueType.RANKED,
                p1,
                p2,
                this::finishMatch);
        activeMatches.put(p1, match);
        activeMatches.put(p2, match);
        arenaAssignments.put(arena.worldName(), match);
        match.start();
        Bukkit.getPlayer(p1).sendMessage(MessageStyler.prefixed("Match starting!"));
        Bukkit.getPlayer(p2).sendMessage(MessageStyler.prefixed("Match starting!"));
    }

    private void finishMatch(Match match) {
        activeMatches.entrySet().removeIf(entry -> entry.getValue().equals(match));
        arenaAssignments.entrySet().removeIf(entry -> entry.getValue().equals(match));
    }

    public void reloadConfig() {
        plugin.reloadConfig();
        this.config = new PluginConfig(plugin.getConfig());
    }

    public Match getMatchForPlayer(UUID playerId) {
        return activeMatches.get(playerId);
    }

    public boolean isPlayerInMatch(UUID playerId) {
        return activeMatches.containsKey(playerId);
    }

    private ArenaConfig selectArena() {
        List<ArenaConfig> arenas = config.arenas();
        for (ArenaConfig arena : arenas) {
            if (!arenaAssignments.containsKey(arena.worldName())) {
                return arena;
            }
        }
        return null;
    }
}
