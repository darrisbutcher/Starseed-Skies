package net.starseed.client.boss;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.starseed.StarseedSkies;
import net.starseed.boss.TitanBoulder;

/** A tumbling boulder. */
public class BoulderRenderer extends EntityRenderer<TitanBoulder, BoulderRenderState> {
    private static final Identifier PICTURE = StarseedSkies.id("textures/entity/titan_boulder.png");
    private static final Identifier GLOW = StarseedSkies.id("textures/entity/titan_boulder_glow.png");

    private final BoulderModel model;

    public BoulderRenderer(EntityRendererProvider.Context context) {
        super(context);
        model = new BoulderModel(context.bakeLayer(BoulderModel.LAYER));
    }

    @Override
    public BoulderRenderState createRenderState() {
        return new BoulderRenderState();
    }

    @Override
    public void extractRenderState(TitanBoulder boulder, BoulderRenderState state, float partialTick) {
        super.extractRenderState(boulder, state, partialTick);
        state.size = boulder.size();
    }

    @Override
    public void submit(BoulderRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.6F, 0.0F);
        poseStack.rotateDegrees(Axis.YP, state.ageInTicks * 7);
        poseStack.rotateDegrees(Axis.XP, state.ageInTicks * 11);
        poseStack.scale(state.size, state.size, state.size);
        collector.submitModel(model, state, poseStack, RenderTypes.entityCutout(PICTURE), state.lightCoords, OverlayTexture.NO_OVERLAY,
                state.outlineColor);
        collector.order(1).submitModel(model, state, poseStack, RenderTypes.eyes(GLOW), state.lightCoords, OverlayTexture.NO_OVERLAY,
                state.outlineColor);
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }
}
