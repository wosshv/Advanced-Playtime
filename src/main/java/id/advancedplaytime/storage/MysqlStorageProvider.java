package id.advancedplaytime.storage;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import id.advancedplaytime.AdvancedPlaytimePlugin;
import id.advancedplaytime.model.LeaderboardEntry;
import id.advancedplaytime.model.PlayerPlaytime;
import org.bukkit.configuration.file.FileConfiguration;

import java.sql.Connection;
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

public class MysqlStorageProvider implements StorageProvider {

    private final AdvancedPlaytimePlugin plugin;
    private HikariDataSource dataSource;
    private String playersTable;
    private String claimsTable;

    public MysqlStorageProvider(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getType() {
        return "MYSQL";
    }

    @Override
    public void init() throws Exception {
        FileConfiguration cfg = plugin.getConfigManager().getConfig();
        String host = cfg.getString("storage.mysql.host", "127.0.0.1");
        int port = cfg.getInt("storage.mysql.port", 3306);
        String database = cfg.getString("storage.mysql.database", "advanced_playtime");
        String username = cfg.getString("storage.mysql.username", "root");
        String password = cfg.getString("storage.mysql.password", "");
        String prefix = cfg.getString("storage.mysql.table-prefix", "apt_").replaceAll("[^a-zA-Z0-9_]", "");
        boolean useSsl = cfg.getBoolean("storage.mysql.use-ssl", false);
        int poolSize = Math.max(2, cfg.getInt("storage.mysql.pool-size", 10));

        this.playersTable = prefix + "players";
        this.claimsTable = prefix + "claims";

        HikariConfig hikari = new HikariConfig();
        hikari.setJdbcUrl("jdbc:mysql://" + host + ":" + port + "/" + database + "?useSSL=" + useSsl + "&autoReconnect=true&useUnicode=true&characterEncoding=utf8");
        hikari.setUsername(username);
        hikari.setPassword(password);
        hikari.setMaximumPoolSize(poolSize);
        hikari.setPoolName("AdvancedPlaytime-MySQL");
        hikari.addDataSourceProperty("cachePrepStmts", "true");
        hikari.addDataSourceProperty("prepStmtCacheSize", "250");
        hikari.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");

        this.dataSource = new HikariDataSource(hikari);

        try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS " + playersTable + " (" +
                            "uuid VARCHAR(36) PRIMARY KEY," +
                            "name VARCHAR(32) NOT NULL," +
                            "total_seconds BIGINT NOT NULL DEFAULT 0," +
                            "daily_seconds BIGINT NOT NULL DEFAULT 0," +
                            "weekly_seconds BIGINT NOT NULL DEFAULT 0," +
                            "last_day_key BIGINT NOT NULL DEFAULT 0," +
                            "last_week_key BIGINT NOT NULL DEFAULT 0," +
                            "INDEX idx_total (total_seconds)," +
                            "INDEX idx_name (name)" +
                            ")"
            );
            stmt.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS " + claimsTable + " (" +
                            "uuid VARCHAR(36) NOT NULL," +
                            "reward_id VARCHAR(64) NOT NULL," +
                            "claim_count INT NOT NULL DEFAULT 0," +
                            "PRIMARY KEY (uuid, reward_id)" +
                            ")"
            );
        }
    }

    @Override
    public void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }

    @Override
    public PlayerPlaytime loadPlayer(UUID uuid, String fallbackName) {
        String sql = "SELECT name, total_seconds, daily_seconds, weekly_seconds, last_day_key, last_week_key FROM " + playersTable + " WHERE uuid = ?";
        try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Map<String, Integer> claims = loadClaims(conn, uuid);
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
            plugin.getLogger().severe("MySQL loadPlayer error: " + e.getMessage());
        }
        return new PlayerPlaytime(uuid, fallbackName);
    }

    @Override
    public Optional<PlayerPlaytime> findByName(String playerName) {
        String sql = "SELECT uuid, name, total_seconds, daily_seconds, weekly_seconds, last_day_key, last_week_key FROM " + playersTable + " WHERE LOWER(name) = LOWER(?) LIMIT 1";
        try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, playerName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    UUID uuid = UUID.fromString(rs.getString("uuid"));
                    Map<String, Integer> claims = loadClaims(conn, uuid);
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
            plugin.getLogger().severe("MySQL findByName error: " + e.getMessage());
        }
        return Optional.empty();
    }

    @Override
    public void savePlayer(PlayerPlaytime data) {
        String upsert = "INSERT INTO " + playersTable + " (uuid, name, total_seconds, daily_seconds, weekly_seconds, last_day_key, last_week_key) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE " +
                "name = VALUES(name), " +
                "total_seconds = VALUES(total_seconds), " +
                "daily_seconds = VALUES(daily_seconds), " +
                "weekly_seconds = VALUES(weekly_seconds), " +
                "last_day_key = VALUES(last_day_key), " +
                "last_week_key = VALUES(last_week_key)";
        String deleteClaims = "DELETE FROM " + claimsTable + " WHERE uuid = ?";
        String insertClaim = "INSERT INTO " + claimsTable + " (uuid, reward_id, claim_count) VALUES (?, ?, ?)";
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(upsert)) {
                ps.setString(1, data.getUuid().toString());
                ps.setString(2, data.getPlayerName());
                ps.setLong(3, data.getTotalSeconds());
                ps.setLong(4, data.getDailySeconds());
                ps.setLong(5, data.getWeeklySeconds());
                ps.setLong(6, data.getLastDayKey());
                ps.setLong(7, data.getLastWeekKey());
                ps.executeUpdate();
            }
            try (PreparedStatement del = conn.prepareStatement(deleteClaims)) {
                del.setString(1, data.getUuid().toString());
                del.executeUpdate();
            }
            if (!data.getClaimedRewards().isEmpty()) {
                try (PreparedStatement ins = conn.prepareStatement(insertClaim)) {
                    for (Map.Entry<String, Integer> entry : data.getClaimedRewards().entrySet()) {
                        ins.setString(1, data.getUuid().toString());
                        ins.setString(2, entry.getKey());
                        ins.setInt(3, entry.getValue());
                        ins.addBatch();
                    }
                    ins.executeBatch();
                }
            }
            conn.commit();
        } catch (SQLException e) {
            plugin.getLogger().severe("MySQL savePlayer error: " + e.getMessage());
        }
    }

    @Override
    public void deletePlayer(UUID uuid) {
        try (Connection conn = dataSource.getConnection()) {
            try (PreparedStatement ps1 = conn.prepareStatement("DELETE FROM " + claimsTable + " WHERE uuid = ?")) {
                ps1.setString(1, uuid.toString());
                ps1.executeUpdate();
            }
            try (PreparedStatement ps2 = conn.prepareStatement("DELETE FROM " + playersTable + " WHERE uuid = ?")) {
                ps2.setString(1, uuid.toString());
                ps2.executeUpdate();
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("MySQL deletePlayer error: " + e.getMessage());
        }
    }

    @Override
    public void wipeAll() {
        try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("DELETE FROM " + claimsTable);
            stmt.executeUpdate("DELETE FROM " + playersTable);
        } catch (SQLException e) {
            plugin.getLogger().severe("MySQL wipeAll error: " + e.getMessage());
        }
    }

    @Override
    public List<PlayerPlaytime> loadAll() {
        List<PlayerPlaytime> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection()) {
            Map<UUID, Map<String, Integer>> allClaims = loadAllClaims(conn);
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT uuid, name, total_seconds, daily_seconds, weekly_seconds, last_day_key, last_week_key FROM " + playersTable)) {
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
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("MySQL loadAll error: " + e.getMessage());
        }
        return list;
    }

    @Override
    public List<LeaderboardEntry> getTop(int limit) {
        List<LeaderboardEntry> entries = new ArrayList<>();
        String sql = "SELECT uuid, name, total_seconds FROM " + playersTable + " ORDER BY total_seconds DESC LIMIT ?";
        try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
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
            plugin.getLogger().severe("MySQL getTop error: " + e.getMessage());
        }
        return entries;
    }

    private Map<String, Integer> loadClaims(Connection conn, UUID uuid) throws SQLException {
        Map<String, Integer> claims = new HashMap<>();
        try (PreparedStatement ps = conn.prepareStatement("SELECT reward_id, claim_count FROM " + claimsTable + " WHERE uuid = ?")) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    claims.put(rs.getString("reward_id"), rs.getInt("claim_count"));
                }
            }
        }
        return claims;
    }

    private Map<UUID, Map<String, Integer>> loadAllClaims(Connection conn) throws SQLException {
        Map<UUID, Map<String, Integer>> map = new HashMap<>();
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT uuid, reward_id, claim_count FROM " + claimsTable)) {
            while (rs.next()) {
                UUID uuid = UUID.fromString(rs.getString("uuid"));
                map.computeIfAbsent(uuid, ignored -> new HashMap<>())
                        .put(rs.getString("reward_id"), rs.getInt("claim_count"));
            }
        }
        return map;
    }
}
