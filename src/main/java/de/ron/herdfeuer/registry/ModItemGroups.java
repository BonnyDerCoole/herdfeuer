package de.ron.herdfeuer.registry;

import de.ron.herdfeuer.HerdfeuerMain;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;

public final class ModItemGroups {
    public static final RegistryKey<ItemGroup> HERDFEUER_GROUP =
            RegistryKey.of(RegistryKeys.ITEM_GROUP, HerdfeuerMain.id("herdfeuer"));

    private ModItemGroups() {
    }

    public static void init() {
        Registry.register(Registries.ITEM_GROUP, HERDFEUER_GROUP, FabricItemGroup.builder()
                .displayName(Text.translatable("itemGroup.herdfeuer"))
                .icon(() -> new ItemStack(ModItems.GLUTKERN))
                .entries((context, entries) -> {
                    entries.add(ModBlocks.HERDFEUER);
                    entries.add(ModBlocks.WEGSTEIN);
                    entries.add(ModItems.GLUTKERN);
                    entries.add(ModItems.GLUTKRISTALL);
                    entries.add(ModBlocks.GLUTKRISTALL_ERZ);
                    entries.add(ModBlocks.GLUTSTEIN);
                    entries.add(ModBlocks.GLUTGLAS);
                    entries.add(ModItems.GLUTAMULETT);
                    entries.add(ModItems.ASCHENGEIST_SPAWN_EGG);
                })
                .build());
    }
}
