package de.ron.herdfeuer.block;

import de.ron.herdfeuer.network.HerdfeuerManager;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.World;

/**
 * Wegstein: network relay and marker. Placing/breaking is tracked by the manager.
 */
public final class WegsteinBlock extends Block {
    private static final VoxelShape SHAPE = createCuboidShape(4.0, 0.0, 4.0, 12.0, 16.0, 12.0);

    public WegsteinBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, net.minecraft.world.BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, net.minecraft.world.BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.onPlaced(world, pos, state, placer, stack);
        if (!world.isClient() && world instanceof ServerWorld serverWorld && placer instanceof ServerPlayerEntity player) {
            HerdfeuerManager manager = HerdfeuerManager.get();
            if (manager != null) {
                manager.onWaystonePlaced(serverWorld, pos, player);
            }
        }
    }

    @Override
    protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock()) && !world.isClient() && world instanceof ServerWorld serverWorld) {
            HerdfeuerManager manager = HerdfeuerManager.get();
            if (manager != null) {
                manager.onWaystoneRemoved(serverWorld, pos);
            }
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (world.isClient() || !(world instanceof ServerWorld) || !(player instanceof ServerPlayerEntity serverPlayer)) {
            return ActionResult.SUCCESS;
        }
        HerdfeuerManager manager = HerdfeuerManager.get();
        if (manager != null) {
            manager.sendPanel(serverPlayer);
        }
        return ActionResult.SUCCESS;
    }
}
