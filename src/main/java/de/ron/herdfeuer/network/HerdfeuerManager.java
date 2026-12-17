package de.ron.herdfeuer.network;

import de.ron.herdfeuer.HerdfeuerMain;
import de.ron.herdfeuer.block.HerdfeuerBlock;
import de.ron.herdfeuer.block.entity.HerdfeuerBlockEntity;
import de.ron.herdfeuer.config.HerdfeuerConfig;
import de.ron.herdfeuer.logic.BurnTimer;
import de.ron.herdfeuer.logic.NetworkGraph;
import de.ron.herdfeuer.logic.TeleportCooldown;
import de.ron.herdfeuer.networking.HerdfeuerNetworking;
import de.ron.herdfeuer.registry.ModItems;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.TeleportTarget;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Server-side brain of the mod. All state changes go through this manager so that chat broadcasts,
 * block entities, the saved network index and the client panel stay consistent.
 */
public final class HerdfeuerManager {
    private static HerdfeuerManager instance;

    private final MinecraftServer server;
    private final HerdfeuerSavedData data;
    private final Path configPath;
    private HerdfeuerConfig config;

    private HerdfeuerManager(MinecraftServer server, HerdfeuerConfig config, Path configPath) {
        this.server = server;
        this.config = config;
        this.configPath = configPath;
        this.data = HerdfeuerSavedData.get(server);
    }

    public static void start(MinecraftServer server) {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("herdfeuer.json");
        HerdfeuerConfig config = HerdfeuerConfig.load(path);
        instance = new HerdfeuerManager(server, config, path);
        HerdfeuerMain.LOGGER.info("Herdfeuer network ready (burn={}s, radius={}, teleportCooldown={}s).",
                config.burnDurationSeconds, config.auraRadius, config.teleportCooldownSeconds);
    }

    public static void stop() {
        instance = null;
    }

    public static HerdfeuerManager get() {
        return instance;
    }

    public static boolean isActive() {
        return instance != null;
    }

    public HerdfeuerConfig config() {
        return config;
    }

    public void reloadConfig() {
        config = HerdfeuerConfig.load(configPath);
    }

    public boolean isHoldingAmulet(PlayerEntity player) {
        return player.getMainHandStack().isOf(ModItems.GLUTAMULETT)
                || player.getOffHandStack().isOf(ModItems.GLUTAMULETT);
    }

    public boolean isNearBurningFire(ServerPlayerEntity player) {
        String dimension = player.getServerWorld().getRegistryKey().getValue().toString();
        double range = config.teleportProximity;
        double rangeSq = range * range;
        Vec3d pos = player.getPos();
        for (FireRecord record : data.fires()) {
            if (!record.lit || !record.dimension.equals(dimension) || !isBurning(record)) {
                continue;
            }
            if (pos.squaredDistanceTo(record.pos.getX() + 0.5, record.pos.getY() + 0.5, record.pos.getZ() + 0.5) <= rangeSq) {
                return true;
            }
        }
        return false;
    }

    public boolean canUseNetwork(ServerPlayerEntity player) {
        return isHoldingAmulet(player) || isNearBurningFire(player);
    }

    // ---------------------------------------------------------------------
    // Fire lifecycle
    // ---------------------------------------------------------------------

    public void igniteFire(ServerWorld world, BlockPos pos, ServerPlayerEntity player) {
        FireRecord record = data.findFire(world.getRegistryKey(), pos);
        long now = world.getTime();
        if (record == null) {
            record = new FireRecord();
            record.id = UUID.randomUUID();
            record.dimension = world.getRegistryKey().getValue().toString();
            record.pos = pos.toImmutable();
            data.putFire(record);
        }
        record.owner = player.getUuid();
        record.ownerName = player.getName().getString();
        record.lit = true;
        record.litAt = now;
        record.burnEndTime = now + config.burnDurationTicks();
        record.integrity = (float) config.fireMaxIntegrity;
        record.lastAlertTime = 0L;
        data.markDirty();

        applyToBlock(world, record.pos, record);
        world.playSound((PlayerEntity) null, pos, SoundEvents.ITEM_FLINTANDSTEEL_USE, SoundCategory.BLOCKS, 1.0F, 0.9F);
        world.playSound((PlayerEntity) null, pos, SoundEvents.ITEM_FIRECHARGE_USE, SoundCategory.BLOCKS, 0.7F, 1.2F);
        broadcast(Text.translatable("message.herdfeuer.ignited",
                record.ownerName,
                dimensionText(record.dimension),
                coordsText(record.pos),
                BurnTimer.formatTicks(config.burnDurationTicks())).formatted(Formatting.GOLD));

        grantAdvancement(player, "erstes_feuer", "lit_fire");
        checkNetworkAdvancements(world, record);
    }

    /**
     * Manual extinguish (sneak + right click). The block decides whether a Glutkern is returned.
     */
    public boolean extinguishFire(ServerWorld world, BlockPos pos, ServerPlayerEntity player) {
        FireRecord record = data.findFire(world.getRegistryKey(), pos);
        if (record == null || !record.lit) {
            return false;
        }
        record.lit = false;
        record.burnEndTime = world.getTime();
        record.integrity = 0.0F;
        record.lastAlertTime = 0L;
        data.markDirty();
        applyToBlock(world, record.pos, record);
        world.playSound((PlayerEntity) null, pos, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS, 1.0F, 0.9F);
        broadcast(Text.translatable("message.herdfeuer.extinguished",
                player.getName().getString(),
                record.ownerName,
                dimensionText(record.dimension),
                coordsText(record.pos)).formatted(Formatting.YELLOW));
        return true;
    }

    /**
     * Called when the fire block is replaced or removed. Removes the record and announces a lost fire.
     */
    public void onFireRemoved(ServerWorld world, BlockPos pos) {
        FireRecord record = data.removeFire(world.getRegistryKey(), pos);
        if (record == null) {
            return;
        }
        data.markDirty();
        if (record.lit) {
            broadcast(Text.translatable("message.herdfeuer.removed",
                    record.ownerName,
                    dimensionText(record.dimension),
                    coordsText(record.pos)).formatted(Formatting.RED));
            checkNetworkAdvancements(world, null);
        }
    }

    /**
     * Aschengeist attack on a burning fire.
     */
    public void damageFire(ServerWorld world, BlockPos pos, float amount, String attackerName) {
        FireRecord record = data.findFire(world.getRegistryKey(), pos);
        if (record == null || !record.lit) {
            return;
        }
        long now = world.getTime();
        if (!BurnTimer.isBurning(record.lit, record.burnEndTime, now)) {
            finishFire(world, record, "burned_out", null);
            return;
        }
        record.integrity = Math.max(0.0F, record.integrity - Math.max(0.0F, amount));
        long alertInterval = config.fireAlertIntervalSeconds * 20L;
        if (now - record.lastAlertTime >= alertInterval) {
            record.lastAlertTime = now;
            broadcast(Text.translatable("message.herdfeuer.attacked",
                    attackerName,
                    record.ownerName,
                    dimensionText(record.dimension),
                    coordsText(record.pos),
                    integrityPercent(record)).formatted(Formatting.RED));
        }
        if (record.integrity <= 0.0F) {
            finishFire(world, record, "destroyed", attackerName);
        } else {
            data.markDirty();
            applyToBlock(world, record.pos, record);
        }
    }

    private void finishFire(ServerWorld world, FireRecord record, String reason, String attackerName) {
        if (!record.lit) {
            return;
        }
        record.lit = false;
        record.burnEndTime = world.getTime();
        record.integrity = 0.0F;
        record.lastAlertTime = 0L;
        data.markDirty();
        applyToBlock(world, record.pos, record);
        world.playSound((PlayerEntity) null, record.pos, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS, 1.0F, 0.7F);
        if ("destroyed".equals(reason)) {
            broadcast(Text.translatable("message.herdfeuer.destroyed",
                    attackerName == null ? "?" : attackerName,
                    record.ownerName,
                    dimensionText(record.dimension),
                    coordsText(record.pos)).formatted(Formatting.DARK_RED));
        } else {
            broadcast(Text.translatable("message.herdfeuer.burned_out",
                    record.ownerName,
                    dimensionText(record.dimension),
                    coordsText(record.pos)).formatted(Formatting.GRAY));
        }
        checkNetworkAdvancements(world, null);
    }

    /**
     * Writes a record into the block entity and block state (only when the chunk is loaded) and
     * triggers a block entity update packet so clients never show stale owner/time data.
     */
    private void applyToBlock(ServerWorld world, BlockPos pos, FireRecord record) {
        if (!world.getChunkManager().isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)) {
            return;
        }
        BlockEntity blockEntity = world.getBlockEntity(pos);
        if (!(blockEntity instanceof HerdfeuerBlockEntity fire)) {
            return;
        }
        fire.applyRecord(record);
        BlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof HerdfeuerBlock && state.get(HerdfeuerBlock.LIT) != record.lit) {
            BlockState updated = state.with(HerdfeuerBlock.LIT, record.lit);
            world.setBlockState(pos, updated, net.minecraft.block.Block.NOTIFY_ALL);
            world.updateListeners(pos, updated, updated, net.minecraft.block.Block.NOTIFY_ALL);
        } else {
            world.updateListeners(pos, state, state, net.minecraft.block.Block.NOTIFY_ALL);
        }
    }

    // ---------------------------------------------------------------------
    // World ticking, aura, spawn protection
    // ---------------------------------------------------------------------

    public void tickWorld(ServerWorld world) {
        long now = world.getTime();
        String dimension = world.getRegistryKey().getValue().toString();

        List<FireRecord> burnedOut = null;
        for (FireRecord record : data.fires()) {
            if (record.lit && record.dimension.equals(dimension) && now >= record.burnEndTime) {
                if (burnedOut == null) {
                    burnedOut = new ArrayList<>();
                }
                burnedOut.add(record);
            }
        }
        if (burnedOut != null) {
            for (FireRecord record : burnedOut) {
                finishFire(world, record, "burned_out", null);
            }
        }

        if (now % 20L == 0L) {
            applyAura(world, now, dimension);
        }
    }

    private void applyAura(ServerWorld world, long now, String dimension) {
        List<FireRecord> burning = new ArrayList<>();
        for (FireRecord record : data.fires()) {
            if (record.lit && record.dimension.equals(dimension) && BurnTimer.isBurning(record.lit, record.burnEndTime, now)) {
                burning.add(record);
            }
        }
        if (burning.isEmpty()) {
            return;
        }
        double radius = config.auraRadius;
        double radiusSq = radius * radius;
        for (ServerPlayerEntity player : world.getPlayers()) {
            Vec3d pos = player.getPos();
            for (FireRecord record : burning) {
                if (pos.squaredDistanceTo(record.pos.getX() + 0.5, record.pos.getY() + 0.5, record.pos.getZ() + 0.5) <= radiusSq) {
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 65, 0, true, true, true));
                    break;
                }
            }
        }
    }

    /**
     * Used by the spawn mixin and the Aschengeist spawn rule: natural hostile spawns inside the
     * aura of a burning fire are denied.
     */
    public static boolean isProtectedFromSpawns(ServerWorld world, BlockPos pos) {
        HerdfeuerManager manager = instance;
        if (manager == null) {
            return false;
        }
        String dimension = world.getRegistryKey().getValue().toString();
        double radius = manager.config.auraRadius;
        double radiusSq = radius * radius;
        long now = world.getTime();
        for (FireRecord record : manager.data.fires()) {
            if (!record.lit || !record.dimension.equals(dimension) || !BurnTimer.isBurning(record.lit, record.burnEndTime, now)) {
                continue;
            }
            if (NetworkGraph.isWithinRange(record.pos.getX() + 0.5, record.pos.getY() + 0.5, record.pos.getZ() + 0.5,
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, radius)) {
                return true;
            }
        }
        return false;
    }

    public boolean isFireBurning(ServerWorld world, BlockPos pos) {
        FireRecord record = data.findFire(world, pos);
        return record != null && record.lit && BurnTimer.isBurning(true, record.burnEndTime, world.getTime());
    }

    public BlockPos findNearestBurningFire(ServerWorld world, Vec3d origin, double maxRange) {
        long now = world.getTime();
        String dimension = world.getRegistryKey().getValue().toString();
        FireRecord best = null;
        double bestSq = maxRange * maxRange;
        for (FireRecord record : data.fires()) {
            if (!record.lit || !record.dimension.equals(dimension) || !BurnTimer.isBurning(record.lit, record.burnEndTime, now)) {
                continue;
            }
            double distanceSq = origin.squaredDistanceTo(record.pos.getX() + 0.5, record.pos.getY() + 0.5, record.pos.getZ() + 0.5);
            if (distanceSq <= bestSq) {
                bestSq = distanceSq;
                best = record;
            }
        }
        return best == null ? null : best.pos.toImmutable();
    }

    // ---------------------------------------------------------------------
    // Waystones
    // ---------------------------------------------------------------------

    public void onWaystonePlaced(ServerWorld world, BlockPos pos, ServerPlayerEntity player) {
        WaystoneRecord record = new WaystoneRecord();
        record.dimension = world.getRegistryKey().getValue().toString();
        record.pos = pos.toImmutable();
        record.owner = player.getUuid();
        record.ownerName = player.getName().getString();
        record.placedAt = world.getTime();
        data.putWaystone(record);
        data.markDirty();
        checkNetworkAdvancements(world, null);
    }

    public void onWaystoneRemoved(ServerWorld world, BlockPos pos) {
        if (data.removeWaystone(world.getRegistryKey(), pos) != null) {
            data.markDirty();
        }
    }

    // ---------------------------------------------------------------------
    // Network graph
    // ---------------------------------------------------------------------

    public record NetworkMembership(int componentId, int fireCount, int waystoneCount) {
    }

    private static final class NetworkState {
        final Map<UUID, NetworkMembership> memberships = new HashMap<>();
    }

    private NetworkState computeNetworkState(String dimension) {
        List<FireRecord> burning = new ArrayList<>();
        for (FireRecord record : data.fires()) {
            if (record.lit && record.dimension.equals(dimension)) {
                burning.add(record);
            }
        }
        List<WaystoneRecord> stones = data.waystonesInDimension(dimension);
        int fireCount = burning.size();
        int stoneCount = stones.size();
        int nodeCount = fireCount + stoneCount;
        List<int[]> edges = new ArrayList<>();

        for (int i = 0; i < fireCount; i++) {
            BlockPos a = burning.get(i).pos;
            for (int j = i + 1; j < fireCount; j++) {
                BlockPos b = burning.get(j).pos;
                NetworkGraph.addEdgeIfWithin(edges, i, j, a.getX() + 0.5, a.getY() + 0.5, a.getZ() + 0.5,
                        b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5, config.fireLinkRange);
            }
            for (int k = 0; k < stoneCount; k++) {
                BlockPos b = stones.get(k).pos;
                NetworkGraph.addEdgeIfWithin(edges, i, fireCount + k, a.getX() + 0.5, a.getY() + 0.5, a.getZ() + 0.5,
                        b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5, config.waystoneLinkRange);
            }
        }
        for (int k = 0; k < stoneCount; k++) {
            BlockPos a = stones.get(k).pos;
            for (int l = k + 1; l < stoneCount; l++) {
                BlockPos b = stones.get(l).pos;
                NetworkGraph.addEdgeIfWithin(edges, fireCount + k, fireCount + l,
                        a.getX() + 0.5, a.getY() + 0.5, a.getZ() + 0.5,
                        b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5, config.waystoneLinkRange);
            }
        }

        NetworkState state = new NetworkState();
        if (nodeCount == 0) {
            return state;
        }
        int[] component = NetworkGraph.components(nodeCount, edges);
        int componentCount = 0;
        for (int id : component) {
            componentCount = Math.max(componentCount, id + 1);
        }
        int[] firesPerComponent = new int[componentCount];
        int[] stonesPerComponent = new int[componentCount];
        for (int i = 0; i < fireCount; i++) {
            firesPerComponent[component[i]]++;
        }
        for (int k = 0; k < stoneCount; k++) {
            stonesPerComponent[component[fireCount + k]]++;
        }
        for (int i = 0; i < fireCount; i++) {
            int id = component[i];
            state.memberships.put(burning.get(i).id, new NetworkMembership(id, firesPerComponent[id], stonesPerComponent[id]));
        }
        return state;
    }

    public NetworkMembership networkOf(FireRecord record) {
        if (!isBurning(record)) {
            return null;
        }
        return computeNetworkState(record.dimension).memberships.get(record.id);
    }

    private void checkNetworkAdvancements(ServerWorld world, FireRecord trigger) {
        // Called after ignition, removal, burn-out and waystone changes. Only players of burning fires
        // in a component with at least two burning fires receive "Netz der Wärme".
        Map<String, NetworkState> cache = new HashMap<>();
        for (FireRecord record : new ArrayList<>(data.fires())) {
            if (!record.lit || !isBurning(record)) {
                continue;
            }
            NetworkState state = cache.computeIfAbsent(record.dimension, this::computeNetworkState);
            NetworkMembership membership = state.memberships.get(record.id);
            if (membership == null || membership.fireCount() < 2) {
                continue;
            }
            ServerPlayerEntity owner = server.getPlayerManager().getPlayer(record.owner);
            if (owner != null) {
                grantAdvancement(owner, "netz_der_waerme", "connected");
            }
        }
    }

    private void grantAdvancement(ServerPlayerEntity player, String advancementPath, String criterion) {
        AdvancementEntry entry = server.getAdvancementLoader().get(HerdfeuerMain.id(advancementPath));
        if (entry != null) {
            player.getAdvancementTracker().grantCriterion(entry, criterion);
        }
    }

    // ---------------------------------------------------------------------
    // Snapshot + panel + teleport
    // ---------------------------------------------------------------------

    public void sendPanel(ServerPlayerEntity player) {
        sendSnapshot(player);
    }

    public void sendSnapshot(ServerPlayerEntity player) {
        if (player.isRemoved()) {
            return;
        }
        HerdfeuerNetworking.sendOpenPanel(player, buildSnapshot(player));
    }

    public HerdfeuerNetworking.NetworkSnapshot buildSnapshot(ServerPlayerEntity player) {
        long nowMillis = System.currentTimeMillis();
        boolean holding = isHoldingAmulet(player);
        boolean near = isNearBurningFire(player);
        int cooldownRemaining = TeleportCooldown.remainingSecondsRoundedUp(
                TeleportCooldown.remainingMillis(data.getTeleportReadyAt(player.getUuid()), nowMillis));

        Map<String, NetworkState> cache = new HashMap<>();
        List<HerdfeuerNetworking.FireView> views = new ArrayList<>();
        int burningTotal = 0;
        for (FireRecord record : data.fires()) {
            boolean burning = isBurning(record);
            ServerWorld fireWorld = worldOf(record.dimension);
            long remaining = burning && fireWorld != null ? BurnTimer.remainingTicks(record.burnEndTime, fireWorld.getTime()) : 0L;
            long burningFor = burning && fireWorld != null ? Math.max(0L, fireWorld.getTime() - record.litAt) : 0L;
            if (burning) {
                burningTotal++;
            }
            NetworkMembership membership = null;
            if (burning) {
                membership = cache.computeIfAbsent(record.dimension, this::computeNetworkState).memberships.get(record.id);
            }
            views.add(new HerdfeuerNetworking.FireView(record.id, record.dimension,
                    record.pos.getX(), record.pos.getY(), record.pos.getZ(), record.ownerName,
                    burningFor, remaining, burning, integrityPercent(record),
                    membership == null ? 0 : membership.fireCount(),
                    membership == null ? 0 : membership.waystoneCount()));
        }
        views.sort(Comparator
                .comparing((HerdfeuerNetworking.FireView view) -> !view.burning())
                .thenComparing(HerdfeuerNetworking.FireView::dimensionId)
                .thenComparingInt(HerdfeuerNetworking.FireView::x)
                .thenComparingInt(HerdfeuerNetworking.FireView::y)
                .thenComparingInt(HerdfeuerNetworking.FireView::z));

        List<HerdfeuerNetworking.WaystoneView> waystones = new ArrayList<>();
        for (WaystoneRecord record : data.waystones()) {
            waystones.add(new HerdfeuerNetworking.WaystoneView(record.dimension,
                    record.pos.getX(), record.pos.getY(), record.pos.getZ(), record.ownerName));
        }
        waystones.sort(Comparator.comparing(HerdfeuerNetworking.WaystoneView::dimensionId)
                .thenComparingInt(HerdfeuerNetworking.WaystoneView::x)
                .thenComparingInt(HerdfeuerNetworking.WaystoneView::y)
                .thenComparingInt(HerdfeuerNetworking.WaystoneView::z));

        return new HerdfeuerNetworking.NetworkSnapshot(nowMillis, config.teleportCooldownSeconds,
                config.teleportProximity, holding || near, holding, cooldownRemaining, burningTotal,
                List.copyOf(views), List.copyOf(waystones));
    }

    public void teleport(ServerPlayerEntity player, UUID fireId) {
        FireRecord target = null;
        for (FireRecord record : data.fires()) {
            if (record.id.equals(fireId)) {
                target = record;
                break;
            }
        }
        if (target == null) {
            player.sendMessage(Text.translatable("message.herdfeuer.teleport.unknown").formatted(Formatting.RED), false);
            sendSnapshot(player);
            return;
        }
        if (!canUseNetwork(player)) {
            player.sendMessage(Text.translatable("message.herdfeuer.teleport.not_allowed", config.teleportProximity)
                    .formatted(Formatting.RED), false);
            sendSnapshot(player);
            return;
        }
        ServerWorld targetWorld = worldOf(target.dimension);
        if (targetWorld == null || !isBurning(target)) {
            player.sendMessage(Text.translatable("message.herdfeuer.teleport.not_burning").formatted(Formatting.RED), false);
            sendSnapshot(player);
            return;
        }
        long nowMillis = System.currentTimeMillis();
        long readyAt = data.getTeleportReadyAt(player.getUuid());
        if (!TeleportCooldown.canTeleport(readyAt, nowMillis)) {
            int seconds = TeleportCooldown.remainingSecondsRoundedUp(TeleportCooldown.remainingMillis(readyAt, nowMillis));
            player.sendMessage(Text.translatable("message.herdfeuer.teleport.cooldown", seconds).formatted(Formatting.RED), false);
            sendSnapshot(player);
            return;
        }

        Vec3d destination = findSafeSpot(targetWorld, target.pos);
        player.teleportTo(new TeleportTarget(targetWorld, destination, Vec3d.ZERO, player.getYaw(), player.getPitch(), TeleportTarget.NO_OP));
        data.setTeleportReadyAt(player.getUuid(), TeleportCooldown.readyAt(nowMillis, config.teleportCooldownSeconds));
        targetWorld.playSound((PlayerEntity) null, BlockPos.ofFloored(destination), SoundEvents.ENTITY_ENDERMAN_TELEPORT,
                SoundCategory.PLAYERS, 1.0F, 1.0F);
        player.sendMessage(Text.translatable("message.herdfeuer.teleported",
                dimensionText(target.dimension), coordsText(target.pos)).formatted(Formatting.GOLD), false);
        sendSnapshot(player);
    }

    private static Vec3d findSafeSpot(ServerWorld world, BlockPos center) {
        int[][] offsets = {{2, 0}, {-2, 0}, {0, 2}, {0, -2}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int dy = 1; dy >= -1; dy--) {
            for (int[] offset : offsets) {
                BlockPos feet = new BlockPos(center.getX() + offset[0], center.getY() + dy, center.getZ() + offset[1]);
                if (world.getBlockState(feet).isAir() && world.getBlockState(feet.up()).isAir()
                        && world.getBlockState(feet.down()).isSolidBlock(world, feet.down())) {
                    return new Vec3d(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
                }
            }
        }
        BlockPos above = center.up();
        if (world.getBlockState(above).isAir() && world.getBlockState(above.up()).isAir()) {
            return new Vec3d(above.getX() + 0.5, above.getY(), above.getZ() + 0.5);
        }
        BlockPos top = world.getTopPosition(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, center);
        return new Vec3d(top.getX() + 0.5, top.getY(), top.getZ() + 0.5);
    }

    // ---------------------------------------------------------------------
    // Queries for commands and other server code
    // ---------------------------------------------------------------------

    public Collection<FireRecord> getFires() {
        return data.fires();
    }

    public Collection<WaystoneRecord> getWaystones() {
        return data.waystones();
    }

    public ServerWorld worldOf(String dimension) {
        Identifier id = Identifier.tryParse(dimension);
        if (id == null) {
            return null;
        }
        return server.getWorld(RegistryKey.of(RegistryKeys.WORLD, id));
    }

    public boolean isBurning(FireRecord record) {
        if (!record.lit) {
            return false;
        }
        ServerWorld world = worldOf(record.dimension);
        return world != null && BurnTimer.isBurning(true, record.burnEndTime, world.getTime());
    }

    public long remainingTicks(FireRecord record) {
        ServerWorld world = worldOf(record.dimension);
        return world == null ? 0L : BurnTimer.remainingTicks(record.burnEndTime, world.getTime());
    }

    public long burningForTicks(FireRecord record) {
        ServerWorld world = worldOf(record.dimension);
        return world == null ? 0L : Math.max(0L, world.getTime() - record.litAt);
    }

    public int integrityPercent(FireRecord record) {
        if (!record.lit) {
            return 0;
        }
        double max = Math.max(1.0, config.fireMaxIntegrity);
        return Math.max(0, Math.min(100, (int) Math.round(100.0 * record.integrity / max)));
    }

    public int teleportCooldownRemaining(UUID player) {
        return TeleportCooldown.remainingSecondsRoundedUp(
                TeleportCooldown.remainingMillis(data.getTeleportReadyAt(player), System.currentTimeMillis()));
    }

    public void resetTeleportCooldown(UUID player) {
        data.setTeleportReadyAt(player, 0L);
    }

    public Text dimensionText(String dimension) {
        return Text.translatableWithFallback("dimension." + dimension.replace(':', '.'), dimension);
    }

    public static String coordsText(BlockPos pos) {
        return pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
    }

    public static String coordsText(int x, int y, int z) {
        return x + ", " + y + ", " + z;
    }

    private void broadcast(Text message) {
        server.getPlayerManager().broadcast(message, false);
    }
}
