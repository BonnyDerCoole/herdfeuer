package de.ron.herdfeuer.network;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;

import java.util.UUID;

/**
 * Persistent record of a Wegstein (network relay / marker).
 */
public final class WaystoneRecord {
    public String dimension = "minecraft:overworld";
    public BlockPos pos = BlockPos.ORIGIN;
    public UUID owner = new UUID(0L, 0L);
    public String ownerName = "?";
    public long placedAt;

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        nbt.putString("Dimension", dimension);
        nbt.putLong("Pos", pos.asLong());
        nbt.putString("Owner", owner.toString());
        nbt.putString("OwnerName", ownerName);
        nbt.putLong("PlacedAt", placedAt);
        return nbt;
    }

    public static WaystoneRecord fromNbt(NbtCompound nbt) {
        WaystoneRecord record = new WaystoneRecord();
        record.dimension = nbt.getString("Dimension");
        if (record.dimension.isEmpty()) {
            record.dimension = "minecraft:overworld";
        }
        record.pos = BlockPos.fromLong(nbt.getLong("Pos"));
        try {
            record.owner = UUID.fromString(nbt.getString("Owner"));
        } catch (IllegalArgumentException e) {
            record.owner = new UUID(0L, 0L);
        }
        record.ownerName = nbt.getString("OwnerName");
        record.placedAt = nbt.getLong("PlacedAt");
        return record;
    }
}
