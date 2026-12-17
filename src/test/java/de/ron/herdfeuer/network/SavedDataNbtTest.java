package de.ron.herdfeuer.network;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SavedDataNbtTest {
    @Test
    void fireRecordSurvivesNbtRoundTrip() {
        FireRecord record = new FireRecord();
        record.id = UUID.fromString("11111111-2222-3333-4444-555555555555");
        record.dimension = "minecraft:the_nether";
        record.pos = new BlockPos(-123, 64, 987);
        record.owner = UUID.fromString("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee");
        record.ownerName = "Ron";
        record.litAt = 12345L;
        record.burnEndTime = 24345L;
        record.lit = true;
        record.integrity = 73.5F;

        FireRecord loaded = FireRecord.fromNbt(record.toNbt());
        assertEquals(record.id, loaded.id);
        assertEquals(record.dimension, loaded.dimension);
        assertEquals(record.pos, loaded.pos);
        assertEquals(record.owner, loaded.owner);
        assertEquals(record.ownerName, loaded.ownerName);
        assertEquals(record.litAt, loaded.litAt);
        assertEquals(record.burnEndTime, loaded.burnEndTime);
        assertTrue(loaded.lit);
        assertEquals(record.integrity, loaded.integrity);
    }

    @Test
    void waystoneRecordSurvivesNbtRoundTrip() {
        WaystoneRecord record = new WaystoneRecord();
        record.dimension = "minecraft:overworld";
        record.pos = new BlockPos(5, 70, -9);
        record.owner = UUID.fromString("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee");
        record.ownerName = "Ron";
        record.placedAt = 555L;

        WaystoneRecord loaded = WaystoneRecord.fromNbt(record.toNbt());
        assertEquals(record.dimension, loaded.dimension);
        assertEquals(record.pos, loaded.pos);
        assertEquals(record.owner, loaded.owner);
        assertEquals(record.ownerName, loaded.ownerName);
        assertEquals(record.placedAt, loaded.placedAt);
    }

    @Test
    void savedDataRoundTripKeepsFiresWaystonesAndCooldowns() {
        HerdfeuerSavedData data = new HerdfeuerSavedData();

        FireRecord fire = new FireRecord();
        fire.id = UUID.fromString("11111111-2222-3333-4444-555555555555");
        fire.dimension = "minecraft:overworld";
        fire.pos = new BlockPos(10, 64, 20);
        fire.owner = UUID.fromString("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee");
        fire.ownerName = "Ron";
        fire.lit = true;
        fire.litAt = 100L;
        fire.burnEndTime = 12_100L;
        fire.integrity = 88.0F;
        data.putFire(fire);

        WaystoneRecord stone = new WaystoneRecord();
        stone.dimension = "minecraft:overworld";
        stone.pos = new BlockPos(50, 64, 50);
        stone.owner = fire.owner;
        stone.ownerName = "Ron";
        stone.placedAt = 200L;
        data.putWaystone(stone);

        UUID player = UUID.fromString("99999999-8888-7777-6666-555555555555");
        data.setTeleportReadyAt(player, 70_000L);

        NbtCompound written = data.writeNbt(new NbtCompound(), null);
        HerdfeuerSavedData loaded = HerdfeuerSavedData.fromNbt(written, null);

        assertEquals(1, loaded.fires().size());
        FireRecord loadedFire = loaded.findFire(net.minecraft.world.World.OVERWORLD, new BlockPos(10, 64, 20));
        assertEquals(fire.id, loadedFire.id);
        assertEquals(12_100L, loadedFire.burnEndTime);
        assertEquals(88.0F, loadedFire.integrity);

        assertEquals(1, loaded.waystones().size());
        WaystoneRecord loadedStone = loaded.findWaystone(net.minecraft.world.World.OVERWORLD, new BlockPos(50, 64, 50));
        assertEquals(stone.pos, loadedStone.pos);

        assertEquals(70_000L, loaded.getTeleportReadyAt(player));
        assertEquals(0L, loaded.getTeleportReadyAt(UUID.randomUUID()));
        assertFalse(loaded.findWaystone(net.minecraft.world.World.OVERWORLD, new BlockPos(1, 1, 1)) != null);

        NbtCompound rewritten = loaded.writeNbt(new NbtCompound(), null);
        assertEquals(written, rewritten);
    }
}
