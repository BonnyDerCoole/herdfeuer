package de.ron.herdfeuer.network;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * World-saved network state (fires, waystones, teleport cooldowns). Stored in the overworld's
 * persistent state manager so it is shared across all dimensions of one server.
 */
public final class HerdfeuerSavedData extends PersistentState {
    private static final String DATA_NAME = "herdfeuer_network";

    public static final Type<HerdfeuerSavedData> TYPE = new Type<>(
            HerdfeuerSavedData::new, HerdfeuerSavedData::fromNbt, null
    );

    private final Map<String, FireRecord> fires = new LinkedHashMap<>();
    private final Map<String, WaystoneRecord> waystones = new LinkedHashMap<>();
    private final Map<UUID, Long> teleportReadyAt = new HashMap<>();

    public static HerdfeuerSavedData get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE, DATA_NAME);
    }

    private static String key(String dimension, BlockPos pos) {
        return dimension + "|" + pos.asLong();
    }

    public FireRecord findFire(RegistryKey<World> dimension, BlockPos pos) {
        return fires.get(key(dimension.getValue().toString(), pos));
    }

    public FireRecord findFire(World world, BlockPos pos) {
        return findFire(world.getRegistryKey(), pos);
    }

    public void putFire(FireRecord record) {
        fires.put(key(record.dimension, record.pos), record);
    }

    public FireRecord removeFire(RegistryKey<World> dimension, BlockPos pos) {
        return fires.remove(key(dimension.getValue().toString(), pos));
    }

    public Collection<FireRecord> fires() {
        return fires.values();
    }

    public WaystoneRecord findWaystone(RegistryKey<World> dimension, BlockPos pos) {
        return waystones.get(key(dimension.getValue().toString(), pos));
    }

    public void putWaystone(WaystoneRecord record) {
        waystones.put(key(record.dimension, record.pos), record);
    }

    public WaystoneRecord removeWaystone(RegistryKey<World> dimension, BlockPos pos) {
        return waystones.remove(key(dimension.getValue().toString(), pos));
    }

    public Collection<WaystoneRecord> waystones() {
        return waystones.values();
    }

    public List<WaystoneRecord> waystonesInDimension(String dimension) {
        List<WaystoneRecord> result = new ArrayList<>();
        for (WaystoneRecord record : waystones.values()) {
            if (record.dimension.equals(dimension)) {
                result.add(record);
            }
        }
        return result;
    }

    public long getTeleportReadyAt(UUID player) {
        return teleportReadyAt.getOrDefault(player, 0L);
    }

    public void setTeleportReadyAt(UUID player, long readyAt) {
        teleportReadyAt.put(player, readyAt);
        markDirty();
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        NbtList fireList = new NbtList();
        for (FireRecord fire : fires.values()) {
            fireList.add(fireList.size(), fire.toNbt());
        }
        nbt.put("Fires", fireList);

        NbtList waystoneList = new NbtList();
        for (WaystoneRecord waystone : waystones.values()) {
            waystoneList.add(waystoneList.size(), waystone.toNbt());
        }
        nbt.put("Waystones", waystoneList);

        NbtList cooldownList = new NbtList();
        for (Map.Entry<UUID, Long> entry : teleportReadyAt.entrySet()) {
            NbtCompound cooldown = new NbtCompound();
            cooldown.putString("Player", entry.getKey().toString());
            cooldown.putLong("ReadyAt", entry.getValue());
            cooldownList.add(cooldownList.size(), cooldown);
        }
        nbt.put("TeleportCooldowns", cooldownList);
        return nbt;
    }

    public static HerdfeuerSavedData fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        HerdfeuerSavedData data = new HerdfeuerSavedData();

        NbtList fireList = nbt.getList("Fires", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < fireList.size(); i++) {
            FireRecord fire = FireRecord.fromNbt(fireList.getCompound(i));
            data.fires.put(key(fire.dimension, fire.pos), fire);
        }

        NbtList waystoneList = nbt.getList("Waystones", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < waystoneList.size(); i++) {
            WaystoneRecord waystone = WaystoneRecord.fromNbt(waystoneList.getCompound(i));
            data.waystones.put(key(waystone.dimension, waystone.pos), waystone);
        }

        NbtList cooldownList = nbt.getList("TeleportCooldowns", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < cooldownList.size(); i++) {
            NbtCompound cooldown = cooldownList.getCompound(i);
            try {
                UUID player = UUID.fromString(cooldown.getString("Player"));
                data.teleportReadyAt.put(player, cooldown.getLong("ReadyAt"));
            } catch (IllegalArgumentException ignored) {
                // Skip malformed cooldown entries instead of failing the whole save.
            }
        }
        return data;
    }
}
