package me.aic1x.gladiators.config;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class PluginConfig {
    private final FileConfiguration config;

    public PluginConfig(FileConfiguration config) {
        this.config = config;
    }

    public List<String> arenaWorldNames() {
        List<String> worlds = config.getStringList("arena.worlds");
        if (worlds == null || worlds.isEmpty()) {
            String singleWorld = config.getString("arena.world", "world");
            worlds = List.of(singleWorld);
        }
        Set<String> uniqueWorlds = new LinkedHashSet<>();
        for (String world : worlds) {
            if (world != null && !world.isBlank()) {
                uniqueWorlds.add(world);
            }
            if (uniqueWorlds.size() == 4) {
                break;
            }
        }
        if (uniqueWorlds.isEmpty()) {
            return List.of("world");
        }
        return List.copyOf(uniqueWorlds);
    }

    public List<ArenaConfig> arenas() {
        List<ArenaConfig> arenas = new ArrayList<>();
        for (String worldName : arenaWorldNames()) {
            arenas.add(new ArenaConfig(
                    worldName,
                    arenaSpawnpoints(worldName),
                    sandCollapse(worldName),
                    ravagers(worldName)
            ));
        }
        return arenas;
    }

    public List<Location> arenaSpawnpoints(String worldName) {
        return loadLocations("arena.spawnpoints", worldName);
    }

    public SandCollapseConfig sandCollapse(String worldName) {
        ConfigurationSection section = config.getConfigurationSection("arena.sand-collapse");
        if (section == null) {
            return null;
        }
        Location center = loadCenter(section.getConfigurationSection("center"), worldName);
        if (center == null) {
            return null;
        }
        int outerRadiusX = section.getInt("outer-radius-x", 0);
        int outerRadiusZ = section.getInt("outer-radius-z", 0);
        int innerRadiusX = section.getInt("inner-radius-x", 0);
        int innerRadiusZ = section.getInt("inner-radius-z", 0);
        int lavaDepth = Math.max(1, section.getInt("lava-depth", 5));
        int layerDelayTicks = Math.max(1, section.getInt("layer-delay-ticks", 40));
        return new SandCollapseConfig(center, new Vector(outerRadiusX, 0, outerRadiusZ), new Vector(innerRadiusX, 0, innerRadiusZ), lavaDepth, layerDelayTicks);
    }

    public RavagerConfig ravagers(String worldName) {
        ConfigurationSection section = config.getConfigurationSection("arena.ravagers");
        if (section == null) {
            return null;
        }
        List<Location> spawnpoints = loadLocations(section.getCurrentPath() + ".spawnpoints", worldName);
        int waveSize = Math.max(1, section.getInt("wave-size", 3));
        int respawnSeconds = Math.max(1, section.getInt("respawn-seconds", 30));
        return new RavagerConfig(spawnpoints, waveSize, respawnSeconds);
    }

    public int kitSelectionSeconds() {
        ConfigurationSection durations = ConfigKeys.durations(config);
        return durations != null ? durations.getInt("kit-selection-seconds", 60) : 60;
    }

    public int fightSeconds() {
        ConfigurationSection durations = ConfigKeys.durations(config);
        return durations != null ? durations.getInt("fight-seconds", 60) : 60;
    }

    public int defaultElo() {
        ConfigurationSection elo = ConfigKeys.elo(config);
        return elo != null ? elo.getInt("default", 1000) : 1000;
    }

    public int kFactor() {
        ConfigurationSection elo = ConfigKeys.elo(config);
        return elo != null ? elo.getInt("k-factor", 32) : 32;
    }

    public int matchmakingStartRange() {
        ConfigurationSection matchmaking = eloSection().getConfigurationSection("matchmaking");
        return matchmaking != null ? matchmaking.getInt("start-range", 32) : 32;
    }

    public int matchmakingRangeStep() {
        ConfigurationSection matchmaking = eloSection().getConfigurationSection("matchmaking");
        return matchmaking != null ? matchmaking.getInt("range-step", 16) : 16;
    }

    public int matchmakingExpandSeconds() {
        ConfigurationSection matchmaking = eloSection().getConfigurationSection("matchmaking");
        return matchmaking != null ? matchmaking.getInt("expand-every-seconds", 15) : 15;
    }

    public int matchmakingMaxRange() {
        ConfigurationSection matchmaking = eloSection().getConfigurationSection("matchmaking");
        return matchmaking != null ? matchmaking.getInt("max-range", 400) : 400;
    }

    public double rewardScalePer100Diff() {
        ConfigurationSection rewards = eloSection().getConfigurationSection("rewards");
        return rewards != null ? rewards.getDouble("scale-per-100-diff", 0.15) : 0.15;
    }

    public double rewardMaxMultiplier() {
        ConfigurationSection rewards = eloSection().getConfigurationSection("rewards");
        return rewards != null ? rewards.getDouble("max-multiplier", 2.5) : 2.5;
    }

    private ConfigurationSection eloSection() {
        ConfigurationSection elo = ConfigKeys.elo(config);
        if (elo == null) {
            return config.createSection("elo");
        }
        return elo;
    }

    private Location loadCenter(ConfigurationSection section, String worldName) {
        if (section == null) return null;
        var world = Bukkit.getWorld(worldName);
        if (world == null) {
            return null;
        }
        double x = section.getDouble("x");
        double y = section.getDouble("y");
        double z = section.getDouble("z");
        return new Location(world, x, y, z);
    }

    private List<Location> loadLocations(String path, String worldName) {
        List<Map<?, ?>> raw = config.getMapList(path);
        if (raw == null) return Collections.emptyList();
        List<Location> locations = new ArrayList<>();
        for (Map<?, ?> map : raw) {
            double x = asNumber(map.get("x")).doubleValue();
            double y = asNumber(map.get("y")).doubleValue();
            double z = asNumber(map.get("z")).doubleValue();
            float yaw = asNumber(map.get("yaw")).floatValue();
            float pitch = asNumber(map.get("pitch")).floatValue();
            var world = Bukkit.getWorld(worldName);
            if (world != null) {
                locations.add(new Location(world, x, y, z, yaw, pitch));
            }
        }
        return locations;
    }

    private Number asNumber(Object value) {
        return value instanceof Number number ? number : 0;
    }
}
