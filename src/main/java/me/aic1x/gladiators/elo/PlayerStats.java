package me.aic1x.gladiators.elo;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class PlayerStats {
    private int wins;
    private int losses;
    private final Map<String, Integer> kitUsage = new HashMap<>();

    public PlayerStats() {
    }

    public PlayerStats(int wins, int losses, Map<String, Integer> kitUsage) {
        this.wins = Math.max(0, wins);
        this.losses = Math.max(0, losses);
        if (kitUsage != null) {
            kitUsage.forEach((kitId, uses) -> {
                if (kitId != null && !kitId.isEmpty() && uses != null && uses > 0) {
                    this.kitUsage.put(kitId, uses);
                }
            });
        }
    }

    public void recordWin() {
        wins++;
    }

    public void recordLoss() {
        losses++;
    }

    public void recordKitUsage(String kitId) {
        if (kitId == null || kitId.isEmpty()) {
            return;
        }
        kitUsage.merge(kitId, 1, Integer::sum);
    }

    public int getWins() {
        return wins;
    }

    public int getLosses() {
        return losses;
    }

    public Map<String, Integer> getKitUsage() {
        return Collections.unmodifiableMap(kitUsage);
    }

    public Optional<String> getMostPlayedKitId() {
        return kitUsage.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey);
    }
}
