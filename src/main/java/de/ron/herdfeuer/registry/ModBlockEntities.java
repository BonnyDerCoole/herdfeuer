package de.ron.herdfeuer.registry;

import de.ron.herdfeuer.HerdfeuerMain;
import de.ron.herdfeuer.block.entity.HerdfeuerBlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModBlockEntities {
    public static final BlockEntityType<HerdfeuerBlockEntity> HERDFEUER = Registry.register(
            Registries.BLOCK_ENTITY_TYPE,
            HerdfeuerMain.id("herdfeuer"),
            BlockEntityType.Builder.create(HerdfeuerBlockEntity::new, ModBlocks.HERDFEUER).build(null));

    private ModBlockEntities() {
    }

    public static void init() {
        // Class loading performs the registration above.
    }
}
