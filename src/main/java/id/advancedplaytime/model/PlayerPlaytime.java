package id.advancedplaytime.model;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.WeekFields;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PlayerPlaytime {

    private final UUID uuid;
    private volatile String playerName;
    private volatile long totalSeconds;
    private volatile long sessionSeconds;
    private volatile long dailySeconds;
    private volatile long weeklySeconds;
    private volatile long lastDayKey;
    private volatile long lastWeekKey;
    private final Map<String, Integer> claimedRewards;
    private final Set<String> notifiedRewards;

    public PlayerPlaytime(UUID uuid, String playerName) {
        this(uuid, playerName, 0L, 0L, 0L, currentDayKey(), currentWeekKey(), Collections.emptyMap());
    }

    public PlayerPlaytime(
            UUID uuid,
            String playerName,
            long totalSeconds,
            long dailySeconds,
            long weeklySeconds,
            long lastDayKey,
            long lastWeekKey,
            Map<String, Integer> claimedRewards
    ) {
        this.uuid = uuid;
        this.playerName = playerName == null ? "Unknown" : playerName;
        this.totalSeconds = Math.max(0L, totalSeconds);
        this.sessionSeconds = 0L;
        this.dailySeconds = Math.max(0L, dailySeconds);
        this.weeklySeconds = Math.max(0L, weeklySeconds);
        this.lastDayKey = lastDayKey <= 0 ? currentDayKey() : lastDayKey;
        this.lastWeekKey = lastWeekKey <= 0 ? currentWeekKey() : lastWeekKey;
        this.claimedRewards = new ConcurrentHashMap<>();
        if (claimedRewards != null) {
            this.claimedRewards.putAll(claimedRewards);
        }
        this.notifiedRewards = ConcurrentHashMap.newKeySet();
        checkPeriodReset();
    }

    public static long currentDayKey() {
        return LocalDate.now(ZoneId.systemDefault()).toEpochDay();
    }

    public static long currentWeekKey() {
        LocalDate now = LocalDate.now(ZoneId.systemDefault());
        int year = now.get(WeekFields.ISO.weekBasedYear());
        int week = now.get(WeekFields.ISO.weekOfWeekBasedYear());
        return year * 100L + week;
    }

    public void checkPeriodReset() {
        long dayKey = currentDayKey();
        if (this.lastDayKey != dayKey) {
            this.dailySeconds = 0L;
            this.lastDayKey = dayKey;
        }
        long weekKey = currentWeekKey();
        if (this.lastWeekKey != weekKey) {
            this.weeklySeconds = 0L;
            this.lastWeekKey = weekKey;
        }
    }

    public void incrementSeconds(long delta) {
        if (delta <= 0L) {
            return;
        }
        checkPeriodReset();
        this.totalSeconds += delta;
        this.sessionSeconds += delta;
        this.dailySeconds += delta;
        this.weeklySeconds += delta;
    }

    public UUID getUuid() {
        return uuid;
    }

    public String getPlayerName() {
        return playerName;
    }

    public void setPlayerName(String playerName) {
        if (playerName != null && !playerName.isBlank()) {
            this.playerName = playerName;
        }
    }

    public long getTotalSeconds() {
        return totalSeconds;
    }

    public void setTotalSeconds(long totalSeconds) {
        this.totalSeconds = Math.max(0L, totalSeconds);
    }

    public void addTotalSeconds(long delta) {
        this.totalSeconds = Math.max(0L, this.totalSeconds + delta);
    }

    public long getSessionSeconds() {
        return sessionSeconds;
    }

    public void resetSessionSeconds() {
        this.sessionSeconds = 0L;
    }

    public long getDailySeconds() {
        checkPeriodReset();
        return dailySeconds;
    }

    public long getWeeklySeconds() {
        checkPeriodReset();
        return weeklySeconds;
    }

    public long getLastDayKey() {
        return lastDayKey;
    }

    public long getLastWeekKey() {
        return lastWeekKey;
    }

    public Map<String, Integer> getClaimedRewards() {
        return claimedRewards;
    }

    public int getClaimCount(String rewardId) {
        return claimedRewards.getOrDefault(rewardId, 0);
    }

    public void incrementClaimCount(String rewardId) {
        claimedRewards.merge(rewardId, 1, Integer::sum);
    }

    public boolean markNotified(String rewardId) {
        return notifiedRewards.add(rewardId);
    }

    public void clearNotified(String rewardId) {
        notifiedRewards.remove(rewardId);
    }

    public void resetAll() {
        this.totalSeconds = 0L;
        this.sessionSeconds = 0L;
        this.dailySeconds = 0L;
        this.weeklySeconds = 0L;
        this.lastDayKey = currentDayKey();
        this.lastWeekKey = currentWeekKey();
        this.claimedRewards.clear();
        this.notifiedRewards.clear();
    }
}
