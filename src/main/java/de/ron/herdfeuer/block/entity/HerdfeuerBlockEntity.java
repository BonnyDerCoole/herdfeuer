package de.ron.herdfeuer.block.entity;

import de.ron.herdfeuer.block.HerdfeuerBlock;
import de.ron.herdfeuer.network.FireRecord;
import de.ron.herdfeuer.registry.ModBlockEntities;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.UUID;

/**
 * Synced fire data. Every field is written to NBT and included in the update packet so the client
 * always shows the same owner, burn end time and integrity as the server.
 */
public final class HerdfeuerBlockEntity extends BlockEntity {
    private UUID ownerUuid;
    private String ownerName = "";
    private boolean lit;
    private long litAt;
    private long burnEndTime;
    private float integrity;

    public HerdfeuerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HERDFEUER, pos, state);
    }

    public boolean isLit() {
        return lit;
    }

    public UUID getOwnerUuid() {
        return ownerUuid;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public long getLitAt() {
        return litAt;
    }

    public long getBurnEndTime() {
        return burnEndTime;
    }

    public float getIntegrity() {
        return integrity;
    }

    /**
     * Copies the server record into this block entity. Does not call updateListeners itself.
     */
    public void applyRecord(FireRecord record) {
        this.ownerUuid = record.owner;
        this.ownerName = record.ownerName;
        this.lit = record.lit;
        this.litAt = record.litAt;
        this.burnEndTime = record.burnEndTime;
        this.integrity = record.integrity;
        markDirty();
    }

    @Override
    protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        super.readNbt(nbt, registryLookup);
        String owner = nbt.getString("Owner");
        try {
            this.ownerUuid = owner.isEmpty() ? null : UUID.fromString(owner);
        } catch (IllegalArgumentException e) {
            this.ownerUuid = null;
        }
        this.ownerName = nbt.getString("OwnerName");
        this.lit = nbt.getBoolean("Lit");
        this.litAt = nbt.getLong("LitAt");
        this.burnEndTime = nbt.getLong("BurnEnd");
        this.integrity = nbt.getFloat("Integrity");
    }

    @Override
    protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        super.writeNbt(nbt, registryLookup);
        nbt.putString("Owner", ownerUuid == null ? "" : ownerUuid.toString());
        nbt.putString("OwnerName", ownerName == null ? "" : ownerName);
        nbt.putBoolean("Lit", lit);
        nbt.putLong("LitAt", litAt);
        nbt.putLong("BurnEnd", burnEndTime);
        nbt.putFloat("Integrity", integrity);
    }

    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registryLookup) {
        return createNbt(registryLookup);
    }

    public static void tick(World world, BlockPos pos, BlockState state, HerdfeuerBlockEntity blockEntity) {
        if (!state.get(HerdfeuerBlock.LIT)) {
            return;
        }
        if (world.isClient()) {
            var random = world.getRandom();
            double x = pos.getX() + 0.5;
            double y = pos.getY() + 0.7;
            double z = pos.getZ() + 0.5;
            if (random.nextInt(2) == 0) {
                world.addParticle(ParticleTypes.FLAME,
                        x + (random.nextDouble() - 0.5) * 0.45, y + random.nextDouble() * 0.2, z + (random.nextDouble() - 0.5) * 0.45,
                        (random.nextDouble() - 0.5) * 0.012, 0.035, (random.nextDouble() - 0.5) * 0.012);
            }
            if (random.nextInt(5) == 0) {
                world.addParticle(ParticleTypes.LARGE_SMOKE,
                        x + (random.nextDouble() - 0.5) * 0.3, y + 0.3, z + (random.nextDouble() - 0.5) * 0.3,
                        (random.nextDouble() - 0.5) * 0.01, 0.05, (random.nextDouble() - 0.5) * 0.01);
            }
        } else if (world instanceof ServerWorld serverWorld) {
            long now = serverWorld.getTime();
            // Burn-out is handled centrally by HerdfeuerManager#tickWorld at the end of every world tick,
            // which also covers fires in chunks without a ticking block entity.
            if (now % 100L == 0L) {
                serverWorld.playSound(null, pos, SoundEvents.BLOCK_CAMPFIRE_CRACKLE,
                        SoundCategory.BLOCKS, 0.55F, 0.9F + serverWorld.random.nextFloat() * 0.2F);
            }
        }
    }
}
