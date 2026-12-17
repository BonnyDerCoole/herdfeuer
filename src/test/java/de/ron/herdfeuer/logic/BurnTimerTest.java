package de.ron.herdfeuer.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BurnTimerTest {
    @Test
    void tenMinutesAreTwelveThousandTicks() {
        assertEquals(12_000L, BurnTimer.secondsToTicks(600));
    }

    @Test
    void burningStopsExactlyAtEndTime() {
        assertTrue(BurnTimer.isBurning(true, 1000L, 999L));
        assertFalse(BurnTimer.isBurning(true, 1000L, 1000L));
        assertFalse(BurnTimer.isBurning(true, 1000L, 1001L));
        assertFalse(BurnTimer.isBurning(false, 1000L, 0L));
    }

    @Test
    void remainingTicksNeverGoNegative() {
        assertEquals(250L, BurnTimer.remainingTicks(1000L, 750L));
        assertEquals(0L, BurnTimer.remainingTicks(1000L, 1000L));
        assertEquals(0L, BurnTimer.remainingTicks(1000L, 5000L));
    }

    @Test
    void remainingSecondsRoundUp() {
        assertEquals(0L, BurnTimer.remainingSecondsRoundedUp(0L));
        assertEquals(1L, BurnTimer.remainingSecondsRoundedUp(1L));
        assertEquals(1L, BurnTimer.remainingSecondsRoundedUp(20L));
        assertEquals(2L, BurnTimer.remainingSecondsRoundedUp(21L));
        assertEquals(600L, BurnTimer.remainingSecondsRoundedUp(12_000L));
    }

    @Test
    void formattingUsesMinutesAndHours() {
        assertEquals("00:00", BurnTimer.formatTicks(0L));
        assertEquals("00:01", BurnTimer.formatTicks(1L));
        assertEquals("00:59", BurnTimer.formatTicks(59L * 20L));
        assertEquals("10:00", BurnTimer.formatTicks(12_000L));
        assertEquals("09:42", BurnTimer.formatTicks(9L * 1200L + 42L * 20L));
        assertEquals("1:01:01", BurnTimer.formatTicks(3661L * 20L));
    }
}
