package de.ron.herdfeuer.registry;

import de.ron.herdfeuer.HerdfeuerMain;
import de.ron.herdfeuer.item.GlutamulettItem;
import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Rarity;

public final class ModItems {
    public static final Item GLUTKRISTALL = register("glutkristall", new Item(new Item.Settings().fireproof()));
    public static final Item GLUTKERN = register("glutkern", new Item(new Item.Settings().fireproof().rarity(Rarity.UNCOMMON)));
    public static final Item GLUTAMULETT = register("glutamulett", new GlutamulettItem(
            new Item.Settings().maxCount(1).fireproof().rarity(Rarity.RARE)));

    public static final BlockItem GLUTKRISTALL_ERZ = registerBlockItem("glutkristall_erz", ModBlocks.GLUTKRISTALL_ERZ);
    public static final BlockItem GLUTSTEIN = registerBlockItem("glutstein", ModBlocks.GLUTSTEIN);
    public static final BlockItem GLUTGLAS = registerBlockItem("glutglas", ModBlocks.GLUTGLAS);
    public static final BlockItem WEGSTEIN = registerBlockItem("wegstein", ModBlocks.WEGSTEIN);
    public static final BlockItem HERDFEUER = registerBlockItem("herdfeuer", ModBlocks.HERDFEUER);

    public static final Item ASCHENGEIST_SPAWN_EGG = register("aschengeist_spawn_egg",
            new SpawnEggItem(ModEntities.ASCHENGEIST, 0x2B1D1A, 0xFF7A1A, new Item.Settings()));

    private ModItems() {
    }

    public static void init() {
        // Class loading performs the registrations above.
    }

    private static Item register(String name, Item item) {
        return Registry.register(Registries.ITEM, HerdfeuerMain.id(name), item);
    }

    private static BlockItem registerBlockItem(String name, Block block) {
        return Registry.register(Registries.ITEM, HerdfeuerMain.id(name),
                new BlockItem(block, new Item.Settings().fireproof()));
    }
}
