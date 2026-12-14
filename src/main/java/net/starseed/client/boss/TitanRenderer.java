package net.starseed.client.boss;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.starseed.StarseedSkies;
import net.starseed.boss.TitanEntity;

public class TitanRenderer extends MobRenderer<TitanEntity, TitanRenderState, TitanModel> {
    private static final Identifier CALM = picture("titan"), ANGRY = picture("titan_angry");
    private static final Identifier CALM_GLOW = picture("titan_glow"), ANGRY_GLOW = picture("titan_angry_glow");

    public TitanRenderer(EntityRendererProvider.Context context) {
        super(context, new TitanModel(context.bakeLayer(TitanModel.LAYER)), 2.2F);
        addLayer(new GlowLayer<>(this, state -> state.angry ? ANGRY_GLOW : CALM_GLOW));
    }

    private static Identifier picture(String name) {
        return StarseedSkies.id("textures/entity/" + name + ".png");
    }

    @Override
    public TitanRenderState createRenderState() {
        return new TitanRenderState();
    }

    @Override
    public void extractRenderState(TitanEntity titan, TitanRenderState state, float partialTick) {
        super.extractRenderState(titan, state, partialTick);
        state.move = titan.move();
        state.moveTime = titan.moveTicks() + partialTick;
        state.angry = titan.angry();
    }

    @Override
    public Identifier getTextureLocation(TitanRenderState state) {
        return state.angry ? ANGRY : CALM;
    }

    /** Its arms and crystals reach well outside its hitbox. */
    @Override
    protected AABB getBoundingBoxForCulling(TitanEntity titan, float partialTick) {
        return super.getBoundingBoxForCulling(titan, partialTick).inflate(3.0, 3.0, 3.0);
    }
}
