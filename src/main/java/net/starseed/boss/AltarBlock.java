package net.starseed.boss;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.starseed.ModContent;

/**
 * The altar that calls the titan. It holds the Supernova Heart, and is lit with flint and steel or a fire charge. With an empty hand and
 * nothing on it, it says what it still wants and gives back any chapter star that has been lost.
 */
public class AltarBlock extends OfferingBlock {
    private static final VoxelShape SHAPE = Shapes.or(Block.box(1, 0, 1, 15, 4, 15), Block.box(4, 4, 4, 12, 11, 12),
            Block.box(1, 11, 1, 15, 14, 15));

    public AltarBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean takes(ItemStack stack) {
        return stack.is(ModContent.SUPERNOVA_HEART.asItem());
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        boolean flint = stack.is(Items.FLINT_AND_STEEL);
        if (!flint && !stack.is(Items.FIRE_CHARGE)) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (level instanceof ServerLevel server && player instanceof ServerPlayer lighter && Arena.light(lighter, server, pos)) {
            if (flint) stack.hurtAndBreak(1, player, hand);
            else stack.consume(1, player);
        }
        return InteractionResult.SUCCESS; // used up on the altar, so that no fire is set
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        InteractionResult taken = super.useWithoutItem(state, level, pos, player, hit);
        if (taken != InteractionResult.PASS) return taken;
        if (level instanceof ServerLevel server && player instanceof ServerPlayer asking) {
            ChapterStars.giveBack(asking, server, pos);
            Arena.tell(asking, Arena.wanting(server, pos));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
