package de.ron.herdfeuer.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HerdfeuerConfigTest {
    @TempDir
    Path tempDir;

    @Test
    void defaultsAreWrittenWhenFileIsMissing() throws Exception {
        Path file = tempDir.resolve("config").resolve("herdfeuer.json");
        HerdfeuerConfig config = HerdfeuerConfig.load(file);

        assertEquals(600, config.burnDurationSeconds);
        assertEquals(16, config.auraRadius);
        assertEquals(60, config.teleportCooldownSeconds);
        assertEquals(4.0, config.mobDamage);
        assertEquals(12_000L, config.burnDurationTicks());
        assertTrue(Files.exists(file));
        String json = Files.readString(file, StandardCharsets.UTF_8);
        assertTrue(json.contains("\"burnDurationSeconds\": 600"));
    }

    @Test
    void customValuesRoundTrip() throws Exception {
        Path file = tempDir.resolve("herdfeuer.json");
        Files.writeString(file, """
                {
                  "burnDurationSeconds": 300,
                  "auraRadius": 24,
                  "teleportCooldownSeconds": 30,
                  "mobDamage": 6.5,
                  "fireLinkRange": 40,
                  "waystoneLinkRange": 20,
                  "teleportProximity": 12,
                  "amuletCooldownSeconds": 45,
                  "fireMaxIntegrity": 150.0,
                  "fireAlertIntervalSeconds": 5
                }
                """, StandardCharsets.UTF_8);

        HerdfeuerConfig config = HerdfeuerConfig.load(file);
        assertEquals(300, config.burnDurationSeconds);
        assertEquals(24, config.auraRadius);
        assertEquals(30, config.teleportCooldownSeconds);
        assertEquals(6.5, config.mobDamage);
        assertEquals(40, config.fireLinkRange);
        assertEquals(20, config.waystoneLinkRange);
        assertEquals(12, config.teleportProximity);
        assertEquals(45, config.amuletCooldownSeconds);
        assertEquals(150.0, config.fireMaxIntegrity);
        assertEquals(5, config.fireAlertIntervalSeconds);
        assertEquals(13.0f, config.mobFireDamage());
    }

    @Test
    void brokenJsonFallsBackToDefaults() throws Exception {
        Path file = tempDir.resolve("herdfeuer.json");
        Files.writeString(file, "{ this is not json", StandardCharsets.UTF_8);

        HerdfeuerConfig config = HerdfeuerConfig.load(file);
        assertEquals(600, config.burnDurationSeconds);
        assertEquals(16, config.auraRadius);
        String rewritten = Files.readString(file, StandardCharsets.UTF_8);
        assertTrue(rewritten.contains("\"auraRadius\": 16"));
    }

    @Test
    void zeroIsAllowedForSettingsWithZeroMinimum() {
        HerdfeuerConfig config = new HerdfeuerConfig();
        config.mobDamage = 0.0;
        config.teleportCooldownSeconds = 0;
        config.fireAlertIntervalSeconds = 0;
        config.amuletCooldownSeconds = 0;
        config.sanitize();

        assertEquals(0.0, config.mobDamage);
        assertEquals(0, config.teleportCooldownSeconds);
        assertEquals(0, config.fireAlertIntervalSeconds);
        assertEquals(0, config.amuletCooldownSeconds);
    }

    @Test
    void outOfRangeValuesAreClamped() {
        HerdfeuerConfig config = new HerdfeuerConfig();
        config.burnDurationSeconds = 1;
        config.auraRadius = 9999;
        config.teleportCooldownSeconds = -5;
        config.fireLinkRange = 0;
        config.teleportProximity = 500;
        config.fireMaxIntegrity = 1.0;
        config.sanitize();

        assertEquals(10, config.burnDurationSeconds);
        assertEquals(64, config.auraRadius);
        assertEquals(0, config.teleportCooldownSeconds);
        assertEquals(1, config.fireLinkRange);
        assertEquals(64, config.teleportProximity);
        assertEquals(20.0, config.fireMaxIntegrity);
    }
}
