package id.advancedplaytime.storage;

import id.advancedplaytime.model.LeaderboardEntry;
import id.advancedplaytime.model.PlayerPlaytime;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StorageProvider {

    String getType();

    void init() throws Exception;

    void close();

    PlayerPlaytime loadPlayer(UUID uuid, String fallbackName);

    Optional<PlayerPlaytime> findByName(String playerName);

    void savePlayer(PlayerPlaytime data);

    void deletePlayer(UUID uuid);

    void wipeAll();

    List<PlayerPlaytime> loadAll();

    List<LeaderboardEntry> getTop(int limit);
}
