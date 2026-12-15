package net.starseed.resource;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.server.level.ServerLevel;
import net.starseed.dawn.NewDawn;
import net.starseed.island.SkyStart;
import net.starseed.quest.TrophyProgress;

/**
 * Put a mesh on it, then a block of something it takes (see {@link Load}), then keep right-clicking. Everything it holds is in its
 * block state, so it needs no block entity.
 */
public class SieveBlock extends Block {
    /** What can be on the mesh. */
    public enum Load implements StringRepresentable {
        EMPTY("empty", Items.AIR, List.of()),
        GRAVEL("gravel", Items.GRAVEL, SieveTable.GRAVEL),
        SAND("sand", Items.SAND, SieveTable.SAND),
        DIRT("dirt", Items.DIRT, SieveTable.DIRT),
        CLAY("clay", Items.CLAY, SieveTable.CLAY),
        SOUL_SAND("soul_sand", Items.SOUL_SAND, SieveTable.SOUL_SAND),
        SOUL_SOIL("soul_soil", Items.SOUL_SOIL, SieveTable.SOUL_SOIL);

        private final String name;
        /** The block's own item, and what it can hold. */
        public final Item item;
        public final List<SieveTable.Drop> drops;

        Load(String name, Item item, List<SieveTable.Drop> drops) {
            this.name = name;
            this.item = item;
            this.drops = drops;
        }

        /** What a stack goes on the mesh as, or EMPTY if it does not. */
        public static Load of(ItemStack stack) {
            for (Load load : values()) {
                if (load != EMPTY && stack.is(load.item)) return load;
            }
            return EMPTY;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    /** The clicks a block takes (fewer after a New Dawn), and the steps its heap sinks in. */
    public static final int CLICKS = 8;
    public static final BooleanProperty MESH = BooleanProperty.create("mesh");
    /** Which mesh it is, while there is one. A sieve from before there were tiers reads as string, which is what it has. */
    public static final EnumProperty<MeshTier> TIER = EnumProperty.create("tier", MeshTier.class);
    public static final EnumProperty<Load> LOAD = EnumProperty.create("load", Load.class);
    /** How far through its block the sieve is, in eighths: the heap stands that much lower. */
    public static final IntegerProperty PROGRESS = IntegerProperty.create("progress", 0, CLICKS - 1);
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 12, 16);

    public SieveBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(MESH, false).setValue(TIER, MeshTier.STRING)
                .setValue(LOAD, Load.EMPTY).setValue(PROGRESS, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(MESH, TIER, LOAD, PROGRESS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!state.getValue(MESH)) {
            MeshTier tier = MeshTier.of(stack);
            if (tier == null) return InteractionResult.TRY_WITH_EMPTY_HAND;
            if (!level.isClientSide()) {
                level.setBlockAndUpdate(pos, state.setValue(MESH, true).setValue(TIER, tier));
                stack.consume(1, player);
            }
            return InteractionResult.SUCCESS;
        }
        if (state.getValue(LOAD) == Load.EMPTY) {
            Load load = Load.of(stack);
            if (load == Load.EMPTY) return InteractionResult.TRY_WITH_EMPTY_HAND;
            if (!level.isClientSide()) {
                level.setBlockAndUpdate(pos, state.setValue(LOAD, load).setValue(PROGRESS, 0));
                stack.consume(1, player);
            }
            return InteractionResult.SUCCESS;
        }
        return sift(state, level, pos);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(LOAD) == Load.EMPTY) return InteractionResult.PASS;
        return sift(state, level, pos);
    }

    private InteractionResult sift(BlockState state, Level level, BlockPos pos) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        level.playSound(null, pos, SoundEvents.GRAVEL_HIT, SoundSource.BLOCKS, 0.6F, 1.2F);
        // The eighths shown also say how many clicks have been made, however many the block takes
        int total = NewDawn.sieveClicks(SkyStart.dawn((ServerLevel) level));
        int shown = SieveTable.shownAfterClick(state.getValue(PROGRESS), total, CLICKS);
        if (shown < CLICKS) {
            level.setBlockAndUpdate(pos, state.setValue(PROGRESS, shown));
            return InteractionResult.SUCCESS;
        }
        for (String id : SieveTable.roll(state.getValue(LOAD).drops, state.getValue(TIER).strength, level.getRandom()::nextDouble)) {
            popResource(level, pos.above(), new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id))));
        }
        level.setBlockAndUpdate(pos, state.setValue(LOAD, Load.EMPTY).setValue(PROGRESS, 0));
        TrophyProgress.sifted((ServerLevel) level);
        return InteractionResult.SUCCESS;
    }
}
