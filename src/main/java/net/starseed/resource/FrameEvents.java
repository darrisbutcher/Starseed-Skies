package net.starseed.resource;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.starseed.island.SkyStart;

/**
 * A crafted End Portal Frame cannot be broken, and one facing the wrong way never opens a portal. So in a Starseed world, sneaking and
 * using an empty hand on a frame with no eye in it picks it up again.
 */
public final class FrameEvents {
    public static void register() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            BlockPos pos = hit.getBlockPos();
            BlockState state = level.getBlockState(pos);
            if (hand != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || !player.getMainHandItem().isEmpty()
                    || player.isSpectator() || !player.mayBuild()
                    || !state.is(Blocks.END_PORTAL_FRAME) || state.getValue(EndPortalFrameBlock.HAS_EYE)) {
                return InteractionResult.PASS;
            }
            if (level instanceof ServerLevel server) {
                if (!SkyStart.isSkies(server.getServer())) return InteractionResult.PASS;
                server.removeBlock(pos, false);
                // The client only swings: nothing here was predicted, and what does not fit is dropped at the player's feet
                player.getInventory().placeItemBackInInventory(new ItemStack(Items.END_PORTAL_FRAME), Prediction.SERVER_ONLY);
            }
            return InteractionResult.SUCCESS;
        });
    }

    private FrameEvents() {}
}
