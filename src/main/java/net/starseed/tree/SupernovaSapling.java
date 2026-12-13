package net.starseed.tree;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;
import net.starseed.ModContent;
import net.starseed.quest.TrophyProgress;

/**
 * The Supernova Seed. It grows like the other seeds, only slower, into the one great tree of {@link SupernovaShape}. It waits for as long
 * as something is in the way.
 */
public class SupernovaSapling extends StarSapling {
    public SupernovaSapling(TreeGrower grower, Properties properties) {
        super(grower, properties);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) == 0) super.randomTick(state, level, pos, random);
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, BonemealSource source) {
        return true; // the usual check asks the tree's feature, and this tree is built here instead
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
        return random.nextFloat() < 0.15F;
    }

    /** The first time it only gets ready, as any seed does; the second time it opens. */
    @Override
    public void advanceTree(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
        if (state.getValue(STAGE) == 0) {
            level.setBlockAndUpdate(pos, state.setValue(STAGE, 1));
        } else if (room(level, pos)) {
            open(level, pos);
            TrophyProgress.grown(level, this);
        }
    }

    private static boolean room(ServerLevel level, BlockPos seed) {
        for (SupernovaShape.At at : SupernovaShape.needed()) {
            BlockPos pos = seed.offset(at.x(), at.y(), at.z());
            if (!level.isInsideBuildHeight(pos)) return false;
            if (!pos.equals(seed) && !free(level.getBlockState(pos))) return false;
        }
        return true;
    }

    private static boolean free(BlockState there) {
        return there.canBeReplaced() || there.is(BlockTags.LEAVES);
    }

    /** Builds the tree, with a burst of light and sound. */
    private static void open(ServerLevel level, BlockPos seed) {
        BlockState log = ModContent.SUPERNOVA_LOG.defaultBlockState();
        // These leaves stay when the trunk is cut: the crown is wider than leaves can reach from wood
        BlockState leaves = ModContent.SUPERNOVA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (SupernovaShape.At at : SupernovaShape.LOGS) level.setBlockAndUpdate(seed.offset(at.x(), at.y(), at.z()), log);
        for (SupernovaShape.At at : SupernovaShape.LEAVES) {
            BlockPos pos = seed.offset(at.x(), at.y(), at.z());
            if (free(level.getBlockState(pos))) level.setBlockAndUpdate(pos, leaves);
        }
        SupernovaShape.At heart = SupernovaShape.HEART;
        level.setBlockAndUpdate(seed.offset(heart.x(), heart.y(), heart.z()), ModContent.SUPERNOVA_HEART.defaultBlockState());

        double x = seed.getX() + 1, y = seed.getY() + 12, z = seed.getZ() + 1;
        level.sendParticles(ParticleTypes.END_ROD, x, y, z, 500, 4.0, 3.0, 4.0, 0.25);
        level.playSound(null, seed, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 3.0F, 1.0F);
        level.playSound(null, seed, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.BLOCKS, 3.0F, 0.7F);
    }
}
