package me.aic1x.gladiators.util;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.FireworkEffect;
import org.bukkit.util.Vector;

import java.util.Arrays;
import java.util.Collection;
import java.util.concurrent.ThreadLocalRandom;

public class SoundService {
    private static final float HORN_VOLUME = 2.2f;
    private static final float HORN_PRIMARY_PITCH = 1.0f;
    private static final float HORN_SECONDARY_PITCH = 0.9f;

    public enum GoatHorn {
        // Vanilla goat horn sound events are numbered 0-7. The numbers below map to the
        // named variants: 0=PONDER, 2=SEEK, 4=ADMIRE.
        SEEK("item.goat_horn.sound.2"),
        ADMIRE("item.goat_horn.sound.4"),
        PONDER("item.goat_horn.sound.0");

        private final String key;

        GoatHorn(String key) {
            this.key = key;
        }

        public String namespacedKey() {
            return "minecraft:" + key;
        }
    }

    private final JavaPlugin plugin;

    public SoundService(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void playHorn(GoatHorn horn, Player... players) {
        playHorn(horn, Arrays.asList(players));
    }

    public void playHorn(GoatHorn horn, Collection<Player> players) {
        players.stream()
                .filter(player -> player != null && player.isOnline())
                .forEach(player -> {
                    playSound(player, horn.namespacedKey(), HORN_VOLUME, HORN_PRIMARY_PITCH);
                    playSound(player, horn.namespacedKey(), HORN_VOLUME, HORN_SECONDARY_PITCH);
                });
    }

    public void playFireworkCelebration(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }
        for (int i = 0; i < 3; i++) {
            long delay = i * 10L;
            scheduleSound(player, "minecraft:entity.firework_rocket.launch", delay);
            scheduleSound(player, "minecraft:entity.firework_rocket.twinkle", delay + 6L);
            scheduleFirework(player, delay);
        }
    }

    private void scheduleSound(Player player, String namespacedKey, long delayTicks) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> playSound(player, namespacedKey, 1.0f, 1.0f), delayTicks);
    }

    private void playSound(Player player, String namespacedKey, float volume, float pitch) {
        Location loc = player.getLocation();
        player.playSound(loc, namespacedKey, SoundCategory.PLAYERS, volume, pitch);
    }

    private void scheduleFirework(Player player, long delayTicks) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> spawnCelebrationFirework(player), delayTicks);
    }

    private void spawnCelebrationFirework(Player player) {
        Location location = player.getLocation().clone().add(0, 2, 0);
        Firework firework = player.getWorld().spawn(location, Firework.class, entity -> {
            FireworkMeta meta = entity.getFireworkMeta();
            meta.addEffect(randomEffect());
            meta.setPower(1);
            entity.setFireworkMeta(meta);
            entity.setVelocity(new Vector(0, 0.6, 0));
        });
    }

    private FireworkEffect randomEffect() {
        Color primary = pickColor();
        Color fade = pickColor();
        return FireworkEffect.builder()
                .withColor(primary)
                .withFade(fade)
                .with(FireworkEffect.Type.BURST)
                .trail(true)
                .flicker(true)
                .build();
    }

    private Color pickColor() {
        return Color.fromRGB(ThreadLocalRandom.current().nextInt(256), ThreadLocalRandom.current().nextInt(256), ThreadLocalRandom.current().nextInt(256));
    }
}
