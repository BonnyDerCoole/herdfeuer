package de.ron.herdfeuer.block;

import de.ron.herdfeuer.block.entity.HerdfeuerBlockEntity;
import de.ron.herdfeuer.network.HerdfeuerManager;
import de.ron.herdfeuer.registry.ModBlockEntities;
import de.ron.herdfeuer.registry.ModItems;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.World;

/**
 * The Herdfeuer block. The block entity holds the synced fire data; the manager owns the persistent state.
 */
public final class HerdfeuerBlock extends Block implements BlockEntityProvider {
    public static final BooleanProperty LIT = Properties.LIT;
    private static final VoxelShape SHAPE = createCuboidShape(0.0, 0.0, 0.0, 16.0, 10.0, 16.0);

    public HerdfeuerBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(LIT, false));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        return getDefaultState().with(LIT, false);
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new HerdfeuerBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        if (type != ModBlockEntities.HERDFEUER) {
            return null;
        }
        return (tickWorld, tickPos, tickState, blockEntity) -> {
            if (blockEntity instanceof HerdfeuerBlockEntity fire) {
                HerdfeuerBlockEntity.tick(tickWorld, tickPos, tickState, fire);
            }
        };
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
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (world.isClient() || !(world instanceof ServerWorld serverWorld) || !(player instanceof ServerPlayerEntity serverPlayer)) {
            return ActionResult.SUCCESS;
        }
        HerdfeuerManager manager = HerdfeuerManager.get();
        if (manager == null) {
            return ActionResult.PASS;
        }

        boolean lit = state.get(LIT);
        if (player.isSneaking()) {
            if (lit && manager.extinguishFire(serverWorld, pos, serverPlayer)) {
                serverPlayer.swingHand(Hand.MAIN_HAND, true);
                if (serverWorld.random.nextFloat() < 0.5F) {
                    ItemStack core = new ItemStack(ModItems.GLUTKERN);
                    if (!serverPlayer.giveItemStack(core)) {
                        serverPlayer.dropItem(core, false);
                    }
                    serverPlayer.sendMessage(Text.translatable("message.herdfeuer.core_returned").formatted(Formatting.GOLD), true);
                } else {
                    serverPlayer.sendMessage(Text.translatable("message.herdfeuer.core_lost").formatted(Formatting.GRAY), true);
                }
            } else if (!lit) {
                serverPlayer.sendMessage(Text.translatable("message.herdfeuer.not_lit").formatted(Formatting.GRAY), true);
            }
            return ActionResult.SUCCESS;
        }

        ItemStack stack = serverPlayer.getMainHandStack();
        if (stack.isOf(ModItems.GLUTKERN)) {
            if (lit) {
                serverPlayer.sendMessage(Text.translatable("message.herdfeuer.already_lit").formatted(Formatting.GRAY), true);
            } else {
                manager.igniteFire(serverWorld, pos, serverPlayer);
                if (!serverPlayer.isCreative()) {
                    stack.decrement(1);
                }
                serverPlayer.swingHand(Hand.MAIN_HAND, true);
            }
            return ActionResult.SUCCESS;
        }

        if (lit) {
            manager.sendPanel(serverPlayer);
        } else {
            serverPlayer.sendMessage(Text.translatable("message.herdfeuer.not_lit").formatted(Formatting.GRAY), true);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock()) && !world.isClient() && world instanceof ServerWorld serverWorld) {
            HerdfeuerManager manager = HerdfeuerManager.get();
            if (manager != null) {
                manager.onFireRemoved(serverWorld, pos);
            }
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }
}
