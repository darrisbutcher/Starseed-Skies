package net.starseed.client.boss;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import net.starseed.boss.OfferingBlockEntity;

/** The offering, turning slowly above its altar or pedestal. */
public class OfferingRenderer implements BlockEntityRenderer<OfferingBlockEntity, OfferingRenderState> {
    private final ItemModelResolver items;

    public OfferingRenderer(BlockEntityRendererProvider.Context context) {
        items = context.itemModelResolver();
    }

    @Override
    public OfferingRenderState createRenderState() {
        return new OfferingRenderState();
    }

    @Override
    public void extractRenderState(OfferingBlockEntity offering, OfferingRenderState state, float partialTick, Vec3 camera,
            ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(offering, state, partialTick, camera, crumbling);
        items.updateForTopItem(state.item, offering.item(), ItemDisplayContext.GROUND, offering.getLevel(), null, 0);
        float time = offering.getLevel() == null ? 0 : (offering.getLevel().getGameTime() % 24000) + partialTick;
        state.turn = time * 2;
        state.rise = (float) Math.sin(time * 0.08F + offering.getBlockPos().asLong() % 7) * 0.05F;
    }

    @Override
    public void submit(OfferingRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.item.isEmpty()) return;
        poseStack.pushPose();
        poseStack.translate(0.5F, 1.0F + state.rise, 0.5F);
        poseStack.rotateDegrees(Axis.YP, state.turn);
        poseStack.scale(1.4F, 1.4F, 1.4F);
        state.item.submit(poseStack, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }
}
