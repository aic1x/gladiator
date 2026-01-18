package me.aic1x.gladiators.elo;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

public class EloStorage {
    private final JavaPlugin plugin;
    private final File dataFile;

    public EloStorage(JavaPlugin plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "player-data.yml");
    }

    public void loadInto(EloService eloService) {
        if (!dataFile.exists()) {
            return;
        }
        YamlConfiguration configuration = YamlConfiguration.loadConfiguration(dataFile);
        Map<UUID, Integer> ratings = loadRatings(configuration.getConfigurationSection("ratings"));
        Map<UUID, PlayerStats> stats = loadStats(configuration.getConfigurationSection("stats"));
        eloService.loadData(ratings, stats);
    }

    public void save(EloService eloService) {
        if (!plugin.getDataFolder().exists() && !plugin.getDataFolder().mkdirs()) {
            plugin.getLogger().warning("Could not create plugin data folder; Elo data will not be saved.");
            return;
        }
        YamlConfiguration configuration = new YamlConfiguration();
        ConfigurationSection ratingsSection = configuration.createSection("ratings");
        eloService.getRatingsSnapshot().forEach((uuid, rating) -> ratingsSection.set(uuid.toString(), rating));

        ConfigurationSection statsSection = configuration.createSection("stats");
        eloService.getStatsSnapshot().forEach((uuid, stats) -> {
            ConfigurationSection playerSection = statsSection.createSection(uuid.toString());
            playerSection.set("wins", stats.getWins());
            playerSection.set("losses", stats.getLosses());
            if (!stats.getKitUsage().isEmpty()) {
                ConfigurationSection kitsSection = playerSection.createSection("kits");
                stats.getKitUsage().forEach(kitsSection::set);
            }
        });

        try {
            configuration.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to save Elo data.", e);
        }
    }

    private Map<UUID, Integer> loadRatings(ConfigurationSection section) {
        Map<UUID, Integer> ratings = new HashMap<>();
        if (section == null) {
            return ratings;
        }
        for (String key : section.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                ratings.put(uuid, section.getInt(key));
            } catch (IllegalArgumentException exception) {
                plugin.getLogger().warning("Invalid player ID in Elo data: " + key);
            }
        }
        return ratings;
    }

    private Map<UUID, PlayerStats> loadStats(ConfigurationSection section) {
        Map<UUID, PlayerStats> stats = new HashMap<>();
        if (section == null) {
            return stats;
        }
        for (String key : section.getKeys(false)) {
            ConfigurationSection playerSection = section.getConfigurationSection(key);
            if (playerSection == null) {
                continue;
            }
            try {
                UUID uuid = UUID.fromString(key);
                int wins = playerSection.getInt("wins", 0);
                int losses = playerSection.getInt("losses", 0);
                Map<String, Integer> kits = new HashMap<>();
                ConfigurationSection kitsSection = playerSection.getConfigurationSection("kits");
                if (kitsSection != null) {
                    for (String kitId : kitsSection.getKeys(false)) {
                        kits.put(kitId, kitsSection.getInt(kitId, 0));
                    }
                }
                stats.put(uuid, new PlayerStats(wins, losses, kits));
            } catch (IllegalArgumentException exception) {
                plugin.getLogger().warning("Invalid player ID in stats data: " + key);
            }
        }
        return stats;
    }
}
