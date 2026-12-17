package de.ron.herdfeuer.entity;

import de.ron.herdfeuer.network.HerdfeuerManager;
import de.ron.herdfeuer.registry.ModEntities;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Difficulty;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Aschengeist: a burning ash wraith. It hunts players, burns down unattended Herdfeuer blocks and
 * drops Glutkerne. Its model is a custom box model with its own 64x64 texture.
 */
public class AschengeistEntity extends HostileEntity {
    private static final double FIRE_SEARCH_RANGE = 24.0;
    @Nullable
    private BlockPos fireTarget;

    public AschengeistEntity(EntityType<? extends HostileEntity> entityType, World world) {
        super(entityType, world);
    }

    public static DefaultAttributeContainer.Builder createAschengeistAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 30.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.27)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 4.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 24.0)
                .add(EntityAttributes.GENERIC_ARMOR, 2.0);
    }

    public static boolean canSpawn(EntityType<AschengeistEntity> type, net.minecraft.world.ServerWorldAccess world,
                                   SpawnReason reason, BlockPos pos, Random random) {
        if (world.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        if (world.getLightLevel(pos) > 7) {
            return false;
        }
        if (world instanceof ServerWorld serverWorld && HerdfeuerManager.isProtectedFromSpawns(serverWorld, pos)) {
            return false;
        }
        return true;
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(2, new MeleeAttackGoal(this, 1.0, false));
        this.goalSelector.add(3, new AttackFireGoal(this));
        this.goalSelector.add(7, new WanderAroundFarGoal(this, 1.0));
        this.goalSelector.add(8, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
        this.goalSelector.add(8, new LookAroundGoal(this));

        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    }

    @Override
    public void tick() {
        super.tick();
        if (getWorld().isClient()) {
            return;
        }
        if (age % 20 == 0) {
            HerdfeuerManager manager = HerdfeuerManager.get();
            if (manager != null) {
                EntityAttributeInstance attack = getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
                if (attack != null) {
                    attack.setBaseValue(manager.config().mobDamage);
                }
                if ((getTarget() == null || !getTarget().isAlive()) && getWorld() instanceof ServerWorld serverWorld) {
                    fireTarget = manager.findNearestBurningFire(serverWorld, getPos(), FIRE_SEARCH_RANGE);
                } else {
                    fireTarget = null;
                }
            }
        }
    }

    /**
     * Visual only: the wraith is always wreathed in flames. EntityType is fire immune, so this causes no damage.
     */
    @Override
    public boolean isOnFire() {
        return true;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_BLAZE_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_BLAZE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_BLAZE_DEATH;
    }

    @Nullable
    public BlockPos getFireTarget() {
        return fireTarget;
    }

    /**
     * Walks to the nearest burning fire and strikes it until it is extinguished or a player distracts the wraith.
     */
    private static final class AttackFireGoal extends Goal {
        private final AschengeistEntity mob;
        @Nullable
        private BlockPos target;
        private int attackCooldown;
        private int repathCooldown;

        private AttackFireGoal(AschengeistEntity mob) {
            this.mob = mob;
            setControls(EnumSet.of(Control.MOVE, Control.LOOK));
        }

        @Override
        public boolean canStart() {
            if (mob.getTarget() != null && mob.getTarget().isAlive()) {
                return false;
            }
            BlockPos candidate = mob.getFireTarget();
            if (candidate == null || !(mob.getWorld() instanceof ServerWorld serverWorld)) {
                return false;
            }
            HerdfeuerManager manager = HerdfeuerManager.get();
            return manager != null && manager.isFireBurning(serverWorld, candidate);
        }

        @Override
        public void start() {
            this.target = mob.getFireTarget();
            this.attackCooldown = 10;
            this.repathCooldown = 0;
        }

        @Override
        public boolean shouldContinue() {
            if (target == null || (mob.getTarget() != null && mob.getTarget().isAlive())) {
                return false;
            }
            if (!(mob.getWorld() instanceof ServerWorld serverWorld)) {
                return false;
            }
            HerdfeuerManager manager = HerdfeuerManager.get();
            return manager != null && manager.isFireBurning(serverWorld, target);
        }

        @Override
        public void stop() {
            this.target = null;
            mob.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (target == null || !(mob.getWorld() instanceof ServerWorld serverWorld)) {
                return;
            }
            HerdfeuerManager manager = HerdfeuerManager.get();
            if (manager == null) {
                return;
            }
            double tx = target.getX() + 0.5;
            double ty = target.getY() + 0.5;
            double tz = target.getZ() + 0.5;
            mob.getLookControl().lookAt(tx, ty, tz, 30.0F, 30.0F);
            if (attackCooldown > 0) {
                attackCooldown--;
            }
            double distanceSq = mob.squaredDistanceTo(tx, ty, tz);
            if (distanceSq <= 10.24) {
                mob.getNavigation().stop();
                if (attackCooldown <= 0) {
                    mob.swingHand(Hand.MAIN_HAND);
                    manager.damageFire(serverWorld, target, manager.config().mobFireDamage(), mob.getName().getString());
                    attackCooldown = 30;
                }
            } else if (repathCooldown-- <= 0) {
                repathCooldown = 20;
                mob.getNavigation().startMovingTo(tx, target.getY() + 1.0, tz, 1.0);
            }
        }
    }
}
