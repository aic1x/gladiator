package me.aic1x.gladiators.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

public final class ConfigKeys {
    private ConfigKeys() {}

    public static ConfigurationSection arena(FileConfiguration config) {
        return config.getConfigurationSection("arena");
    }

    public static ConfigurationSection durations(FileConfiguration config) {
        return config.getConfigurationSection("durations");
    }

    public static ConfigurationSection elo(FileConfiguration config) {
        return config.getConfigurationSection("elo");
    }

    public static ConfigurationSection kits(FileConfiguration config) {
        return config.getConfigurationSection("kits");
    }
}
