package de.ron.herdfeuer.item;

import de.ron.herdfeuer.network.HerdfeuerManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;

/**
 * Glutamulett: opens the network panel from anywhere (also enables remote teleports while held) and
 * blocks one incoming damage event, then goes on cooldown.
 */
public final class GlutamulettItem extends Item {
    public GlutamulettItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient() && user instanceof ServerPlayerEntity player) {
            HerdfeuerManager manager = HerdfeuerManager.get();
            if (manager != null) {
                manager.sendPanel(player);
            }
        }
        return TypedActionResult.success(stack, world.isClient());
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("item.herdfeuer.glutamulett.tooltip1").formatted(Formatting.GRAY));
        tooltip.add(Text.translatable("item.herdfeuer.glutamulett.tooltip2").formatted(Formatting.DARK_GRAY));
    }
}
