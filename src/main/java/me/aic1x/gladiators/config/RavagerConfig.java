package me.aic1x.gladiators.config;

import org.bukkit.Location;

import java.util.List;

public record RavagerConfig(
        List<Location> spawnpoints,
        int waveSize,
        int respawnSeconds
) {
}
