package id.advancedplaytime.manager;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import id.advancedplaytime.model.LeaderboardEntry;
import id.advancedplaytime.model.PlayerPlaytime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class LeaderboardManager {

    private final AdvancedPlaytimePlugin plugin;
    private volatile List<LeaderboardEntry> cachedEntries;
    private volatile Map<UUID, Integer> rankLookup;

    public LeaderboardManager(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
        this.cachedEntries = Collections.emptyList();
        this.rankLookup = Collections.emptyMap();
    }

    public void refreshAsync() {
        plugin.getScheduler().runAsync(this::refreshNow);
    }

    public void refreshNow() {
        int limit = plugin.getConfigManager().getLeaderboardMaxEntries();
        List<LeaderboardEntry> stored = plugin.getStorageProvider().getTop(limit);
        Map<UUID, LeaderboardEntry> merged = new HashMap<>();
        for (LeaderboardEntry entry : stored) {
            merged.put(entry.uuid(), entry);
        }
        for (PlayerPlaytime online : plugin.getPlaytimeManager().getAllOnlineData()) {
            merged.put(online.getUuid(), new LeaderboardEntry(online.getUuid(), online.getPlayerName(), online.getTotalSeconds(), 0));
        }

        List<LeaderboardEntry> sorted = new ArrayList<>(merged.values());
        sorted.sort(Comparator.comparingLong(LeaderboardEntry::totalSeconds).reversed());

        int max = Math.min(limit, sorted.size());
        List<LeaderboardEntry> finalized = new ArrayList<>(max);
        Map<UUID, Integer> lookup = new HashMap<>(max);
        for (int i = 0; i < max; i++) {
            LeaderboardEntry base = sorted.get(i);
            int rank = i + 1;
            finalized.add(new LeaderboardEntry(base.uuid(), base.playerName(), base.totalSeconds(), rank));
            lookup.put(base.uuid(), rank);
        }
        this.cachedEntries = Collections.unmodifiableList(finalized);
        this.rankLookup = Collections.unmodifiableMap(lookup);
    }

    public List<LeaderboardEntry> getEntries() {
        return cachedEntries;
    }

    public int getRank(UUID uuid) {
        return rankLookup.getOrDefault(uuid, -1);
    }

    public String getRankFormatted(UUID uuid) {
        int rank = getRank(uuid);
        return rank <= 0 ? "-" : String.valueOf(rank);
    }
}
