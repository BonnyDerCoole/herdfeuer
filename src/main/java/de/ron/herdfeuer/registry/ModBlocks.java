package de.ron.herdfeuer.registry;

import de.ron.herdfeuer.HerdfeuerMain;
import de.ron.herdfeuer.block.HerdfeuerBlock;
import de.ron.herdfeuer.block.WegsteinBlock;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;

public final class ModBlocks {
    public static final Block GLUTKRISTALL_ERZ = register("glutkristall_erz", new Block(
            AbstractBlock.Settings.create()
                    .mapColor(MapColor.DEEPSLATE_GRAY)
                    .requiresTool()
                    .strength(4.5F, 3.0F)
                    .sounds(BlockSoundGroup.DEEPSLATE)
                    .luminance(state -> 7)));

    public static final Block GLUTSTEIN = register("glutstein", new Block(
            AbstractBlock.Settings.create()
                    .mapColor(MapColor.ORANGE)
                    .requiresTool()
                    .strength(3.0F, 3.0F)
                    .sounds(BlockSoundGroup.STONE)
                    .luminance(state -> 10)));

    public static final Block GLUTGLAS = register("glutglas", new Block(
            AbstractBlock.Settings.create()
                    .mapColor(MapColor.ORANGE)
                    .strength(0.6F, 0.3F)
                    .sounds(BlockSoundGroup.GLASS)
                    .nonOpaque()
                    .luminance(state -> 15)));

    public static final Block WEGSTEIN = register("wegstein", new WegsteinBlock(
            AbstractBlock.Settings.create()
                    .mapColor(MapColor.STONE_GRAY)
                    .strength(3.5F, 4.0F)
                    .sounds(BlockSoundGroup.STONE)
                    .nonOpaque()
                    .pistonBehavior(net.minecraft.block.piston.PistonBehavior.BLOCK)
                    .luminance(state -> 7)));

    public static final HerdfeuerBlock HERDFEUER = register("herdfeuer", new HerdfeuerBlock(
            AbstractBlock.Settings.create()
                    .mapColor(MapColor.ORANGE)
                    .strength(3.5F, 4.0F)
                    .sounds(BlockSoundGroup.STONE)
                    .nonOpaque()
                    .luminance(state -> state.get(HerdfeuerBlock.LIT) ? 15 : 4)));

    private ModBlocks() {
    }

    public static void init() {
        // Class loading performs the registrations above.
    }

    private static <T extends Block> T register(String name, T block) {
        return Registry.register(Registries.BLOCK, HerdfeuerMain.id(name), block);
    }
}
