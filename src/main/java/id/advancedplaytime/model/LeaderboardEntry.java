package id.advancedplaytime.model;

import java.util.UUID;

public record LeaderboardEntry(UUID uuid, String playerName, long totalSeconds, int rank) {
}
