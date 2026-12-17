package de.ron.herdfeuer.client;

import de.ron.herdfeuer.entity.AschengeistEntity;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;

/**
 * Custom box model for the Aschengeist: a hooded ember head, a narrow torso, a wispy tail and six
 * floating ash rods. UV layout matches assets/herdfeuer/textures/entity/aschengeist.png (64x64).
 */
public class AschengeistEntityModel extends EntityModel<AschengeistEntity> {
    private static final int ROD_COUNT = 6;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart tail;
    private final ModelPart[] rods = new ModelPart[ROD_COUNT];
    private final float[] basePitch = new float[ROD_COUNT];
    private final float[] baseRoll = new float[ROD_COUNT];

    public AschengeistEntityModel(ModelPart root) {
        super(RenderLayer::getEntityCutoutNoCull);
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.tail = root.getChild("tail");
        ModelPart rodRoot = root.getChild("rods");
        for (int i = 0; i < ROD_COUNT; i++) {
            this.rods[i] = rodRoot.getChild("rod_" + i);
            ModelTransform transform = this.rods[i].getDefaultTransform();
            this.basePitch[i] = transform.pitch;
            this.baseRoll[i] = transform.roll;
        }
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();

        root.addChild("head", ModelPartBuilder.create().uv(0, 0)
                        .cuboid(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F),
                ModelTransform.pivot(0.0F, 0.0F, 0.0F));
        root.addChild("body", ModelPartBuilder.create().uv(32, 0)
                        .cuboid(-3.0F, 0.0F, -2.0F, 6.0F, 8.0F, 4.0F),
                ModelTransform.pivot(0.0F, 0.0F, 0.0F));
        root.addChild("tail", ModelPartBuilder.create().uv(48, 16)
                        .cuboid(-1.5F, 0.0F, -1.5F, 3.0F, 6.0F, 3.0F),
                ModelTransform.pivot(0.0F, 8.0F, 0.0F));

        ModelPartData rods = root.addChild("rods", ModelPartBuilder.create(), ModelTransform.NONE);
        for (int i = 0; i < ROD_COUNT; i++) {
            double angle = Math.PI * 2.0 * i / ROD_COUNT;
            float dx = (float) (Math.cos(angle) * 6.0);
            float dz = (float) (Math.sin(angle) * 6.0);
            float pitch = dz * 0.16F;
            float roll = -dx * 0.16F;
            rods.addChild("rod_" + i, ModelPartBuilder.create().uv((i % 4) * 8, 16)
                            .cuboid(-1.0F, 0.0F, -1.0F, 2.0F, 8.0F, 2.0F),
                    ModelTransform.of(dx, 2.0F, dz, pitch, 0.0F, roll));
        }
        return TexturedModelData.of(data, 64, 64);
    }

    @Override
    public void setAngles(AschengeistEntity entity, float limbAngle, float limbDistance, float animationProgress,
                          float headYaw, float headPitch) {
        this.head.yaw = headYaw * (float) (Math.PI / 180.0);
        this.head.pitch = headPitch * (float) (Math.PI / 180.0);
        this.head.roll = MathHelper.sin(animationProgress * 0.05F) * 0.07F;
        this.body.yaw = MathHelper.sin(animationProgress * 0.06F) * 0.10F;
        this.tail.pitch = 0.15F + MathHelper.cos(animationProgress * 0.1F) * 0.25F;
        this.tail.yaw = MathHelper.sin(animationProgress * 0.08F) * 0.2F;
        for (int i = 0; i < ROD_COUNT; i++) {
            float phase = animationProgress * 0.11F + i * 1.7F;
            this.rods[i].pitch = this.basePitch[i] + MathHelper.sin(phase) * 0.22F;
            this.rods[i].roll = this.baseRoll[i] + MathHelper.cos(phase * 0.8F) * 0.18F;
            this.rods[i].yaw = MathHelper.sin(phase * 0.6F) * 0.25F;
        }
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumer vertices, int light, int overlay, int color) {
        this.head.render(matrices, vertices, light, overlay, color);
        this.body.render(matrices, vertices, light, overlay, color);
        this.tail.render(matrices, vertices, light, overlay, color);
        for (ModelPart rod : this.rods) {
            rod.render(matrices, vertices, light, overlay, color);
        }
    }
}
