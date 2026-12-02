package id.advancedplaytime.storage;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import id.advancedplaytime.model.LeaderboardEntry;
import id.advancedplaytime.model.PlayerPlaytime;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class SqliteStorageProvider implements StorageProvider {

    private final AdvancedPlaytimePlugin plugin;
    private Connection connection;

    public SqliteStorageProvider(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getType() {
        return "SQLITE";
    }

    @Override
    public synchronized void init() throws Exception {
        Class.forName("org.sqlite.JDBC");
        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }
        File dbFile = new File(plugin.getDataFolder(), "playtime.db");
        this.connection = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath());
        try (Statement stmt = connection.createStatement()) {
            stmt.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS apt_players (" +
                            "uuid TEXT PRIMARY KEY," +
                            "name TEXT NOT NULL," +
                            "total_seconds INTEGER NOT NULL DEFAULT 0," +
                            "daily_seconds INTEGER NOT NULL DEFAULT 0," +
                            "weekly_seconds INTEGER NOT NULL DEFAULT 0," +
                            "last_day_key INTEGER NOT NULL DEFAULT 0," +
                            "last_week_key INTEGER NOT NULL DEFAULT 0" +
                            ")"
            );
            stmt.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS apt_claims (" +
                            "uuid TEXT NOT NULL," +
                            "reward_id TEXT NOT NULL," +
                            "claim_count INTEGER NOT NULL DEFAULT 0," +
                            "PRIMARY KEY (uuid, reward_id)" +
                            ")"
            );
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_apt_players_total ON apt_players (total_seconds DESC)");
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_apt_players_name ON apt_players (name COLLATE NOCASE)");
        }
    }

    @Override
    public synchronized void close() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException ignored) {
            }
            connection = null;
        }
    }

    @Override
    public synchronized PlayerPlaytime loadPlayer(UUID uuid, String fallbackName) {
        String sql = "SELECT name, total_seconds, daily_seconds, weekly_seconds, last_day_key, last_week_key FROM apt_players WHERE uuid = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Map<String, Integer> claims = loadClaims(uuid);
                    return new PlayerPlaytime(
                            uuid,
                            rs.getString("name"),
                            rs.getLong("total_seconds"),
                            rs.getLong("daily_seconds"),
                            rs.getLong("weekly_seconds"),
                            rs.getLong("last_day_key"),
                            rs.getLong("last_week_key"),
                            claims
                    );
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("SQLite loadPlayer error: " + e.getMessage());
        }
        return new PlayerPlaytime(uuid, fallbackName);
    }

    @Override
    public synchronized Optional<PlayerPlaytime> findByName(String playerName) {
        String sql = "SELECT uuid, name, total_seconds, daily_seconds, weekly_seconds, last_day_key, last_week_key FROM apt_players WHERE LOWER(name) = LOWER(?) LIMIT 1";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, playerName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    UUID uuid = UUID.fromString(rs.getString("uuid"));
                    Map<String, Integer> claims = loadClaims(uuid);
                    return Optional.of(new PlayerPlaytime(
                            uuid,
                            rs.getString("name"),
                            rs.getLong("total_seconds"),
                            rs.getLong("daily_seconds"),
                            rs.getLong("weekly_seconds"),
                            rs.getLong("last_day_key"),
                            rs.getLong("last_week_key"),
                            claims
                    ));
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("SQLite findByName error: " + e.getMessage());
        }
        return Optional.empty();
    }

    @Override
    public synchronized void savePlayer(PlayerPlaytime data) {
        String upsertPlayer = "INSERT INTO apt_players (uuid, name, total_seconds, daily_seconds, weekly_seconds, last_day_key, last_week_key) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?) " +
                "ON CONFLICT(uuid) DO UPDATE SET " +
                "name = excluded.name, " +
                "total_seconds = excluded.total_seconds, " +
                "daily_seconds = excluded.daily_seconds, " +
                "weekly_seconds = excluded.weekly_seconds, " +
                "last_day_key = excluded.last_day_key, " +
                "last_week_key = excluded.last_week_key";
        String deleteClaims = "DELETE FROM apt_claims WHERE uuid = ?";
        String insertClaim = "INSERT INTO apt_claims (uuid, reward_id, claim_count) VALUES (?, ?, ?)";
        try {
            connection.setAutoCommit(false);
            try (PreparedStatement ps = connection.prepareStatement(upsertPlayer)) {
                ps.setString(1, data.getUuid().toString());
                ps.setString(2, data.getPlayerName());
                ps.setLong(3, data.getTotalSeconds());
                ps.setLong(4, data.getDailySeconds());
                ps.setLong(5, data.getWeeklySeconds());
                ps.setLong(6, data.getLastDayKey());
                ps.setLong(7, data.getLastWeekKey());
                ps.executeUpdate();
            }
            try (PreparedStatement del = connection.prepareStatement(deleteClaims)) {
                del.setString(1, data.getUuid().toString());
                del.executeUpdate();
            }
            if (!data.getClaimedRewards().isEmpty()) {
                try (PreparedStatement ins = connection.prepareStatement(insertClaim)) {
                    for (Map.Entry<String, Integer> entry : data.getClaimedRewards().entrySet()) {
                        ins.setString(1, data.getUuid().toString());
                        ins.setString(2, entry.getKey());
                        ins.setInt(3, entry.getValue());
                        ins.addBatch();
                    }
                    ins.executeBatch();
                }
            }
            connection.commit();
        } catch (SQLException e) {
            try {
                connection.rollback();
            } catch (SQLException ignored) {
            }
            plugin.getLogger().severe("SQLite savePlayer error: " + e.getMessage());
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (SQLException ignored) {
            }
        }
    }

    @Override
    public synchronized void deletePlayer(UUID uuid) {
        try {
            try (PreparedStatement ps1 = connection.prepareStatement("DELETE FROM apt_claims WHERE uuid = ?")) {
                ps1.setString(1, uuid.toString());
                ps1.executeUpdate();
            }
            try (PreparedStatement ps2 = connection.prepareStatement("DELETE FROM apt_players WHERE uuid = ?")) {
                ps2.setString(1, uuid.toString());
                ps2.executeUpdate();
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("SQLite deletePlayer error: " + e.getMessage());
        }
    }

    @Override
    public synchronized void wipeAll() {
        try (Statement stmt = connection.createStatement()) {
            stmt.executeUpdate("DELETE FROM apt_claims");
            stmt.executeUpdate("DELETE FROM apt_players");
        } catch (SQLException e) {
            plugin.getLogger().severe("SQLite wipeAll error: " + e.getMessage());
        }
    }

    @Override
    public synchronized List<PlayerPlaytime> loadAll() {
        List<PlayerPlaytime> list = new ArrayList<>();
        Map<UUID, Map<String, Integer>> allClaims = loadAllClaims();
        String sql = "SELECT uuid, name, total_seconds, daily_seconds, weekly_seconds, last_day_key, last_week_key FROM apt_players";
        try (Statement stmt = connection.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                UUID uuid = UUID.fromString(rs.getString("uuid"));
                list.add(new PlayerPlaytime(
                        uuid,
                        rs.getString("name"),
                        rs.getLong("total_seconds"),
                        rs.getLong("daily_seconds"),
                        rs.getLong("weekly_seconds"),
                        rs.getLong("last_day_key"),
                        rs.getLong("last_week_key"),
                        allClaims.getOrDefault(uuid, Map.of())
                ));
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("SQLite loadAll error: " + e.getMessage());
        }
        return list;
    }

    @Override
    public synchronized List<LeaderboardEntry> getTop(int limit) {
        List<LeaderboardEntry> entries = new ArrayList<>();
        String sql = "SELECT uuid, name, total_seconds FROM apt_players ORDER BY total_seconds DESC LIMIT ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                int rank = 1;
                while (rs.next()) {
                    entries.add(new LeaderboardEntry(
                            UUID.fromString(rs.getString("uuid")),
                            rs.getString("name"),
                            rs.getLong("total_seconds"),
                            rank++
                    ));
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("SQLite getTop error: " + e.getMessage());
        }
        return entries;
    }

    private Map<String, Integer> loadClaims(UUID uuid) throws SQLException {
        Map<String, Integer> claims = new HashMap<>();
        try (PreparedStatement ps = connection.prepareStatement("SELECT reward_id, claim_count FROM apt_claims WHERE uuid = ?")) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    claims.put(rs.getString("reward_id"), rs.getInt("claim_count"));
                }
            }
        }
        return claims;
    }

    private Map<UUID, Map<String, Integer>> loadAllClaims() {
        Map<UUID, Map<String, Integer>> map = new HashMap<>();
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT uuid, reward_id, claim_count FROM apt_claims")) {
            while (rs.next()) {
                UUID uuid = UUID.fromString(rs.getString("uuid"));
                map.computeIfAbsent(uuid, ignored -> new HashMap<>())
                        .put(rs.getString("reward_id"), rs.getInt("claim_count"));
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("SQLite loadAllClaims error: " + e.getMessage());
        }
        return map;
    }
}
