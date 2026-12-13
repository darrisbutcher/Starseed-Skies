package net.starseed.island;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.starseed.ModContent;
import net.starseed.dawn.NewDawn;

/** The starting rock: a small drifting asteroid with a patch of soil on top and a chest, which holds more after a New Dawn. */
public final class Island {
    /** {@code centre} is the top (grass) block in the middle of the island; players stand one above it. */
    public static void build(ServerLevel level, BlockPos centre, int dawn) {
        // Each layer downward is narrower, so the rock tapers to a point
        int[] radius = {3, 3, 2, 1, 0};
        for (int depth = 0; depth < radius.length; depth++) {
            int r = radius[depth];
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    if (x * x + z * z > r * r + 1) continue;
                    BlockState block;
                    if (depth == 0) block = x * x + z * z <= 4 ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.TUFF.defaultBlockState();
                    else if (depth == 1) block = x * x + z * z <= 2 ? Blocks.DIRT.defaultBlockState() : Blocks.TUFF.defaultBlockState();
                    else block = Blocks.DEEPSLATE.defaultBlockState();
                    level.setBlockAndUpdate(centre.offset(x, -depth, z), block);
                }
            }
        }
        BlockPos chest = chestPos(centre);
        level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
        if (level.getBlockEntity(chest) instanceof ChestBlockEntity contents) {
            contents.setItem(11, new ItemStack(ModContent.STAR_SAPLING, NewDawn.starseeds(dawn)));
            contents.setItem(13, new ItemStack(Items.BONE_MEAL, NewDawn.boneMeal(dawn)));
            contents.setItem(15, new ItemStack(Items.BREAD, NewDawn.bread(dawn)));
        }
    }

    public static BlockPos chestPos(BlockPos centre) {
        return centre.offset(-2, 1, 0);
    }

    private Island() {}
}
