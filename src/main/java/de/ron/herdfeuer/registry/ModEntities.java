package de.ron.herdfeuer.registry;

import de.ron.herdfeuer.HerdfeuerMain;
import de.ron.herdfeuer.entity.AschengeistEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnLocationTypes;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.world.Heightmap;

public final class ModEntities {
    public static final EntityType<AschengeistEntity> ASCHENGEIST = Registry.register(
            Registries.ENTITY_TYPE,
            HerdfeuerMain.id("aschengeist"),
            EntityType.Builder.create(AschengeistEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.8F, 2.1F)
                    .eyeHeight(1.7F)
                    .maxTrackingRange(8)
                    .makeFireImmune()
                    .build(null));

    private ModEntities() {
    }

    public static void init() {
        FabricDefaultAttributeRegistry.register(ASCHENGEIST, AschengeistEntity.createAschengeistAttributes());
        SpawnRestriction.register(ASCHENGEIST, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                AschengeistEntity::canSpawn);
    }
}
