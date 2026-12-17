package de.ron.herdfeuer.logic;

import java.util.Locale;

/**
 * Pure time calculations for Herdfeuer burn timers. All values are in Minecraft ticks (20 ticks = 1 second).
 */
public final class BurnTimer {
    public static final long TICKS_PER_SECOND = 20L;

    private BurnTimer() {
    }

    public static long secondsToTicks(long seconds) {
        return Math.max(0L, seconds) * TICKS_PER_SECOND;
    }

    public static long remainingTicks(long burnEndTime, long now) {
        return Math.max(0L, burnEndTime - now);
    }

    public static boolean isBurning(boolean lit, long burnEndTime, long now) {
        return lit && now < burnEndTime;
    }

    public static long remainingSecondsRoundedUp(long remainingTicks) {
        if (remainingTicks <= 0L) {
            return 0L;
        }
        return (remainingTicks + TICKS_PER_SECOND - 1L) / TICKS_PER_SECOND;
    }

    /**
     * Formats a tick amount as MM:SS, or H:MM:SS for durations of one hour or more.
     */
    public static String formatTicks(long ticks) {
        long totalSeconds = remainingSecondsRoundedUp(ticks);
        long hours = totalSeconds / 3600L;
        long minutes = (totalSeconds % 3600L) / 60L;
        long seconds = totalSeconds % 60L;
        if (hours > 0L) {
            return String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds);
        }
        return String.format(Locale.ROOT, "%02d:%02d", minutes, seconds);
    }
}
