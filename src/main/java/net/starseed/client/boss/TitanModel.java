package net.starseed.client.boss;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;
import net.starseed.StarseedSkies;
import net.starseed.boss.TitanEntity;
import net.starseed.boss.TitanShape;

/** The star titan's model and the way it moves: the poses drawn in docs/previews/titan. */
public class TitanModel extends EntityModel<TitanRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(StarseedSkies.id("star_titan"), "main");

    private final ModelPart head, core, leftArm, rightArm, leftLeg, rightLeg, held, shards;

    public TitanModel(ModelPart root) {
        super(root);
        ModelPart torso = root.getChild("torso");
        head = torso.getChild("head");
        core = torso.getChild("core");
        leftArm = root.getChild("left_arm");
        rightArm = root.getChild("right_arm");
        leftLeg = root.getChild("left_leg");
        rightLeg = root.getChild("right_leg");
        held = leftArm.getChild("held");
        shards = root.getChild("shards");
    }

    public static LayerDefinition layer() {
        return TitanShapes.layer(TitanShape.TITAN);
    }

    @Override
    public void setupAnim(TitanRenderState state) {
        super.setupAnim(state);
        float age = state.ageInTicks, t = state.moveTime;
        head.yRot += Mth.clamp(state.yRot, -40, 40) * Mth.DEG_TO_RAD;
        head.xRot += Mth.clamp(state.xRot, -15, 30) * Mth.DEG_TO_RAD;
        core.zRot += age * (state.angry ? 0.12F : 0.03F);
        shards.yRot = age * (state.angry ? 0.09F : 0.03F);
        for (int i = 0; i < 4; i++) {
            shards.getChild("shard_" + i).y += Mth.sin(age * 0.08F + i * 1.7F) * 3;
        }
        held.visible = state.move == TitanEntity.THROW && t > 6 && t < TitanEntity.THROW_LETS_GO;

        float stride = Mth.sin(state.walkAnimationPos * 0.35F) * Math.min(1, state.walkAnimationSpeed);
        leftLeg.xRot += stride * 0.5F;
        rightLeg.xRot -= stride * 0.5F;
        leftArm.zRot -= Mth.sin(age * 0.05F) * 0.03F;
        rightArm.zRot += Mth.sin(age * 0.05F) * 0.03F;
        if (state.move == TitanEntity.SLAM) slam(t);
        else if (state.move == TitanEntity.THROW) hurl(t);
        else {
            leftArm.xRot -= stride * 0.55F;
            rightArm.xRot += stride * 0.55F;
        }
    }

    /** Both fists go up, and are brought down on the ground as the ring goes out. */
    private void slam(float t) {
        float swing;
        if (t < 20) swing = -2.36F * ease(t / 20);
        else if (t < 26) swing = -2.36F;
        else if (t < TitanEntity.SLAM_HITS) swing = -2.36F + 1.86F * (t - 26) / (TitanEntity.SLAM_HITS - 26);
        else if (t < 40) swing = -0.5F;
        else swing = -0.5F * (1 - ease((t - 40) / (TitanEntity.SLAM_OVER - 40)));
        leftArm.xRot += swing;
        rightArm.xRot += swing;
        // the arms close in over its head
        float closed = Mth.clamp(-swing / 2.36F, 0, 1) * 0.19F;
        leftArm.zRot += closed;
        rightArm.zRot -= closed;
    }

    /** The left arm lifts a boulder over and behind its head, then brings it over the top. */
    private void hurl(float t) {
        float lifted, pointing;
        int letGo = TitanEntity.THROW_LETS_GO;
        if (t < 18) {
            lifted = 2.8F * ease(t / 18);
            pointing = -1.2F * ease(t / 18);
        } else if (t < letGo) {
            lifted = 2.8F;
            pointing = -1.2F;
        } else if (t < letGo + 6) {
            lifted = 2.8F + 1.8F * ease((t - letGo) / 6);
            pointing = -1.2F + 1.2F * ease((t - letGo) / 6);
        } else { // on forwards and down, the short way back to where it hangs
            lifted = (4.6F - Mth.TWO_PI) * (1 - ease((t - letGo - 6) / (TitanEntity.THROW_OVER - letGo - 6)));
            pointing = 0;
        }
        leftArm.xRot += lifted;
        rightArm.xRot += pointing;
    }

    private static float ease(float part) {
        float p = Mth.clamp(part, 0, 1);
        return p * p * (3 - 2 * p);
    }
}
