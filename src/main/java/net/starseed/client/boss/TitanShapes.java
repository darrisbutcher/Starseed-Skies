package net.starseed.client.boss;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.starseed.boss.TitanShape;

/** Builds Minecraft's model parts from the numbers in {@link TitanShape}. */
final class TitanShapes {
    static LayerDefinition layer(TitanShape.Model model) {
        MeshDefinition mesh = new MeshDefinition();
        Map<String, PartDefinition> parts = new HashMap<>();
        for (TitanShape.Part part : model.parts()) {
            CubeListBuilder boxes = CubeListBuilder.create();
            for (TitanShape.Box box : part.boxes) {
                boxes.texOffs(box.u(), box.v()).addBox(box.x, box.y, box.z, box.w, box.h, box.d);
            }
            PartDefinition parent = part.parent == null ? mesh.getRoot() : parts.get(part.parent);
            parts.put(part.name, parent.addOrReplaceChild(part.name, boxes,
                    PartPose.offsetAndRotation(part.x, part.y, part.z, part.rx, part.ry, part.rz)));
        }
        // The layout is in model pixels; the picture itself is DETAIL times as big, which the game does not mind
        return LayerDefinition.create(mesh, model.textureWidth(), model.textureHeight());
    }

    private TitanShapes() {}
}
