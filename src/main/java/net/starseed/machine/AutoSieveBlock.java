package net.starseed.machine;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.starseed.ModContent;
import net.starseed.resource.MeshTier;
import net.starseed.resource.SieveBlock;
import net.starseed.resource.SieveTable;

/**
 * The sieve that works on its own, on Nexus Energy. Its block state only shows what is going on: whether it has a mesh, and
 * what it is sifting. What it holds is in {@link AutoSieveBlockEntity}.
 */
public class AutoSieveBlock extends BaseEntityBlock {
    /** What the block is shown sifting: nothing while it waits, for whatever reason. The rest are {@link SieveBlock.Load}'s. */
    public enum Work implements StringRepresentable {
        NONE("none"), GRAVEL("gravel"), SAND("sand"), DIRT("dirt"), CLAY("clay"), SOUL_SAND("soul_sand"), SOUL_SOIL("soul_soil");

        private final String name;

        Work(String name) {
            this.name = name;
        }

        /** What a stack is sifted as, or NONE if it cannot be. */
        static Work of(ItemStack stack) {
            SieveBlock.Load load = SieveBlock.Load.of(stack);
            return load == SieveBlock.Load.EMPTY ? NONE : valueOf(load.name());
        }

        /** What this kind of work can turn up. */
        List<SieveTable.Drop> drops() {
            return this == NONE ? List.of() : SieveBlock.Load.valueOf(name()).drops;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final BooleanProperty MESH = BooleanProperty.create("mesh");
    public static final EnumProperty<MeshTier> TIER = EnumProperty.create("tier", MeshTier.class);
    public static final EnumProperty<Work> WORK = EnumProperty.create("work", Work.class);
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 15, 16);

    public AutoSieveBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(MESH, false).setValue(TIER, MeshTier.STRING).setValue(WORK, Work.NONE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(MESH, TIER, WORK);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AutoSieveBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModContent.AUTO_SIEVE_ENTITY, AutoSieveBlockEntity::tick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof AutoSieveBlockEntity sieve) player.openMenu(sieve);
        return InteractionResult.SUCCESS;
    }
}
