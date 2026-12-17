package de.ron.herdfeuer.mixin;

import de.ron.herdfeuer.network.HerdfeuerManager;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.WorldAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Denies natural and spawner hostile spawns inside the aura of a burning Herdfeuer.
 * Covers mobs that use MobEntity#canSpawn directly (slimes, ghasts, etc.).
 */
@Mixin(MobEntity.class)
public abstract class MobEntitySpawnGuardMixin {
    @Inject(method = "canSpawn(Lnet/minecraft/world/WorldAccess;Lnet/minecraft/entity/SpawnReason;)Z", at = @At("HEAD"), cancellable = true)
    private void herdfeuer$denyHostileSpawns(WorldAccess world, SpawnReason reason, CallbackInfoReturnable<Boolean> cir) {
        if (reason != SpawnReason.NATURAL && reason != SpawnReason.SPAWNER) {
            return;
        }
        MobEntity self = (MobEntity) (Object) this;
        if (self instanceof Monster && world instanceof ServerWorld serverWorld
                && HerdfeuerManager.isProtectedFromSpawns(serverWorld, self.getBlockPos())) {
            cir.setReturnValue(false);
        }
    }
}
