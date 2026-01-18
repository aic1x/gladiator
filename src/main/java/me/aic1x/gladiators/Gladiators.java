package me.aic1x.gladiators;

import me.aic1x.gladiators.Commands.GladiatorsCommand;
import me.aic1x.gladiators.Commands.RemovePlayerFromQueueCommand;
import me.aic1x.gladiators.Core.MatchManager;
import me.aic1x.gladiators.Core.QueueManager;
import me.aic1x.gladiators.Listener.LeaveListener;
import me.aic1x.gladiators.config.PluginConfig;
import me.aic1x.gladiators.elo.EloService;
import me.aic1x.gladiators.elo.EloStorage;
import me.aic1x.gladiators.kit.KitManager;
import me.aic1x.gladiators.listener.ArenaProtectionListener;
import me.aic1x.gladiators.listener.MatchListener;
import me.aic1x.gladiators.listener.BandageListener;
import me.aic1x.gladiators.listener.QueueSignListener;
import me.aic1x.gladiators.tasks.QueueTask;
import me.aic1x.gladiators.util.MessageStyler;
import me.aic1x.gladiators.util.SoundService;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.WorldCreator;
import org.bukkit.World;

import java.util.Objects;

public class Gladiators extends JavaPlugin implements Listener {
    private KitManager kitManager;
    private PluginConfig pluginConfig;
    private QueueManager queueManager;
    private MatchManager matchManager;
    private EloService eloService;
    private EloStorage eloStorage;
    private BukkitTask queueTask;
    private SoundService soundService;
    private boolean suddenDeath;

    @Override
    public void onEnable() {
        showLoadingScreen("Booting plugin");
        saveDefaultConfig();
        this.pluginConfig = new PluginConfig(getConfig());
        ensureArenaWorldsLoaded();
        setupCore();
        registerListeners();
        registerCommands();
        startQueueWatcher();
        showLoadingScreen("Ready for gladiators to enter the arena");
    }

    @Override
    public void onDisable() {
        showLoadingScreen("Shutting down");
        if (eloStorage != null && eloService != null) {
            eloStorage.save(eloService);
        }
        if (queueTask != null) {
            queueTask.cancel();
        }
        HandlerList.unregisterAll((JavaPlugin) this);
    }

    private void setupCore() {
        this.eloStorage = new EloStorage(this);
        this.eloService = new EloService(
                pluginConfig.defaultElo(),
                pluginConfig.kFactor(),
                pluginConfig.rewardScalePer100Diff(),
                pluginConfig.rewardMaxMultiplier());
        eloStorage.loadInto(eloService);
        this.queueManager = new QueueManager(eloService, pluginConfig);
        this.kitManager = new KitManager(this);
        this.soundService = new SoundService(this);
        this.matchManager = new MatchManager(this, queueManager, pluginConfig, eloService, kitManager, soundService);
    }

    private void registerListeners() {
        var pluginManager = getServer().getPluginManager();
        pluginManager.registerEvents(this.kitManager, this);
        pluginManager.registerEvents(new MatchListener(matchManager), this);
        pluginManager.registerEvents(new ArenaProtectionListener(pluginConfig.arenaWorldNames()), this);
        pluginManager.registerEvents(new BandageListener(this), this);
        pluginManager.registerEvents(new QueueSignListener(queueManager), this);
        pluginManager.registerEvents(new LeaveListener(queueManager), this);
        pluginManager.registerEvents(this, this);
    }

    private void registerCommands() {
        GladiatorsCommand gladiatorsCommand = new GladiatorsCommand(queueManager, eloService, matchManager);
        Objects.requireNonNull(getCommand("gladiators")).setExecutor(gladiatorsCommand);
        Objects.requireNonNull(getCommand("gladiators")).setTabCompleter(gladiatorsCommand);
        Objects.requireNonNull(getCommand("leavequeue")).setExecutor(new RemovePlayerFromQueueCommand(queueManager));
    }

    private void startQueueWatcher() {
        queueTask = new QueueTask(queueManager, matchManager).runTaskTimer(this, 20L, 20L);
        showLoadingScreen("Queue watcher active");
    }

    public KitManager getKitManager() {
        return kitManager;
    }

    public SoundService getSoundService() {
        return soundService;
    }

    public NamespacedKey key(String value) {
        return new NamespacedKey(this, value);
    }

    private void ensureArenaWorldsLoaded() {
        showLoadingScreen("Preparing arena worlds");
        for (String worldName : pluginConfig.arenaWorldNames()) {
            World world = Bukkit.getWorld(worldName);
            if (world == null) {
                world = Bukkit.createWorld(new WorldCreator(worldName));
                if (world == null) {
                    getLogger().warning("Arena-Welt '" + worldName + "' konnte nicht geladen werden. Teleports und Spawns schlagen fehl.");
                }
            }
        }
        showLoadingScreen("Arena worlds ready");
    }

    public boolean isSuddenDeath() {
        return suddenDeath;
    }

    private void toggleSuddenDeath(CommandSender sender) {
        suddenDeath = !suddenDeath;
        sender.sendMessage(MessageStyler.prefixed("Sudden Death: " + (suddenDeath ? "enabled" : "disabled")));
        kitManager.handleSuddenDeathChange(suddenDeath);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("kit")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(MessageStyler.prefixed("Only players can choose kits."));
                return true;
            }
            if (args.length == 0) {
                kitManager.openKitList(player);
                return true;
            }
            String id = args[0].toLowerCase();
            if (kitManager.setKit(player, id)) {
                return true;
            }
            player.sendMessage(MessageStyler.prefixed("Unknown kit: " + id));
            return true;
        }

        if (command.getName().equalsIgnoreCase("suddendeath")) {
            if (!sender.hasPermission("gladiators.admin")) {
                sender.sendMessage(MessageStyler.prefixed("You do not have permission to use this command."));
                return true;
            }
            toggleSuddenDeath(sender);
            return true;
        }

        return false;
    }

    private void showLoadingScreen(String status) {
        var description = getDescription();
        String authors = String.join(", ", description.getAuthors());
        getLogger().info(String.format(
                "[Gladiators Loading Screen] Plugin by %s | Version %s | Status: %s",
                authors.isBlank() ? "aic1x" : authors,
                description.getVersion(),
                status));
    }
}
