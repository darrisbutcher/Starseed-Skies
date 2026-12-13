package net.starseed.resource;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.starseed.StarseedSkies;

/**
 * Takes sixteen cobblestone, one a click, and with a flame underneath melts them into a bucket of lava in about a minute.
 * Everything it holds is in its block state, so it needs no block entity.
 */
public class CrucibleBlock extends Block {
    public static final int COBBLE_NEEDED = 16, MELT_TICKS = 1200;
    public static final IntegerProperty COBBLE = IntegerProperty.create("cobble", 0, COBBLE_NEEDED);
    public static final BooleanProperty LAVA = BooleanProperty.create("lava");
    /** What counts as a flame: torches, fire, lava and campfires. A campfire also has to be burning. */
    public static final TagKey<Block> HEAT = TagKey.create(Registries.BLOCK, StarseedSkies.id("crucible_heat"));

    public CrucibleBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(COBBLE, 0).setValue(LAVA, false));
    }

    public static boolean heats(BlockState below) {
        return below.is(HEAT) && (!below.hasProperty(CampfireBlock.LIT) || below.getValue(CampfireBlock.LIT));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(COBBLE, LAVA);
    }

    // Melting starts from whichever comes last, the sixteenth cobblestone or the flame

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (state.getValue(COBBLE) == COBBLE_NEEDED && heats(level.getBlockState(pos.below()))) {
            level.scheduleTick(pos, this, MELT_TICKS);
        }
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
            BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        if (direction == Direction.DOWN && state.getValue(COBBLE) == COBBLE_NEEDED && heats(neighbour)) {
            ticks.scheduleTick(pos, this, MELT_TICKS);
        }
        return state;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(COBBLE) != COBBLE_NEEDED || !heats(level.getBlockState(pos.below()))) return;
        level.setBlockAndUpdate(pos, state.setValue(COBBLE, 0).setValue(LAVA, true));
        level.playSound(null, pos, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(LAVA) && stack.is(Items.BUCKET)) {
            if (!level.isClientSide()) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.LAVA_BUCKET)));
                level.setBlockAndUpdate(pos, state.setValue(LAVA, false));
                level.playSound(null, pos, SoundEvents.BUCKET_FILL_LAVA, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        if (!stack.is(Items.COBBLESTONE)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        // A full crucible swallows the click, so holding the button does not build a pile of cobblestone on top of it
        if (state.getValue(LAVA) || state.getValue(COBBLE) == COBBLE_NEEDED) return InteractionResult.CONSUME;
        if (!level.isClientSide()) {
            level.setBlockAndUpdate(pos, state.setValue(COBBLE, state.getValue(COBBLE) + 1));
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 0.6F, 1.2F);
        }
        return InteractionResult.SUCCESS;
    }
}
