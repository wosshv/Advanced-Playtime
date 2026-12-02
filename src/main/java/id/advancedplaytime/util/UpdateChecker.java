package id.advancedplaytime.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import id.advancedplaytime.AdvancedPlaytimePlugin;
import org.bukkit.entity.Player;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class UpdateChecker {

    public static final String MODRINTH_PROJECT_ID = "JSvV7vKg";
    public static final String MODRINTH_API_TEMPLATE = "https://api.modrinth.com/v2/project/%s/version";
    public static final String MODRINTH_PAGE_TEMPLATE = "https://modrinth.com/plugin/%s";

    private final AdvancedPlaytimePlugin plugin;
    private final HttpClient httpClient;
    private volatile String latestVersion;
    private volatile boolean updateAvailable;

    public UpdateChecker(AdvancedPlaytimePlugin plugin) {
        this.plugin = plugin;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(8))
                .build();
        this.latestVersion = null;
        this.updateAvailable = false;
    }

    public void checkAsync() {
        if (!plugin.getConfigManager().isUpdateCheckerEnabled()) {
            return;
        }
        if (MODRINTH_PROJECT_ID == null || MODRINTH_PROJECT_ID.isBlank() || MODRINTH_PROJECT_ID.equals("YOUR_MODRINTH_PROJECT_ID")) {
            return;
        }
        plugin.getScheduler().runAsync(this::fetchLatestVersion);
    }

    private void fetchLatestVersion() {
        try {
            String url = String.format(MODRINTH_API_TEMPLATE, MODRINTH_PROJECT_ID);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .header("User-Agent", "AdvancedPlaytime/" + getCurrentVersion())
                    .header("Accept", "application/json")
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200 || response.body() == null || response.body().isBlank()) {
                return;
            }

            JsonElement parsed = JsonParser.parseString(response.body());
            if (!parsed.isJsonArray()) {
                return;
            }
            JsonArray versions = parsed.getAsJsonArray();
            if (versions.isEmpty()) {
                return;
            }

            String foundVersion = null;
            for (JsonElement element : versions) {
                if (!element.isJsonObject()) {
                    continue;
                }
                JsonObject obj = element.getAsJsonObject();
                String versionType = obj.has("version_type") ? obj.get("version_type").getAsString() : "release";
                if (!"release".equalsIgnoreCase(versionType)) {
                    continue;
                }
                if (obj.has("version_number")) {
                    foundVersion = obj.get("version_number").getAsString();
                    break;
                }
            }

            if (foundVersion == null && versions.get(0).isJsonObject()) {
                JsonObject first = versions.get(0).getAsJsonObject();
                if (first.has("version_number")) {
                    foundVersion = first.get("version_number").getAsString();
                }
            }

            if (foundVersion != null && isNewerVersion(foundVersion, getCurrentVersion())) {
                this.latestVersion = foundVersion;
                this.updateAvailable = true;
                plugin.getLogger().info("A new version of AdvancedPlaytime is available: " + foundVersion
                        + " (current: " + getCurrentVersion() + ")");
                plugin.getLogger().info("Download: " + getDownloadUrl());
            } else {
                this.latestVersion = foundVersion;
                this.updateAvailable = false;
            }
        } catch (Exception ignored) {
        }
    }

    public void notifyIfAvailable(Player player) {
        if (!updateAvailable || latestVersion == null || !plugin.getConfigManager().isUpdateCheckerNotifyOps()) {
            return;
        }
        if (!player.isOp() && !player.hasPermission("advancedplaytime.admin")) {
            return;
        }
        String msg = plugin.getMessageManager().getPrefix()
                + "<yellow>A new version is available: <green>" + latestVersion
                + " <dark_gray>| <gray>Current: <white>" + getCurrentVersion()
                + " <dark_gray>| <aqua><click:open_url:'" + getDownloadUrl() + "'>" + getDownloadUrl() + "</click>";
        plugin.getScheduler().runForPlayerDelayed(player, () -> player.sendMessage(plugin.getMessageManager().parse(msg)), 40L);
    }

    public boolean isUpdateAvailable() {
        return updateAvailable;
    }

    public String getLatestVersion() {
        return latestVersion;
    }

    public String getCurrentVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    public String getDownloadUrl() {
        return String.format(MODRINTH_PAGE_TEMPLATE, MODRINTH_PROJECT_ID);
    }

    private boolean isNewerVersion(String remote, String current) {
        int[] r = parseSemver(remote);
        int[] c = parseSemver(current);
        int max = Math.max(r.length, c.length);
        for (int i = 0; i < max; i++) {
            int rv = i < r.length ? r[i] : 0;
            int cv = i < c.length ? c[i] : 0;
            if (rv > cv) {
                return true;
            }
            if (rv < cv) {
                return false;
            }
        }
        return false;
    }

    private int[] parseSemver(String raw) {
        if (raw == null || raw.isBlank()) {
            return new int[]{0};
        }
        String cleaned = raw.trim();
        if (cleaned.startsWith("v") || cleaned.startsWith("V")) {
            cleaned = cleaned.substring(1);
        }
        int dash = cleaned.indexOf('-');
        if (dash >= 0) {
            cleaned = cleaned.substring(0, dash);
        }
        String[] parts = cleaned.split("\\.");
        int[] nums = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            try {
                nums[i] = Integer.parseInt(parts[i].replaceAll("[^0-9]", ""));
            } catch (NumberFormatException ignored) {
                nums[i] = 0;
            }
        }
        return nums;
    }
}
