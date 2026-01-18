package me.aic1x.gladiators.game;

import me.aic1x.gladiators.config.ArenaConfig;
import me.aic1x.gladiators.config.RavagerConfig;
import me.aic1x.gladiators.config.SandCollapseConfig;
import me.aic1x.gladiators.elo.EloService;
import me.aic1x.gladiators.elo.PlayerStats;
import me.aic1x.gladiators.kit.GladiatorKit;
import me.aic1x.gladiators.kit.KitManager;
import me.aic1x.gladiators.kit.impl.Dimachaerus;
import me.aic1x.gladiators.kit.impl.Hoplomachus;
import me.aic1x.gladiators.kit.impl.Murmillo;
import me.aic1x.gladiators.kit.impl.Retiarius;
import me.aic1x.gladiators.kit.impl.Sagittarius;
import me.aic1x.gladiators.kit.impl.Secutor;
import me.aic1x.gladiators.kit.impl.Thraex;
import me.aic1x.gladiators.kit.impl.Veles;
import me.aic1x.gladiators.util.SoundService;
import me.aic1x.gladiators.util.SoundService.GoatHorn;
import me.aic1x.gladiators.state.MatchState;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Ravager;
import org.bukkit.GameMode;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.DisplaySlot;
import io.papermc.paper.scoreboard.numbers.NumberFormat;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.concurrent.ThreadLocalRandom;

public class Match {
    private static final int READY_UP_FINISH_SECONDS = 5;

    private final Plugin plugin;
    private final EloService eloService;
    private final KitManager kitManager;
    private List<GladiatorKit> availableKits;
    private final NamespacedKey kitKey;
    private final List<Location> arenaSpawns;
    private final SandCollapseConfig sandCollapseConfig;
    private final RavagerConfig ravagerConfig;
    private final int kitSeconds;
    private final int fightSeconds;
    private final SoundService soundService;
    private final boolean rated;
    private final Consumer<Match> finishCallback;

    private final Map<UUID, PlayerSnapshot> snapshots = new HashMap<>();
    private final Map<UUID, Objective> objectives = new HashMap<>();
    private final Map<UUID, Inventory> kitInventories = new HashMap<>();
    private final Player playerA;
    private final Player playerB;
    private MatchState state = MatchState.IDLE;
    private final Map<UUID, String> selectedKits = new HashMap<>();
    private int round = 0;
    private int winsA = 0;
    private int winsB = 0;

    private BossBar bossBar;
    private BukkitTask kitTask;
    private BukkitTask fightTask;
    private BukkitTask scoreboardTask;
    private BukkitTask sandCollapseTask;
    private BukkitTask ravagerRespawnTask;
    private final List<UUID> ravagers = new ArrayList<>();
    private final NamespacedKey abilityKey;
    private final NamespacedKey bandageKey;
    private int kitSelectionRemaining;
    private int kitCountdownTotal;
    private boolean kitCountdownAccelerated;

    public Match(Plugin plugin,
                 EloService eloService,
                 KitManager kitManager,
                 ArenaConfig arenaConfig,
                 int kitSeconds,
                 int fightSeconds,
                 SoundService soundService,
                 boolean rated,
                 UUID p1,
                 UUID p2,
                 Consumer<Match> finishCallback) {
        this.plugin = plugin;
        this.eloService = eloService;
        this.kitManager = kitManager;
        this.arenaSpawns = arenaConfig.spawnpoints();
        this.sandCollapseConfig = arenaConfig.sandCollapse();
        this.ravagerConfig = arenaConfig.ravagers();
        this.kitSeconds = kitSeconds;
        this.fightSeconds = fightSeconds;
        this.soundService = soundService;
        this.rated = rated;
        this.playerA = Bukkit.getPlayer(p1);
        this.playerB = Bukkit.getPlayer(p2);
        this.finishCallback = finishCallback;
        this.availableKits = new ArrayList<>(kitManager.getAvailableKits());
        this.kitKey = new NamespacedKey(plugin, "match-kit");
        this.abilityKey = new NamespacedKey(plugin, "ability");
        this.bandageKey = new NamespacedKey(plugin, "healing-bandage");
    }

    public void start() {
        if (playerA == null || playerB == null) return;
        captureSnapshot(playerA);
        captureSnapshot(playerB);
        nextRound();
    }

    private void nextRound() {
        round++;
        stopHazards();
        clearKits();
        resetPlayers(playerA);
        resetPlayers(playerB);
        setupScoreboards();
        teleportPlayers();
        refreshAvailableKits();
        selectedKits.clear();
        state = MatchState.KIT_SELECT;
        openKitSelection();
        startKitCountdown();
    }

    private void teleportPlayers() {
        if (arenaSpawns.size() >= 2) {
            playerA.teleport(arenaSpawns.get(0));
            playerB.teleport(arenaSpawns.get(1));
        }
    }

    private void refreshAvailableKits() {
        availableKits = new ArrayList<>(kitManager.getAvailableKits());
    }

    private ItemStack createKitIcon(GladiatorKit kit) {
        ItemStack iconItem = new ItemStack(kit.getIcon());
        ItemMeta meta = iconItem.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.AQUA + kit.getDisplayName());
            meta.setLore(kit.getSelectionLore());
            meta.getPersistentDataContainer().set(kitKey, PersistentDataType.STRING, kit.getId());
            iconItem.setItemMeta(meta);
        }
        return iconItem;
    }

    private Inventory createKitInventoryFor(Player opponent, int size) {
        Inventory inventory = Bukkit.createInventory(null, size, ChatColor.DARK_GREEN + "Kit Selection");
        availableKits.forEach(kit -> inventory.addItem(createKitIcon(kit)));
        inventory.setItem(size - 1, createOpponentHead(opponent));
        return inventory;
    }

    private ItemStack createOpponentHead(Player opponent) {
        ItemStack head = new ItemStack(org.bukkit.Material.PLAYER_HEAD);
        if (opponent == null) {
            return head;
        }
        SkullMeta meta = (SkullMeta) head.getItemMeta();
        if (meta != null) {
            meta.setOwningPlayer(opponent);
            meta.setDisplayName(ChatColor.GOLD + "Opponent: " + opponent.getName());
            meta.setLore(opponentHeadLore(opponent));
            head.setItemMeta(meta);
        }
        return head;
    }

    private List<String> opponentHeadLore(Player opponent) {
        List<String> lore = new ArrayList<>();
        int elo = eloService.getRating(opponent.getUniqueId());
        PlayerStats stats = eloService.getStats(opponent.getUniqueId());
        lore.add(ChatColor.YELLOW + "Elo: " + ChatColor.WHITE + elo);
        lore.add(ChatColor.GREEN + "Record: " + ChatColor.WHITE + stats.getWins() + ChatColor.GRAY + " / " + ChatColor.WHITE + stats.getLosses());
        lore.add(ChatColor.AQUA + "Most played: " + ChatColor.WHITE + mostPlayedKitName(stats));
        return lore;
    }

    private String mostPlayedKitName(PlayerStats stats) {
        Optional<String> mostPlayed = stats.getMostPlayedKitId();
        if (mostPlayed.isEmpty()) {
            return "No data";
        }
        GladiatorKit kit = findKitById(mostPlayed.get());
        return kit != null ? kit.getDisplayName() : mostPlayed.get();
    }

    private void openKitSelection() {
        if (availableKits.isEmpty()) {
            broadcast(ChatColor.RED + "No kits are currently configured.");
            cancelMatch();
            return;
        }
        int totalItems = availableKits.size() + 1;
        int rows = (int) Math.ceil(totalItems / 9.0);
        int size = Math.max(9, rows * 9);
        kitInventories.clear();
        Inventory inventoryA = createKitInventoryFor(playerB, size);
        Inventory inventoryB = createKitInventoryFor(playerA, size);
        if (playerA != null) {
            kitInventories.put(playerA.getUniqueId(), inventoryA);
            playerA.openInventory(inventoryA);
        }
        if (playerB != null) {
            kitInventories.put(playerB.getUniqueId(), inventoryB);
            playerB.openInventory(inventoryB);
        }
        playerA.sendMessage(ChatColor.YELLOW + "Pick a kit! " + kitSeconds + " seconds to choose.");
        playerB.sendMessage(ChatColor.YELLOW + "Pick a kit! " + kitSeconds + " seconds to choose.");
    }

    private void startKitCountdown() {
        kitSelectionRemaining = kitSeconds;
        kitCountdownTotal = kitSeconds;
        kitCountdownAccelerated = false;
        startBossBar(ChatColor.GREEN + "Kit Selection", BarColor.GREEN, kitCountdownTotal);
        kitTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (state != MatchState.KIT_SELECT) {
                    cancel();
                    return;
                }
                updateBossBar(ChatColor.GREEN + "Kit Selection: " + kitSelectionRemaining + "s", kitCountdownTotal, kitSelectionRemaining);
                if (kitSelectionRemaining <= 0) {
                    beginFight();
                    cancel();
                    return;
                }
                kitSelectionRemaining--;
            }
        }.runTaskTimer(plugin, 20, 20);
    }

    public void handleKitInventoryClose(InventoryCloseEvent event, Player player) {
        if (state != MatchState.KIT_SELECT) return;
        Inventory inventory = kitInventories.get(player.getUniqueId());
        if (inventory == null || !event.getInventory().equals(inventory)) return;
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (state == MatchState.KIT_SELECT) {
                player.openInventory(inventory);
            }
        });
    }

    public boolean handleKitSelectionClick(org.bukkit.event.inventory.InventoryClickEvent event, Player player) {
        if (event.getClickedInventory() == null || !event.getView().getTitle().contains("Kit Selection")) return false;
        if (state != MatchState.KIT_SELECT) return true;
        Inventory inventory = kitInventories.get(player.getUniqueId());
        if (inventory == null || !event.getInventory().equals(inventory)) return true;
        if (event.getCurrentItem() == null) return true;
        ItemMeta meta = event.getCurrentItem().getItemMeta();
        if (meta == null) return true;
        String kitId = meta.getPersistentDataContainer().get(kitKey, PersistentDataType.STRING);
        Optional<GladiatorKit> chosen = availableKits.stream()
                .filter(k -> k.getId().equalsIgnoreCase(kitId))
                .findFirst();
        if (chosen.isEmpty()) return true;
        selectedKits.put(player.getUniqueId(), chosen.get().getId());
        player.sendMessage(ChatColor.GREEN + "Kit selected: " + chosen.get().getDisplayName());
        maybeAccelerateKitCountdown();
        return true;
    }

    private void maybeAccelerateKitCountdown() {
        if (kitCountdownAccelerated || state != MatchState.KIT_SELECT) {
            return;
        }
        if (bothPlayersSelectedKits() && kitSelectionRemaining > READY_UP_FINISH_SECONDS) {
            kitSelectionRemaining = READY_UP_FINISH_SECONDS;
            kitCountdownTotal = READY_UP_FINISH_SECONDS;
            kitCountdownAccelerated = true;
            broadcast(ChatColor.YELLOW + "Beide Spieler haben ihr Kit gewählt. Kampf startet in " + READY_UP_FINISH_SECONDS + " Sekunden.");
            updateBossBar(ChatColor.GREEN + "Kit Selection: " + kitSelectionRemaining + "s", kitCountdownTotal, kitSelectionRemaining);
        }
    }

    private boolean bothPlayersSelectedKits() {
        return playerA != null && playerB != null
                && selectedKits.containsKey(playerA.getUniqueId())
                && selectedKits.containsKey(playerB.getUniqueId());
    }

    private void beginFight() {
        state = MatchState.FIGHTING;
        cancelTask(kitTask);
        playerA.closeInventory();
        playerB.closeInventory();
        kitInventories.clear();
        soundService.playHorn(GoatHorn.SEEK, playerA, playerB);
        equipPlayer(playerA, resolveKitChoice(playerA, selectedKits.get(playerA.getUniqueId())));
        equipPlayer(playerB, resolveKitChoice(playerB, selectedKits.get(playerB.getUniqueId())));
        broadcast(ChatColor.GOLD + "Kampf startet! " + fightSeconds + " Sekunden.");
        startBossBar(ChatColor.GOLD + "Kampf", BarColor.YELLOW, fightSeconds);
        fightTask = new BukkitRunnable() {
            int remaining = fightSeconds;
            @Override
            public void run() {
                if (state != MatchState.FIGHTING) {
                    cancel();
                    return;
                }
                updateBossBar(ChatColor.GOLD + "Kampf: " + remaining + "s", fightSeconds, remaining);
                if (remaining <= 0) {
                    startSuddenDeath();
                    cancel();
                    return;
                }
                remaining--;
            }
        }.runTaskTimer(plugin, 20, 20);
    }

    private String defaultKitId() {
        return availableKits.isEmpty() ? "" : availableKits.get(0).getId();
    }

    private String resolveKitChoice(Player player, String chosenId) {
        if (chosenId != null && !chosenId.isEmpty()) {
            return chosenId;
        }
        String randomKit = pickRandomKitId();
        notifyRandomKit(player, randomKit);
        return randomKit;
    }

    private String pickRandomKitId() {
        if (availableKits.isEmpty()) {
            return defaultKitId();
        }
        return availableKits.get(ThreadLocalRandom.current().nextInt(availableKits.size())).getId();
    }

    private void notifyRandomKit(Player player, String kitId) {
        if (player == null) {
            return;
        }
        GladiatorKit kit = findKitById(kitId);
        String kitName = kit != null ? kit.getDisplayName() : kitId;
        player.sendMessage(ChatColor.YELLOW + "No kit selected. Randomly choosing: " + ChatColor.AQUA + kitName);
    }

    private GladiatorKit findKitById(String kitId) {
        if (kitId == null) {
            return null;
        }
        return availableKits.stream()
                .filter(kit -> kit.getId().equalsIgnoreCase(kitId))
                .findFirst()
                .orElse(null);
    }

    private void equipPlayer(Player player, String kitId) {
        if (player == null) return;
        String targetId = kitId != null && !kitId.isEmpty() ? kitId : defaultKitId();
        if (!kitManager.setKit(player, targetId)) {
            targetId = defaultKitId();
            kitManager.setKit(player, targetId);
        }
        recordKitUsage(player, targetId);
        giveHealingBandage(player);
    }

    private void recordKitUsage(Player player, String kitId) {
        if (player == null || kitId == null || kitId.isEmpty()) {
            return;
        }
        eloService.recordKitUsage(player.getUniqueId(), kitId);
    }

    private void startSuddenDeath() {
        if (state == MatchState.ENDED) return;
        state = MatchState.SUDDEN_DEATH;
        boolean ravagersEnabled = ravagerConfig != null && !ravagerConfig.spawnpoints().isEmpty();
        broadcast(ChatColor.RED + "Sudden Death! " + (ravagersEnabled ? "Ravagers storm the arena." : "Sand collapses from the outside in."));
        cancelTask(fightTask);
        updateBossBar(ChatColor.RED + "Sudden Death", 1, 1);
        if (bossBar != null) {
            bossBar.setColor(BarColor.RED);
        }
        soundService.playHorn(GoatHorn.ADMIRE, playerA, playerB);
        startRavagerAssault();
    }

    public void handlePlayerDeath(UUID deadId) {
        concludeRound(deadId);
    }

    public void handlePlayerDefeat(UUID defeatedId) {
        concludeRound(defeatedId);
    }

    private void concludeRound(UUID defeatedId) {
        if (state == MatchState.ENDED || state == MatchState.IDLE) return;
        Player winner = defeatedId.equals(playerA.getUniqueId()) ? playerB : playerA;
        Player loser = defeatedId.equals(playerA.getUniqueId()) ? playerA : playerB;
        awardRound(winner, loser);
    }

    public void handlePlayerQuit(UUID quitter) {
        restoreQuittingPlayer(quitter);
        if (state == MatchState.ENDED || state == MatchState.IDLE) return;
        Player winner = quitter.equals(playerA.getUniqueId()) ? playerB : playerA;
        Player loser = quitter.equals(playerA.getUniqueId()) ? playerA : playerB;
        awardForfeitWin(winner, loser);
    }

    private void awardRound(Player winner, Player loser) {
        if (winner == null || loser == null) return;
        if (winner.getUniqueId().equals(playerA.getUniqueId())) {
            winsA++;
        } else {
            winsB++;
        }
        broadcast(ChatColor.GREEN + winner.getName() + " gewinnt Runde " + round + "!");
        soundService.playHorn(GoatHorn.PONDER, playerA, playerB);
        if (winsA >= 2 || winsB >= 2) {
            finishMatch(winner.getUniqueId(), loser.getUniqueId(), null);
        } else {
            scheduleNextRound();
        }
    }

    private void awardForfeitWin(Player winner, Player loser) {
        if (winner == null || loser == null) return;
        String forfeitMessage = ChatColor.RED + loser.getName() + ChatColor.GRAY + " hat das Match verlassen. "
                + ChatColor.GREEN + winner.getName() + ChatColor.GRAY + " gewinnt das Bo3.";
        finishMatch(winner.getUniqueId(), loser.getUniqueId(), forfeitMessage);
    }

    private void scheduleNextRound() {
        state = MatchState.ENDED;
        Bukkit.getScheduler().runTask(plugin, this::nextRound);
    }

    private void finishMatch(UUID winnerId, UUID loserId) {
        finishMatch(winnerId, loserId, null);
    }

    private void finishMatch(UUID winnerId, UUID loserId, String customMessage) {
        if (state == MatchState.ENDED) return;
        state = MatchState.ENDED;
        cancelTask(kitTask);
        cancelTask(fightTask);
        if (winnerId != null && loserId != null) {
            if (rated) {
                eloService.recordResult(winnerId, loserId);
            } else {
                eloService.recordWinLoss(winnerId, loserId);
            }
        }
        kitInventories.clear();
        Player winnerPlayer = Bukkit.getPlayer(winnerId);
        String winnerName = winnerPlayer != null ? winnerPlayer.getName() : "Unbekannt";
        broadcast(customMessage != null ? customMessage : ChatColor.AQUA + "Match vorbei! " + winnerName + " gewinnt das Bo3.");
        if (winnerPlayer != null) {
            soundService.playFireworkCelebration(winnerPlayer);
        }
        stopHazards();
        clearBossBar();
        Bukkit.getScheduler().runTask(plugin, () -> {
            clearKits();
            restorePlayers();
            clearScoreboards();
            finishCallback.accept(this);
        });
    }

    private void cancelMatch() {
        if (state == MatchState.ENDED) return;
        state = MatchState.ENDED;
        cancelTask(kitTask);
        cancelTask(fightTask);
        stopHazards();
        clearBossBar();
        kitInventories.clear();
        Bukkit.getScheduler().runTask(plugin, () -> {
            clearKits();
            restorePlayers();
            clearScoreboards();
            finishCallback.accept(this);
        });
    }

    private void startRavagerAssault() {
        if (ravagerConfig == null || ravagerConfig.spawnpoints().isEmpty()) {
            startSandCollapse();
            return;
        }
        spawnRavagerWave();
        cancelTask(ravagerRespawnTask);
        if (ravagerConfig.respawnSeconds() > 0) {
            long delay = ravagerConfig.respawnSeconds() * 20L;
            ravagerRespawnTask = new BukkitRunnable() {
                @Override
                public void run() {
                    if (state != MatchState.SUDDEN_DEATH) {
                        cancel();
                        return;
                    }
                    spawnRavagerWave();
                }
            }.runTaskTimer(plugin, delay, delay);
        }
    }

    private void spawnRavagerWave() {
        if (ravagerConfig == null || ravagerConfig.spawnpoints().isEmpty()) {
            return;
        }
        int spawnSize = Math.min(ravagerConfig.waveSize(), ravagerConfig.spawnpoints().size());
        for (int i = 0; i < spawnSize; i++) {
            Location spawn = ravagerConfig.spawnpoints().get(i % ravagerConfig.spawnpoints().size());
            if (spawn.getWorld() == null) {
                continue;
            }
            Ravager ravager = spawn.getWorld().spawn(spawn, Ravager.class, entity -> {
                entity.setRemoveWhenFarAway(false);
                entity.setPersistent(false);
                entity.setCustomName(ChatColor.DARK_RED + "Arena-Ravager");
                entity.setCustomNameVisible(false);
                Player target = pickTargetPlayer();
                if (target != null) {
                    entity.setTarget(target);
                }
            });
            ravagers.add(ravager.getUniqueId());
        }
    }

    private Player pickTargetPlayer() {
        if (playerA != null && playerB != null) {
            return ThreadLocalRandom.current().nextBoolean() ? playerA : playerB;
        }
        return playerA != null ? playerA : playerB;
    }

    private void startSandCollapse() {
        if (sandCollapseConfig == null) {
            return;
        }
        Location center = sandCollapseConfig.center();
        if (center.getWorld() == null) {
            return;
        }
        Vector outer = sandCollapseConfig.outerRadius();
        Vector inner = sandCollapseConfig.innerRadius();
        cancelTask(sandCollapseTask);
        sandCollapseTask = new BukkitRunnable() {
            final int innerRadiusX = Math.max(inner.getBlockX(), 0);
            final int innerRadiusZ = Math.max(inner.getBlockZ(), 0);
            int currentRadiusX = Math.max(outer.getBlockX(), 0);
            int currentRadiusZ = Math.max(outer.getBlockZ(), 0);
            @Override
            public void run() {
                if (currentRadiusX <= innerRadiusX && currentRadiusZ <= innerRadiusZ) {
                    cancel();
                    return;
                }
                collapseRing(center, currentRadiusX, currentRadiusZ, sandCollapseConfig.lavaDepth());
                currentRadiusX = Math.max(currentRadiusX - 1, innerRadiusX);
                currentRadiusZ = Math.max(currentRadiusZ - 1, innerRadiusZ);
            }
        }.runTaskTimer(plugin, 0L, sandCollapseConfig.layerDelayTicks());
    }

    private void collapseRing(Location center, int radiusX, int radiusZ, int lavaDepth) {
        if (radiusX < 0 || radiusZ < 0) {
            return;
        }
        int baseX = center.getBlockX();
        int baseZ = center.getBlockZ();
        int surfaceY = center.getBlockY();
        for (int dx = -radiusX; dx <= radiusX; dx++) {
            for (int dz = -radiusZ; dz <= radiusZ; dz++) {
                if (!isWithinRing(dx, dz, radiusX, radiusZ)) {
                    continue;
                }
                collapseColumn(center, baseX + dx, surfaceY, baseZ + dz, lavaDepth);
            }
        }
    }

    private boolean isWithinRing(int dx, int dz, int radiusX, int radiusZ) {
        if (radiusX <= 0 || radiusZ <= 0) {
            return dx == 0 && dz == 0;
        }
        double outer = normalizedEllipseValue(dx, dz, radiusX, radiusZ);
        if (outer > 1.0) {
            return false;
        }
        double inner = normalizedEllipseValue(dx, dz, radiusX - 1, radiusZ - 1);
        return inner > 1.0;
    }

    private double normalizedEllipseValue(int dx, int dz, int radiusX, int radiusZ) {
        if (radiusX <= 0 || radiusZ <= 0) {
            return Double.MAX_VALUE;
        }
        double xPart = (double) dx * dx / (radiusX * radiusX);
        double zPart = (double) dz * dz / (radiusZ * radiusZ);
        return xPart + zPart;
    }

    private void collapseColumn(Location center, int x, int surfaceY, int z, int lavaDepth) {
        if (center.getWorld() == null) {
            return;
        }
        int topLavaY = surfaceY;
        int bottomLavaY = Math.max(center.getWorld().getMinHeight(), surfaceY - lavaDepth + 1);
        for (int y = topLavaY; y >= bottomLavaY; y--) {
            Block block = center.getWorld().getBlockAt(x, y, z);
            block.setType(org.bukkit.Material.LAVA, true);
        }
    }

    private void stopHazards() {
        cancelTask(ravagerRespawnTask);
        ravagerRespawnTask = null;
        clearRavagers();
        cancelTask(sandCollapseTask);
        sandCollapseTask = null;
    }

    private void clearRavagers() {
        ravagers.removeIf(uuid -> {
            Entity entity = Bukkit.getEntity(uuid);
            if (entity != null) {
                entity.remove();
            }
            return true;
        });
    }

    private void broadcast(String msg) {
        if (playerA != null) playerA.sendMessage(msg);
        if (playerB != null) playerB.sendMessage(msg);
    }

    public boolean involves(UUID playerId) {
        return playerA != null && playerB != null && (playerA.getUniqueId().equals(playerId) || playerB.getUniqueId().equals(playerId));
    }

    public MatchState getState() {
        return state;
    }

    private void clearKits() {
        if (playerA != null) {
            kitManager.clearKit(playerA);
        }
        if (playerB != null) {
            kitManager.clearKit(playerB);
        }
    }

    private void resetPlayers(Player player) {
        if (player == null) return;
        player.getInventory().clear();
        player.getInventory().setArmorContents(new ItemStack[4]);
        player.setHealth(player.getMaxHealth());
        player.setFoodLevel(20);
        player.setSaturation(20);
        player.setFireTicks(0);
        player.getActivePotionEffects().forEach(effect -> player.removePotionEffect(effect.getType()));
        player.setGameMode(GameMode.SURVIVAL);
    }

    private void captureSnapshot(Player player) {
        if (player == null || snapshots.containsKey(player.getUniqueId())) return;
        PlayerInventory inv = player.getInventory();
        ItemStack[] contents = cloneItems(inv.getContents());
        ItemStack[] armor = cloneItems(inv.getArmorContents());
        snapshots.put(player.getUniqueId(), new PlayerSnapshot(
                player.getLocation().clone(),
                contents,
                armor,
                player.getFoodLevel(),
                player.getHealth(),
                player.getSaturation(),
                player.getScoreboard(),
                player.getGameMode()
        ));
    }

    private ItemStack[] cloneItems(ItemStack[] items) {
        ItemStack[] clone = new ItemStack[items.length];
        for (int i = 0; i < items.length; i++) {
            clone[i] = items[i] != null ? items[i].clone() : null;
        }
        return clone;
    }

    private void restorePlayers() {
        restorePlayer(playerA);
        restorePlayer(playerB);
    }

    private void restoreQuittingPlayer(UUID quitter) {
        Player player = Bukkit.getPlayer(quitter);
        if (player == null) return;
        kitManager.clearKit(player);
        restorePlayer(player);
    }

    private void restorePlayer(Player player) {
        if (player == null) return;
        PlayerSnapshot snapshot = snapshots.get(player.getUniqueId());
        if (snapshot == null) return;
        player.getInventory().setContents(cloneItems(snapshot.contents()));
        player.getInventory().setArmorContents(cloneItems(snapshot.armor()));
        player.setFoodLevel(snapshot.foodLevel());
        player.setSaturation((float) snapshot.saturation());
        player.setHealth(Math.min(snapshot.health(), player.getMaxHealth()));
        if (snapshot.location().getWorld() != null) {
            player.teleport(snapshot.location());
        }
        player.setGameMode(snapshot.gameMode());
        player.setScoreboard(snapshot.scoreboard());
    }

    private void setupScoreboards() {
        ScoreboardManager manager = Bukkit.getScoreboardManager();
        if (manager == null) return;
        createScoreboardFor(playerA, playerB, manager);
        createScoreboardFor(playerB, playerA, manager);
        startScoreboardTask();
    }

    private void createScoreboardFor(Player self, Player opponent, ScoreboardManager manager) {
        if (self == null || opponent == null) return;
        Scoreboard board = manager.getNewScoreboard();
        String objectiveName = "glad_" + self.getUniqueId().toString().substring(0, 8);
        Objective objective = board.registerNewObjective(objectiveName, "dummy", ChatColor.GOLD + "" + ChatColor.BOLD + "Gladiators");
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        objective.numberFormat(NumberFormat.blank());
        objectives.put(self.getUniqueId(), objective);
        self.setScoreboard(board);
        updateScoreboard(self, opponent, objective);
    }

    private void clearScoreboards() {
        ScoreboardManager manager = Bukkit.getScoreboardManager();
        Scoreboard main = manager != null ? manager.getMainScoreboard() : null;
        cancelTask(scoreboardTask);
        scoreboardTask = null;
        objectives.clear();
        if (playerA != null && main != null) {
            playerA.setScoreboard(main);
        }
        if (playerB != null && main != null) {
            playerB.setScoreboard(main);
        }
    }

    private void startBossBar(String title, BarColor color, int totalSeconds) {
        clearBossBar();
        bossBar = Bukkit.createBossBar(title, color, BarStyle.SOLID);
        bossBar.setProgress(1.0);
        if (playerA != null) bossBar.addPlayer(playerA);
        if (playerB != null) bossBar.addPlayer(playerB);
        updateBossBar(title, totalSeconds, totalSeconds);
    }

    private void updateBossBar(String title, int totalSeconds, int remainingSeconds) {
        if (bossBar == null) return;
        bossBar.setTitle(title);
        double progress = totalSeconds > 0 ? (double) remainingSeconds / totalSeconds : 1.0;
        progress = Math.max(0.0, Math.min(1.0, progress));
        bossBar.setProgress(progress);
    }

    private void clearBossBar() {
        if (bossBar != null) {
            bossBar.removeAll();
            bossBar = null;
        }
    }

    private void cancelTask(BukkitTask task) {
        if (task != null && !task.isCancelled()) {
            task.cancel();
        }
    }

    private void startScoreboardTask() {
        if (scoreboardTask != null && !scoreboardTask.isCancelled()) {
            return;
        }
        scoreboardTask = new BukkitRunnable() {
            @Override
            public void run() {
                refreshScoreboards();
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private void refreshScoreboards() {
        if (playerA != null) {
            updateScoreboard(playerA, playerB, objectives.get(playerA.getUniqueId()));
        }
        if (playerB != null) {
            updateScoreboard(playerB, playerA, objectives.get(playerB.getUniqueId()));
        }
    }

    private void updateScoreboard(Player self, Player opponent, Objective objective) {
        if (self == null || !self.isOnline() || objective == null) return;
        Scoreboard board = objective.getScoreboard();
        for (String entry : new ArrayList<>(board.getEntries())) {
            board.resetScores(entry);
        }
        List<String> lines = new ArrayList<>();
        GladiatorKit kit = kitManager.getKit(self);
        String kitName = kit != null ? kit.getDisplayName() : "Pick a kit";
        lines.add(ChatColor.YELLOW + "Kit: " + ChatColor.WHITE + kitName);
        lines.addAll(abilityLines(self, kit));
        lines.add(ChatColor.DARK_GRAY.toString());
        int selfElo = eloService.getRating(self.getUniqueId());
        lines.add(ChatColor.GREEN + "Your Elo: " + ChatColor.WHITE + selfElo);
        if (opponent != null) {
            int opponentElo = eloService.getRating(opponent.getUniqueId());
            lines.add(ChatColor.RED + "Opponent Elo: " + ChatColor.WHITE + opponentElo);
        }
        int score = lines.size();
        for (String line : lines) {
            objective.getScore(line).setScore(score--);
        }
    }

    private List<String> abilityLines(Player player, GladiatorKit kit) {
        if (kit == null) {
            return List.of(ChatColor.AQUA + "Ability: " + ChatColor.GRAY + "No kit yet");
        }
        List<String> lines = new ArrayList<>();
        if (kit instanceof Retiarius) {
            lines.add(formatCooldown(player, "Net", "retiarius-net"));
        } else if (kit instanceof Secutor) {
            lines.add(formatCooldown(player, "Pursuit", "secutor-dash"));
        } else if (kit instanceof Murmillo) {
            lines.add(formatCooldown(player, "Kick", "murmillo-kick"));
        } else if (kit instanceof Dimachaerus) {
            lines.add(formatCooldown(player, "Flurry", "dimachaerus-flurry"));
        } else if (kit instanceof Thraex) {
            lines.add(formatCooldown(player, "Shield Bash", "thraex-bash"));
        } else if (kit instanceof Veles) {
            lines.add(formatTridentLine(player));
        } else if (kit instanceof Hoplomachus) {
            lines.add(formatCooldown(player, "Turtle", "hoplomachus-stance"));
        } else if (kit instanceof Sagittarius) {
            lines.add(formatCooldown(player, "Aimed Shot", "sagittarius-aim"));
        }
        if (lines.isEmpty()) {
            lines.add(ChatColor.AQUA + "Ability: " + ChatColor.GRAY + "None");
        }
        return lines;
    }

    private String formatCooldown(Player player, String label, String key) {
        if (!kitManager.getCooldowns().has(player, key)) {
            return ChatColor.AQUA + label + ": " + ChatColor.GREEN + "Ready";
        }
        long remaining = kitManager.getCooldowns().remaining(player, key);
        long seconds = (long) Math.ceil(remaining / 1000.0);
        return ChatColor.AQUA + label + ": " + ChatColor.RED + seconds + "s";
    }

    private String formatTridentLine(Player player) {
        int ammo = countVelesTridents(player);
        return ChatColor.AQUA + "Trident: " + ChatColor.WHITE + ammo;
    }

    private int countVelesTridents(Player player) {
        int total = 0;
        for (ItemStack stack : player.getInventory().getContents()) {
            if (isAbility(stack, "veles-trident")) {
                total += stack.getAmount();
            }
        }
        return total;
    }

    private boolean isAbility(ItemStack stack, String id) {
        if (stack == null || stack.getItemMeta() == null) {
            return false;
        }
        return id.equals(stack.getItemMeta().getPersistentDataContainer().get(abilityKey, PersistentDataType.STRING));
    }

    private void giveHealingBandage(Player player) {
        ItemStack bandage = new ItemStack(org.bukkit.Material.PAPER);
        ItemMeta meta = bandage.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.GOLD + "Bandage");
            meta.setLore(List.of(ChatColor.GRAY + "Right-click to heal 5 hearts"));
            meta.getPersistentDataContainer().set(bandageKey, PersistentDataType.BYTE, (byte) 1);
            bandage.setItemMeta(meta);
        }
        player.getInventory().addItem(bandage);
    }

    private record PlayerSnapshot(Location location,
                                  ItemStack[] contents,
                                  ItemStack[] armor,
                                  int foodLevel,
                                  double health,
                                  double saturation,
                                  Scoreboard scoreboard,
                                  GameMode gameMode) {
    }
}
