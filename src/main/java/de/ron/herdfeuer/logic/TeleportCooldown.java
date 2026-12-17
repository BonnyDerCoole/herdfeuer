package de.ron.herdfeuer.logic;

/**
 * Pure cooldown arithmetic. Timestamps are wall-clock milliseconds so that the cooldown survives restarts.
 */
public final class TeleportCooldown {
    private TeleportCooldown() {
    }

    public static long readyAt(long nowMillis, int cooldownSeconds) {
        return nowMillis + Math.max(0, cooldownSeconds) * 1000L;
    }

    public static long remainingMillis(long readyAtMillis, long nowMillis) {
        return Math.max(0L, readyAtMillis - nowMillis);
    }

    public static boolean canTeleport(long readyAtMillis, long nowMillis) {
        return nowMillis >= readyAtMillis;
    }

    public static int remainingSecondsRoundedUp(long remainingMillis) {
        if (remainingMillis <= 0L) {
            return 0;
        }
        return (int) ((remainingMillis + 999L) / 1000L);
    }
}
