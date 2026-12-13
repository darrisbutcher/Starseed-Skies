package net.starseed.tree;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;
import net.starseed.dawn.NewDawn;
import net.starseed.island.SkyStart;
import net.starseed.quest.TrophyProgress;

/** A seed of one of the mod's trees. It grows faster after a New Dawn. */
public class StarSapling extends SaplingBlock {
    public StarSapling(TreeGrower grower, Properties properties) {
        super(grower, properties);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        super.randomTick(state, level, pos, random);
        // Now and then a second chance, as often as this world is faster
        if (random.nextDouble() < NewDawn.faster(SkyStart.dawn(level))) {
            BlockState now = level.getBlockState(pos);
            if (now.is(this)) super.randomTick(now, level, pos, random);
        }
    }

    /** A seed that is gone once it has had its turn has grown into its tree. */
    @Override
    public void advanceTree(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
        super.advanceTree(level, pos, state, random);
        if (state.getValue(STAGE) == 1 && !level.getBlockState(pos).is(this)) TrophyProgress.grown(level, this);
    }
}
