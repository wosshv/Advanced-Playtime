package id.advancedplaytime.storage;

import id.advancedplaytime.AdvancedPlaytimePlugin;
import id.advancedplaytime.model.PlayerPlaytime;

import java.util.List;

public class StorageMigrator {

    private final AdvancedPlaytimePlugin plugin;

    public StorageMigrator(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
    }

    public int migrate(StorageProvider source, StorageProvider target) throws Exception {
        target.init();
        List<PlayerPlaytime> records = source.loadAll();
        for (PlayerPlaytime record : records) {
            target.savePlayer(record);
        }
        return records.size();
    }

    public StorageProvider createProvider(String type) {
        return switch (type.toUpperCase()) {
            case "YAML" -> new YamlStorageProvider(plugin);
            case "MYSQL" -> new MysqlStorageProvider(plugin);
            default -> new SqliteStorageProvider(plugin);
        };
    }
}
