package me.aic1x.gladiators.Commands;

import me.aic1x.gladiators.Core.MatchManager;
import me.aic1x.gladiators.Core.QueueManager;
import me.aic1x.gladiators.Core.QueueType;
import me.aic1x.gladiators.elo.EloService;
import me.aic1x.gladiators.util.MessageStyler;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class GladiatorsCommand implements CommandExecutor, TabCompleter {
    private final QueueManager queueManager;
    private final EloService eloService;
    private final MatchManager matchManager;

    public GladiatorsCommand(QueueManager queueManager, EloService eloService, MatchManager matchManager) {
        this.queueManager = queueManager;
        this.eloService = eloService;
        this.matchManager = matchManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            sendUsage(sender, label);
            return true;
        }

        String subcommand = args[0].toLowerCase();
        switch (subcommand) {
            case "ranked" -> handleRanked(sender);
            case "normal" -> handleNormal(sender);
            case "elo" -> handleElo(sender);
            case "leavequeue", "leave" -> handleLeaveQueue(sender);
            default -> sendUsage(sender, label);
        }
        return true;
    }

    private void handleRanked(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(MessageStyler.prefixed("Only players can join queues.", NamedTextColor.RED));
            return;
        }
        if (matchManager.isPlayerInMatch(player.getUniqueId())) {
            player.sendMessage(MessageStyler.prefixed("You are already in a match.", NamedTextColor.RED));
            return;
        }
        queueManager.addPlayerToQueue(player.getUniqueId(), QueueType.RANKED);
    }

    private void handleNormal(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(MessageStyler.prefixed("Only players can join queues.", NamedTextColor.RED));
            return;
        }
        if (matchManager.isPlayerInMatch(player.getUniqueId())) {
            player.sendMessage(MessageStyler.prefixed("You are already in a match.", NamedTextColor.RED));
            return;
        }
        queueManager.addPlayerToQueue(player.getUniqueId(), QueueType.NORMAL);
    }

    private void handleElo(CommandSender sender) {
        List<Map.Entry<UUID, Integer>> topRatings = eloService.getTopRatings(10);
        if (topRatings.isEmpty()) {
            sender.sendMessage(MessageStyler.prefixed("No Elo data is available yet.", NamedTextColor.GRAY));
            return;
        }

        sender.sendMessage(MessageStyler.prefixed(Component.text("Top 10 Elo Players", NamedTextColor.GOLD, TextDecoration.BOLD)));
        int rank = 1;
        for (Map.Entry<UUID, Integer> entry : topRatings) {
            String name = resolveName(entry.getKey());
            sender.sendMessage(Component.text()
                    .append(Component.text("#" + rank + " ", NamedTextColor.DARK_GRAY))
                    .append(Component.text(name, NamedTextColor.YELLOW))
                    .append(Component.text(" » ", NamedTextColor.DARK_GRAY))
                    .append(Component.text(entry.getValue(), NamedTextColor.GOLD))
            );
            rank++;
        }
    }

    private void handleLeaveQueue(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(MessageStyler.prefixed("Only players can leave queues.", NamedTextColor.RED));
            return;
        }
        queueManager.removePlayerFromQueue(player.getUniqueId());
    }

    private String resolveName(UUID uuid) {
        OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(uuid);
        String name = offlinePlayer.getName();
        return name != null ? name : uuid.toString();
    }

    private void sendUsage(CommandSender sender, String label) {
        sender.sendMessage(MessageStyler.prefixed(Component.text("Usage", NamedTextColor.GOLD, TextDecoration.BOLD)));
        sender.sendMessage(Component.text("/" + label + " ranked", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("/" + label + " normal", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("/" + label + " elo", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text("/" + label + " leavequeue", NamedTextColor.YELLOW));
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            List<String> suggestions = new ArrayList<>();
            String prefix = args[0].toLowerCase();
            if ("ranked".startsWith(prefix)) {
                suggestions.add("ranked");
            }
            if ("normal".startsWith(prefix)) {
                suggestions.add("normal");
            }
            if ("elo".startsWith(prefix)) {
                suggestions.add("elo");
            }
            if ("leavequeue".startsWith(prefix)) {
                suggestions.add("leavequeue");
            }
            return suggestions;
        }
        return List.of();
    }
}
