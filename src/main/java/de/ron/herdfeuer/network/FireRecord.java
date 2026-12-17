package de.ron.herdfeuer.network;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;

import java.util.UUID;

/**
 * Persistent record of one Herdfeuer. Mirrors the block entity while its chunk is loaded and stays
 * available for the network panel, chat and burn-out checks while the chunk is unloaded.
 */
public final class FireRecord {
    public UUID id = UUID.randomUUID();
    public String dimension = "minecraft:overworld";
    public BlockPos pos = BlockPos.ORIGIN;
    public UUID owner = new UUID(0L, 0L);
    public String ownerName = "?";
    public long litAt;
    public long burnEndTime;
    public boolean lit;
    public float integrity;
    public long lastAlertTime;

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        nbt.putString("Id", id.toString());
        nbt.putString("Dimension", dimension);
        nbt.putLong("Pos", pos.asLong());
        nbt.putString("Owner", owner.toString());
        nbt.putString("OwnerName", ownerName);
        nbt.putLong("LitAt", litAt);
        nbt.putLong("BurnEnd", burnEndTime);
        nbt.putBoolean("Lit", lit);
        nbt.putFloat("Integrity", integrity);
        return nbt;
    }

    public static FireRecord fromNbt(NbtCompound nbt) {
        FireRecord record = new FireRecord();
        record.id = parseUuid(nbt.getString("Id"), UUID.randomUUID());
        record.dimension = nbt.getString("Dimension");
        if (record.dimension.isEmpty()) {
            record.dimension = "minecraft:overworld";
        }
        record.pos = BlockPos.fromLong(nbt.getLong("Pos"));
        record.owner = parseUuid(nbt.getString("Owner"), new UUID(0L, 0L));
        record.ownerName = nbt.getString("OwnerName");
        record.litAt = nbt.getLong("LitAt");
        record.burnEndTime = nbt.getLong("BurnEnd");
        record.lit = nbt.getBoolean("Lit");
        record.integrity = nbt.getFloat("Integrity");
        return record;
    }

    private static UUID parseUuid(String value, UUID fallback) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
