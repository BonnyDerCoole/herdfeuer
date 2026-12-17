package de.ron.herdfeuer.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Server-side JSON configuration. Pure Java (plus Gson) so it can be unit tested without Minecraft.
 */
public final class HerdfeuerConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** How long a freshly lit Herdfeuer burns, in seconds. */
    public int burnDurationSeconds = 600;
    /** Radius in blocks for regeneration, spawn protection and "standing at a fire". */
    public int auraRadius = 16;
    /** Cooldown between teleports, in seconds. */
    public int teleportCooldownSeconds = 60;
    /** Damage of an Aschengeist against players. */
    public double mobDamage = 4.0;
    /** Maximum distance for a direct fire-to-fire connection, in blocks. */
    public int fireLinkRange = 32;
    /** Maximum distance for a fire-to-waystone or waystone-to-waystone connection, in blocks. */
    public int waystoneLinkRange = 24;
    /** How close a player must stand to a burning fire to use the network without an amulet. */
    public int teleportProximity = 16;
    /** Cooldown of the Glutamulett shield after it blocks one attack, in seconds. */
    public int amuletCooldownSeconds = 30;
    /** Integrity of a burning fire; Aschengeister reduce it. */
    public double fireMaxIntegrity = 100.0;
    /** Minimum delay between "fire under attack" chat alerts for the same fire, in seconds. */
    public int fireAlertIntervalSeconds = 10;

    public long burnDurationTicks() {
        return secondsToTicks(burnDurationSeconds);
    }

    public static long secondsToTicks(int seconds) {
        return Math.max(1, seconds) * 20L;
    }

    public float mobFireDamage() {
        return (float) (mobDamage * 2.0);
    }

    public void sanitize() {
        burnDurationSeconds = clampInt(burnDurationSeconds, 10, 86400, 600);
        auraRadius = clampInt(auraRadius, 1, 64, 16);
        teleportCooldownSeconds = clampInt(teleportCooldownSeconds, 0, 86400, 60);
        mobDamage = clampDouble(mobDamage, 0.0, 100.0, 4.0);
        fireLinkRange = clampInt(fireLinkRange, 1, 128, 32);
        waystoneLinkRange = clampInt(waystoneLinkRange, 1, 128, 24);
        teleportProximity = clampInt(teleportProximity, 0, 64, 16);
        amuletCooldownSeconds = clampInt(amuletCooldownSeconds, 0, 3600, 30);
        fireMaxIntegrity = clampDouble(fireMaxIntegrity, 20.0, 10000.0, 100.0);
        fireAlertIntervalSeconds = clampInt(fireAlertIntervalSeconds, 0, 600, 10);
    }

    private static int clampInt(int value, int min, int max, int fallback) {
        return Math.max(min, Math.min(max, value));
    }

    private static double clampDouble(double value, double min, double max, double fallback) {
        if (Double.isNaN(value)) {
            return fallback;
        }
        return Math.max(min, Math.min(max, value));
    }

    /**
     * Loads the config file. Missing or broken files are replaced by defaults. Values outside safe limits are clamped in memory.
     */
    public static HerdfeuerConfig load(Path path) {
        HerdfeuerConfig config = null;
        boolean exists = Files.exists(path);
        if (exists) {
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                config = GSON.fromJson(reader, HerdfeuerConfig.class);
            } catch (Exception ignored) {
                config = null;
            }
        }
        boolean rewrite = false;
        if (config == null) {
            config = new HerdfeuerConfig();
            rewrite = true;
        }
        config.sanitize();
        if (rewrite || !exists) {
            try {
                if (path.getParent() != null) {
                    Files.createDirectories(path.getParent());
                }
                Files.writeString(path, GSON.toJson(config), StandardCharsets.UTF_8);
            } catch (IOException ignored) {
                // The server keeps running with in-memory defaults if the config directory is not writable.
            }
        }
        return config;
    }

    public String toJson() {
        return GSON.toJson(this);
    }
}
