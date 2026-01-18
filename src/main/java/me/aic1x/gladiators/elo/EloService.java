package me.aic1x.gladiators.elo;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class EloService {
    private final int defaultElo;
    private final int kFactor;
    private final double rewardScalePer100Diff;
    private final double rewardMaxMultiplier;
    private final Map<UUID, Integer> ratings = new HashMap<>();
    private final Map<UUID, PlayerStats> stats = new HashMap<>();

    public EloService(int defaultElo, int kFactor, double rewardScalePer100Diff, double rewardMaxMultiplier) {
        this.defaultElo = defaultElo;
        this.kFactor = kFactor;
        this.rewardScalePer100Diff = rewardScalePer100Diff;
        this.rewardMaxMultiplier = rewardMaxMultiplier;
    }

    public int getRating(UUID playerId) {
        return ratings.getOrDefault(playerId, defaultElo);
    }

    public void setRating(UUID playerId, int rating) {
        ratings.put(playerId, rating);
    }

    public void recordResult(UUID winner, UUID loser) {
        recordWinLoss(winner, loser);
        updateRatings(winner, loser, true);
    }

    public void recordDraw(UUID playerA, UUID playerB) {
        updateRatings(playerA, playerB, false);
    }

    public List<Map.Entry<UUID, Integer>> getTopRatings(int limit) {
        return ratings.entrySet().stream()
                .sorted(java.util.Map.Entry.<UUID, Integer>comparingByValue().reversed())
                .limit(Math.max(limit, 0))
                .toList();
    }

    public Map<UUID, Integer> getRatingsSnapshot() {
        return new HashMap<>(ratings);
    }

    public Map<UUID, PlayerStats> getStatsSnapshot() {
        Map<UUID, PlayerStats> copy = new HashMap<>();
        stats.forEach((uuid, stat) -> copy.put(uuid, new PlayerStats(stat.getWins(), stat.getLosses(), stat.getKitUsage())));
        return copy;
    }

    public PlayerStats getStats(UUID playerId) {
        return stats.computeIfAbsent(playerId, ignored -> new PlayerStats());
    }

    public void recordWinLoss(UUID winner, UUID loser) {
        getStats(winner).recordWin();
        getStats(loser).recordLoss();
    }

    public void recordKitUsage(UUID playerId, String kitId) {
        if (kitId == null || kitId.isEmpty()) {
            return;
        }
        getStats(playerId).recordKitUsage(kitId.toLowerCase());
    }

    public void loadData(Map<UUID, Integer> storedRatings, Map<UUID, PlayerStats> storedStats) {
        ratings.clear();
        stats.clear();
        if (storedRatings != null) {
            ratings.putAll(storedRatings);
        }
        if (storedStats != null) {
            storedStats.forEach((uuid, stat) -> {
                if (uuid != null && stat != null) {
                    stats.put(uuid, new PlayerStats(stat.getWins(), stat.getLosses(), stat.getKitUsage()));
                }
            });
        }
    }

    private void updateRatings(UUID playerA, UUID playerB, boolean decisive) {
        double scoreA = decisive ? 1.0 : 0.5;
        double scoreB = decisive ? 0.0 : 0.5;

        int ratingA = getRating(playerA);
        int ratingB = getRating(playerB);

        double expectedA = expectedScore(ratingA, ratingB);
        double expectedB = expectedScore(ratingB, ratingA);

        double k = adjustedKFactor(Math.abs(ratingA - ratingB));

        int newRatingA = ratingA + (int) Math.round(k * (scoreA - expectedA));
        int newRatingB = ratingB + (int) Math.round(k * (scoreB - expectedB));

        ratings.put(playerA, newRatingA);
        ratings.put(playerB, newRatingB);
    }

    private double expectedScore(int rating, int opponentRating) {
        return 1.0 / (1.0 + Math.pow(10.0, (opponentRating - rating) / 400.0));
    }

    private double adjustedKFactor(int ratingDifference) {
        double multiplier = 1 + (ratingDifference / 100.0) * rewardScalePer100Diff;
        multiplier = Math.min(multiplier, rewardMaxMultiplier);
        return kFactor * multiplier;
    }
}
