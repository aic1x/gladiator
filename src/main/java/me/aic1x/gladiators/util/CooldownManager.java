package me.aic1x.gladiators.util;

import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class CooldownManager {
    private final Map<UUID, Map<String, Long>> cooldowns = new HashMap<>();

    public boolean has(Player player, String key) {
        Map<String, Long> playerMap = cooldowns.get(player.getUniqueId());
        if (playerMap == null) {
            return false;
        }
        Long until = playerMap.get(key);
        return until != null && until > System.currentTimeMillis();
    }

    public long remaining(Player player, String key) {
        Map<String, Long> playerMap = cooldowns.get(player.getUniqueId());
        if (playerMap == null) {
            return 0;
        }
        Long until = playerMap.get(key);
        if (until == null) {
            return 0;
        }
        return Math.max(0, until - System.currentTimeMillis());
    }

    public void set(Player player, String key, Duration duration) {
        cooldowns.computeIfAbsent(player.getUniqueId(), id -> new HashMap<>())
                .put(key, System.currentTimeMillis() + duration.toMillis());
    }

    public void clear(Player player) {
        cooldowns.remove(player.getUniqueId());
    }
}
