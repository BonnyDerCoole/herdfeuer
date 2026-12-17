package de.ron.herdfeuer.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TeleportCooldownTest {
    @Test
    void cooldownStartsAfterTeleport() {
        long now = 10_000L;
        long readyAt = TeleportCooldown.readyAt(now, 60);
        assertEquals(70_000L, readyAt);
        assertFalse(TeleportCooldown.canTeleport(readyAt, now));
        assertFalse(TeleportCooldown.canTeleport(readyAt, 69_999L));
        assertTrue(TeleportCooldown.canTeleport(readyAt, 70_000L));
        assertTrue(TeleportCooldown.canTeleport(readyAt, 80_000L));
    }

    @Test
    void zeroCooldownAllowsImmediateTeleport() {
        long readyAt = TeleportCooldown.readyAt(5_000L, 0);
        assertTrue(TeleportCooldown.canTeleport(readyAt, 5_000L));
    }

    @Test
    void remainingMillisAndSecondsRoundUp() {
        assertEquals(60_000L, TeleportCooldown.remainingMillis(70_000L, 10_000L));
        assertEquals(0L, TeleportCooldown.remainingMillis(70_000L, 70_000L));
        assertEquals(0L, TeleportCooldown.remainingMillis(70_000L, 90_000L));
        assertEquals(0, TeleportCooldown.remainingSecondsRoundedUp(0L));
        assertEquals(1, TeleportCooldown.remainingSecondsRoundedUp(1L));
        assertEquals(1, TeleportCooldown.remainingSecondsRoundedUp(1000L));
        assertEquals(2, TeleportCooldown.remainingSecondsRoundedUp(1001L));
        assertEquals(60, TeleportCooldown.remainingSecondsRoundedUp(60_000L));
    }
}
