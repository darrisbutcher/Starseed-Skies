package net.starseed.client.boss;

import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.starseed.ModContent;

/** What the client needs to draw the boss. */
public final class BossClient {
    public static void register() {
        ModelLayerRegistry.registerModelLayer(TitanModel.LAYER, TitanModel::layer);
        ModelLayerRegistry.registerModelLayer(BoulderModel.LAYER, BoulderModel::layer);
        EntityRendererRegistry.register(ModContent.TITAN, TitanRenderer::new);
        EntityRendererRegistry.register(ModContent.BOULDER, BoulderRenderer::new);
        BlockEntityRendererRegistry.register(ModContent.OFFERING_ENTITY, OfferingRenderer::new);
    }

    private BossClient() {}
}
