package id.advancedplaytime.util;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TimeFormatter {

    private static final Pattern DURATION_PATTERN = Pattern.compile("(\\d+)([wdhmsj])");

    private TimeFormatter() {
    }

    public static String format(long totalSeconds, String dUnit, String hUnit, String mUnit, String sUnit) {
        long seconds = Math.max(0L, totalSeconds);
        long days = seconds / 86400L;
        seconds %= 86400L;
        long hours = seconds / 3600L;
        seconds %= 3600L;
        long minutes = seconds / 60L;
        seconds %= 60L;

        StringBuilder builder = new StringBuilder();
        if (days > 0) {
            builder.append(days).append(dUnit).append(' ');
        }
        if (hours > 0 || days > 0) {
            builder.append(hours).append(hUnit).append(' ');
        }
        if (minutes > 0 || hours > 0 || days > 0) {
            builder.append(minutes).append(mUnit).append(' ');
        }
        builder.append(seconds).append(sUnit);
        return builder.toString().trim();
    }

    public static long parseDurationSeconds(String input) {
        if (input == null || input.isBlank()) {
            return -1L;
        }
        String normalized = input.trim().toLowerCase(Locale.ROOT);
        if (normalized.matches("\\d+")) {
            try {
                return Long.parseLong(normalized);
            } catch (NumberFormatException ignored) {
                return -1L;
            }
        }
        Matcher matcher = DURATION_PATTERN.matcher(normalized);
        long total = 0L;
        int matchedLength = 0;
        while (matcher.find()) {
            long value;
            try {
                value = Long.parseLong(matcher.group(1));
            } catch (NumberFormatException ignored) {
                return -1L;
            }
            matchedLength += matcher.group(0).length();
            switch (matcher.group(2)) {
                case "w" -> total += value * 604800L;
                case "d" -> total += value * 86400L;
                case "h", "j" -> total += value * 3600L;
                case "m" -> total += value * 60L;
                case "s" -> total += value;
                default -> {
                    return -1L;
                }
            }
        }
        if (matchedLength != normalized.length()) {
            return -1L;
        }
        return total;
    }

    public static String buildProgressBar(
            double progress,
            int length,
            String filledSymbol,
            String emptySymbol,
            String filledColor,
            String emptyColor
    ) {
        double clamped = Math.max(0.0, Math.min(1.0, progress));
        int safeLength = Math.max(1, length);
        int filled = (int) Math.round(clamped * safeLength);
        StringBuilder builder = new StringBuilder();
        builder.append(filledColor);
        for (int i = 0; i < filled; i++) {
            builder.append(filledSymbol);
        }
        builder.append(emptyColor);
        for (int i = filled; i < safeLength; i++) {
            builder.append(emptySymbol);
        }
        return builder.toString();
    }
}
