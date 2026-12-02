package id.advancedplaytime.util;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.entity.Player;

public final class SoundUtil {

    private SoundUtil() {
    }

    public static void play(Player player, boolean enabled, String soundKey, float volume, float pitch) {
        if (!enabled || player == null || soundKey == null || soundKey.isBlank()) {
            return;
        }
        try {
            String normalized = soundKey.contains(":") ? soundKey.toLowerCase() : "minecraft:" + soundKey.toLowerCase();
            Sound sound = Sound.sound(Key.key(normalized), Sound.Source.MASTER, volume, pitch);
            player.playSound(sound);
        } catch (IllegalArgumentException ignored) {
        }
    }
}
