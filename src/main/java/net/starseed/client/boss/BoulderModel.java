package net.starseed.client.boss;

import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.starseed.StarseedSkies;
import net.starseed.boss.TitanShape;

public class BoulderModel extends Model<BoulderRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(StarseedSkies.id("titan_boulder"), "main");

    public BoulderModel(ModelPart root) {
        super(root, RenderTypes::entityCutout);
    }

    public static LayerDefinition layer() {
        return TitanShapes.layer(TitanShape.BOULDER);
    }
}
