package de.ron.herdfeuer.client;

import de.ron.herdfeuer.HerdfeuerMain;
import de.ron.herdfeuer.networking.HerdfeuerNetworking;
import de.ron.herdfeuer.registry.ModBlocks;
import de.ron.herdfeuer.registry.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.model.EntityModelLayer;

public final class HerdfeuerClient implements ClientModInitializer {
    public static final EntityModelLayer ASCHENGEIST_LAYER =
            new EntityModelLayer(HerdfeuerMain.id("aschengeist"), "main");

    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(ModEntities.ASCHENGEIST, AschengeistEntityRenderer::new);
        EntityModelLayerRegistry.registerModelLayer(ASCHENGEIST_LAYER, AschengeistEntityModel::getTexturedModelData);
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.GLUTGLAS, RenderLayer.getTranslucent());

        ClientPlayNetworking.registerGlobalReceiver(HerdfeuerNetworking.OpenPanelS2CPayload.ID, (payload, context) ->
                context.client().execute(() -> HerdfeuerPanelScreen.openOrUpdate(payload.snapshot())));
    }
}
