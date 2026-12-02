package id.advancedplaytime;

import id.advancedplaytime.api.PlaytimeAPI;
import id.advancedplaytime.command.PlaytimeCommand;
import id.advancedplaytime.config.ConfigManager;
import id.advancedplaytime.config.MessageManager;
import id.advancedplaytime.gui.AdminEditorGui;
import id.advancedplaytime.gui.GuiListener;
import id.advancedplaytime.gui.LeaderboardGui;
import id.advancedplaytime.gui.RewardDetailEditorGui;
import id.advancedplaytime.gui.RewardSubEditorGui;
import id.advancedplaytime.gui.RewardsGui;
import id.advancedplaytime.hook.PlaceholderApiHook;
import id.advancedplaytime.input.TextInputManager;
import id.advancedplaytime.listener.AfkActivityListener;
import id.advancedplaytime.listener.PlayerSessionListener;
import id.advancedplaytime.manager.ActionExecutor;
import id.advancedplaytime.manager.AfkManager;
import id.advancedplaytime.manager.LeaderboardManager;
import id.advancedplaytime.manager.PlaytimeManager;
import id.advancedplaytime.manager.RewardManager;
import id.advancedplaytime.storage.SqliteStorageProvider;
import id.advancedplaytime.storage.StorageMigrator;
import id.advancedplaytime.storage.StorageProvider;
import id.advancedplaytime.util.SchedulerAdapter;
import id.advancedplaytime.util.UpdateChecker;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public class AdvancedPlaytimePlugin extends JavaPlugin {

    private SchedulerAdapter scheduler;
    private ConfigManager configManager;
    private MessageManager messageManager;
    private StorageMigrator storageMigrator;
    private volatile StorageProvider storageProvider;
    private AfkManager afkManager;
    private PlaytimeManager playtimeManager;
    private ActionExecutor actionExecutor;
    private RewardManager rewardManager;
    private LeaderboardManager leaderboardManager;
    private GuiListener guiListener;
    private TextInputManager textInputManager;
    private RewardsGui rewardsGui;
    private LeaderboardGui leaderboardGui;
    private AdminEditorGui adminEditorGui;
    private RewardDetailEditorGui rewardDetailEditorGui;
    private RewardSubEditorGui rewardSubEditorGui;
    private UpdateChecker updateChecker;
    private PlaceholderApiHook placeholderApiHook;

    @Override
    public void onEnable() {
        this.scheduler = new SchedulerAdapter(this);
        this.configManager = new ConfigManager(this);
        this.configManager.load();

        this.messageManager = new MessageManager(this);
        this.messageManager.load(configManager.getLanguage());

        this.storageMigrator = new StorageMigrator(this);
        initStorage();

        this.afkManager = new AfkManager(this);
        this.playtimeManager = new PlaytimeManager(this);
        this.actionExecutor = new ActionExecutor(this);
        this.rewardManager = new RewardManager(this);
        this.rewardManager.load();

        this.leaderboardManager = new LeaderboardManager(this);
        this.guiListener = new GuiListener(this);
        this.textInputManager = new TextInputManager(this);
        this.rewardsGui = new RewardsGui(this);
        this.leaderboardGui = new LeaderboardGui(this);
        this.adminEditorGui = new AdminEditorGui(this);
        this.rewardDetailEditorGui = new RewardDetailEditorGui(this);
        this.rewardSubEditorGui = new RewardSubEditorGui(this);
        this.updateChecker = new UpdateChecker(this);

        PlaytimeAPI.bind(this);

        Bukkit.getPluginManager().registerEvents(new PlayerSessionListener(this), this);
        Bukkit.getPluginManager().registerEvents(new AfkActivityListener(this), this);
        Bukkit.getPluginManager().registerEvents(guiListener, this);
        Bukkit.getPluginManager().registerEvents(textInputManager.getAnvilTextInput(), this);

        PluginCommand cmd = getCommand("playtime");
        if (cmd != null) {
            PlaytimeCommand handler = new PlaytimeCommand(this);
            cmd.setExecutor(handler);
            cmd.setTabCompleter(handler);
        }

        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            this.placeholderApiHook = new PlaceholderApiHook(this);
            this.placeholderApiHook.register();
        }

        this.playtimeManager.loadOnlinePlayers();
        this.leaderboardManager.refreshAsync();
        this.updateChecker.checkAsync();
        startTasks();
    }

    @Override
    public void onDisable() {
        if (scheduler != null) {
            scheduler.cancelAll();
        }
        if (textInputManager != null) {
            textInputManager.clear();
        }
        if (placeholderApiHook != null) {
            placeholderApiHook.unregister();
        }
        if (playtimeManager != null && storageProvider != null) {
            playtimeManager.saveAllOnlineSync();
        }
        if (storageProvider != null) {
            storageProvider.close();
        }
        if (afkManager != null) {
            afkManager.clear();
        }
        PlaytimeAPI.bind(null);
    }

    private void initStorage() {
        String type = configManager.getStorageType();
        StorageProvider provider = storageMigrator.createProvider(type);
        try {
            provider.init();
            this.storageProvider = provider;
        } catch (Exception e) {
            getLogger().severe("Failed to initialize " + type + " storage, falling back to SQLITE: " + e.getMessage());
            StorageProvider fallback = new SqliteStorageProvider(this);
            try {
                fallback.init();
                this.storageProvider = fallback;
            } catch (Exception ex) {
                getLogger().severe("Fatal storage initialization error: " + ex.getMessage());
                Bukkit.getPluginManager().disablePlugin(this);
            }
        }
    }

    private void startTasks() {
        scheduler.runAsyncTimer(() -> {
            playtimeManager.tickSecond();
            afkManager.checkAll();
            guiListener.tickLiveRefresh();
        }, 1L, 1L);

        scheduler.runAsyncTimer(
                () -> rewardManager.checkOnlinePlayers(),
                configManager.getRewardCheckIntervalSeconds(),
                configManager.getRewardCheckIntervalSeconds()
        );

        scheduler.runAsyncTimer(
                () -> playtimeManager.saveAllOnlineSync(),
                configManager.getAutoSaveIntervalSeconds(),
                configManager.getAutoSaveIntervalSeconds()
        );

        scheduler.runAsyncTimer(
                () -> leaderboardManager.refreshNow(),
                configManager.getLeaderboardRefreshSeconds(),
                configManager.getLeaderboardRefreshSeconds()
        );
    }

    public void reloadAll() {
        scheduler.cancelAll();
        configManager.load();
        messageManager.load(configManager.getLanguage());
        rewardManager.load();
        leaderboardManager.refreshAsync();
        startTasks();
    }

    public synchronized void swapStorageProvider(StorageProvider newProvider) {
        StorageProvider old = this.storageProvider;
        this.storageProvider = newProvider;
        if (old != null && old != newProvider) {
            old.close();
        }
    }

    public SchedulerAdapter getScheduler() {
        return scheduler;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public MessageManager getMessageManager() {
        return messageManager;
    }

    public StorageMigrator getStorageMigrator() {
        return storageMigrator;
    }

    public StorageProvider getStorageProvider() {
        return storageProvider;
    }

    public AfkManager getAfkManager() {
        return afkManager;
    }

    public PlaytimeManager getPlaytimeManager() {
        return playtimeManager;
    }

    public ActionExecutor getActionExecutor() {
        return actionExecutor;
    }

    public RewardManager getRewardManager() {
        return rewardManager;
    }

    public LeaderboardManager getLeaderboardManager() {
        return leaderboardManager;
    }

    public GuiListener getGuiListener() {
        return guiListener;
    }

    public TextInputManager getTextInputManager() {
        return textInputManager;
    }

    public RewardsGui getRewardsGui() {
        return rewardsGui;
    }

    public LeaderboardGui getLeaderboardGui() {
        return leaderboardGui;
    }

    public AdminEditorGui getAdminEditorGui() {
        return adminEditorGui;
    }

    public RewardDetailEditorGui getRewardDetailEditorGui() {
        return rewardDetailEditorGui;
    }

    public RewardSubEditorGui getRewardSubEditorGui() {
        return rewardSubEditorGui;
    }

    public UpdateChecker getUpdateChecker() {
        return updateChecker;
    }
}
