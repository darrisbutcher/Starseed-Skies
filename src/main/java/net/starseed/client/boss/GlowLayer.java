package net.starseed.client.boss;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Function;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** Draws what shines of a model again at full brightness, from a picture that holds nothing else. */
class GlowLayer<S extends LivingEntityRenderState, M extends EntityModel<S>> extends RenderLayer<S, M> {
    private final Function<S, Identifier> picture;

    GlowLayer(RenderLayerParent<S, M> parent, Function<S, Identifier> picture) {
        super(parent);
        this.picture = picture;
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
        collector.order(1).submitModel(getParentModel(), state, poseStack, RenderTypes.eyes(picture.apply(state)), light,
                OverlayTexture.NO_OVERLAY, state.outlineColor);
    }
}
