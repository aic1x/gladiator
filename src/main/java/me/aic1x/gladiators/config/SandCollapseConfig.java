package me.aic1x.gladiators.config;

import org.bukkit.Location;
import org.bukkit.util.Vector;

public record SandCollapseConfig(
        Location center,
        Vector outerRadius,
        Vector innerRadius,
        int lavaDepth,
        int layerDelayTicks
) {
}
