package net.starseed.tree;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The heart of the Supernova tree. It hangs high, often over nothing, so breaking it puts it in your hands instead of letting it fall. */
public class SupernovaHeartBlock extends Block {
    public SupernovaHeartBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void playerDestroy(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state, BlockEntity entity,
            ItemStack tool) {
        player.awardStat(Stats.BLOCK_MINED.get(this));
        // Into the inventory, or at your feet if there is no room
        player.getInventory().placeItemBackInInventory(new ItemStack(this), Prediction.SERVER_ONLY);
    }
}
