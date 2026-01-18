package me.aic1x.gladiators.config;

import org.bukkit.Location;

import java.util.List;

public record ArenaConfig(
        String worldName,
        List<Location> spawnpoints,
        SandCollapseConfig sandCollapse,
        RavagerConfig ravagers
) {
}
