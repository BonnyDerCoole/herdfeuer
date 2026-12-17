package de.ron.herdfeuer.client;

import de.ron.herdfeuer.HerdfeuerMain;
import de.ron.herdfeuer.entity.AschengeistEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

public class AschengeistEntityRenderer extends MobEntityRenderer<AschengeistEntity, AschengeistEntityModel> {
    private static final Identifier TEXTURE = HerdfeuerMain.id("textures/entity/aschengeist.png");

    public AschengeistEntityRenderer(EntityRendererFactory.Context context) {
        super(context, new AschengeistEntityModel(context.getPart(HerdfeuerClient.ASCHENGEIST_LAYER)), 0.45F);
    }

    @Override
    public Identifier getTexture(AschengeistEntity entity) {
        return TEXTURE;
    }

    @Override
    protected RenderLayer getRenderLayer(AschengeistEntity entity, boolean showBody, boolean translucent, boolean showOutline) {
        // Emissive layer makes the ash wraith glow in dark caves.
        return RenderLayer.getEntityTranslucentEmissive(TEXTURE);
    }

    @Override
    protected void scale(AschengeistEntity entity, MatrixStack matrices, float amount) {
        matrices.scale(1.05F, 1.05F, 1.05F);
    }
}
