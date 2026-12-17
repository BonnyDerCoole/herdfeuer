package de.ron.herdfeuer;

import de.ron.herdfeuer.command.HerdfeuerCommand;
import de.ron.herdfeuer.entity.AschengeistEntity;
import de.ron.herdfeuer.network.HerdfeuerManager;
import de.ron.herdfeuer.networking.HerdfeuerNetworking;
import de.ron.herdfeuer.registry.ModBlockEntities;
import de.ron.herdfeuer.registry.ModBlocks;
import de.ron.herdfeuer.registry.ModEntities;
import de.ron.herdfeuer.registry.ModItemGroups;
import de.ron.herdfeuer.registry.ModItems;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.registry.FuelRegistry;
import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.world.gen.GenerationStep;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class HerdfeuerMain implements ModInitializer {
    public static final String MOD_ID = "herdfeuer";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModBlocks.init();
        ModEntities.init();
        ModItems.init();
        ModBlockEntities.init();
        ModItemGroups.init();

        // Glutstein is a decent fuel source (8 items per block).
        FuelRegistry.INSTANCE.add(ModBlocks.GLUTSTEIN, 1600);

        // Glutkristall-Erz generates between Y=-50 and Y=-1 in all overworld biomes.
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Feature.UNDERGROUND_ORES,
                RegistryKey.of(RegistryKeys.PLACED_FEATURE, id("glutkristall_erz")));
        // Aschengeister spawn as part of the monster pool; their spawn rule checks darkness and fire protection.
        BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), SpawnGroup.MONSTER, ModEntities.ASCHENGEIST, 20, 1, 2);

        HerdfeuerNetworking.registerCommon();
        registerEvents();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                HerdfeuerCommand.register(dispatcher, registryAccess));
        LOGGER.info("Herdfeuer initialized.");
    }

    private static void registerEvents() {
        ServerLifecycleEvents.SERVER_STARTED.register(HerdfeuerManager::start);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> HerdfeuerManager.stop());

        ServerTickEvents.END_WORLD_TICK.register(world -> {
            HerdfeuerManager manager = HerdfeuerManager.get();
            if (manager != null) {
                manager.tickWorld(world);
            }
        });

        // Glutamulett: blocks one incoming damage event while held, then goes on cooldown.
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayerEntity player) || amount <= 0.0F) {
                return true;
            }
            if (source.isOf(DamageTypes.OUT_OF_WORLD) || source.isOf(DamageTypes.GENERIC_KILL)) {
                return true;
            }
            if (player.isCreative() || player.isSpectator()) {
                return true;
            }
            HerdfeuerManager manager = HerdfeuerManager.get();
            if (manager == null || !manager.isHoldingAmulet(player)) {
                return true;
            }
            if (player.getItemCooldownManager().isCoolingDown(ModItems.GLUTAMULETT)) {
                return true;
            }
            int cooldownSeconds = manager.config().amuletCooldownSeconds;
            player.getItemCooldownManager().set(ModItems.GLUTAMULETT, Math.max(1, cooldownSeconds * 20));
            player.sendMessage(Text.translatable("message.herdfeuer.amulet_blocked", cooldownSeconds).formatted(Formatting.GOLD), true);
            player.getServerWorld().playSound((PlayerEntity) null, player.getBlockPos(), SoundEvents.ITEM_SHIELD_BLOCK,
                    SoundCategory.PLAYERS, 1.0F, 1.1F);
            return false;
        });

        // Advancement "Aschenjäger" for killing an Aschengeist.
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof AschengeistEntity
                    && source.getAttacker() instanceof ServerPlayerEntity player
                    && player.getServer() != null) {
                AdvancementEntry entry = player.getServer().getAdvancementLoader().get(id("aschenjaeger"));
                if (entry != null) {
                    player.getAdvancementTracker().grantCriterion(entry, "slain");
                }
            }
        });
    }
}
