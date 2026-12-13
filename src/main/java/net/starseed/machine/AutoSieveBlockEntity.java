package net.starseed.machine;

import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.nexium.energy.EnergyBuffer;
import net.nexium.energy.MachineEnergy;
import net.minecraft.server.level.ServerLevel;
import net.starseed.ModContent;
import net.starseed.dawn.NewDawn;
import net.starseed.island.SkyStart;
import net.starseed.quest.TrophyProgress;
import net.starseed.resource.MeshTier;
import net.starseed.resource.SieveTable;

/**
 * Sifts a block of gravel or dirt every {@link #TICKS} ticks (fewer after a New Dawn) while it has a mesh and power. Hoppers and conduits put blocks and the
 * mesh in from any side, and can only take finds out. What does not fit in the output waits, and nothing more is sifted until it does.
 */
public class AutoSieveBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    public static final int INPUT = 0, MESH = 1, FIRST_OUTPUT = 2, SIZE = 11;
    /**
     * Ticks a block takes, and the base cost of each in Nexus Energy. As with Nexium's own machines, its multiplier (5 unless
     * changed) goes on top, so at its default this uses 40 a tick, one Combustion Generator's worth, and holds 20,000.
     */
    public static final int TICKS = 40, COST = 8;
    public static final long CAPACITY = 4_000;
    /** How long it can go without working before the block stops looking busy, so a weak supply doesn't make it flicker. */
    private static final int IDLE_AFTER = 10;
    static final int DATA = 7;
    private static final int[] SLOTS = IntStream.range(0, SIZE).toArray();

    private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    /** What the last block held that has not found room in the output yet. */
    private final NonNullList<ItemStack> found =
            NonNullList.withSize(SieveTable.GRAVEL.size() + SieveTable.DIRT.size(), ItemStack.EMPTY);
    private final EnergyBuffer energy = EnergyBuffer.machine(MachineEnergy.scale(CAPACITY), this::setChanged);
    private int progress, idle = IDLE_AFTER;
    /** The ticks a block takes in this world: fewer than {@link #TICKS} after a New Dawn. */
    private int ticks = TICKS;
    private Item sifting;

    /** What the screen needs, in halves where a number is too big for the 16 bits that are sent. */
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> progress;
                case 1 -> (int) (energy.stored() & 0xFFFF);
                case 2 -> (int) (energy.stored() >>> 16 & 0xFFFF);
                case 3 -> (int) (energy.capacity() & 0xFFFF);
                case 4 -> (int) (energy.capacity() >>> 16 & 0xFFFF);
                case 5 -> MachineEnergy.scale(COST);
                default -> ticks;
            };
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return DATA;
        }
    };

    public AutoSieveBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.AUTO_SIEVE_ENTITY, pos, state);
    }

    /** Where conduits and generators put their power. */
    public EnergyBuffer energy() {
        return energy;
    }

    /** What a stack is sifted as, or NONE if it cannot be. */
    static AutoSieveBlock.Work work(ItemStack stack) {
        if (stack.is(Items.GRAVEL)) return AutoSieveBlock.Work.GRAVEL;
        return stack.is(Items.DIRT) ? AutoSieveBlock.Work.DIRT : AutoSieveBlock.Work.NONE;
    }

    static void tick(Level level, BlockPos pos, BlockState state, AutoSieveBlockEntity sieve) {
        sieve.energy.setCapacity(MachineEnergy.scale(CAPACITY)); // Nexium's multiplier can change while the world runs
        sieve.store();
        sieve.ticks = NewDawn.ticks(TICKS, SkyStart.dawn((ServerLevel) level));
        ItemStack input = sieve.items.get(INPUT);
        AutoSieveBlock.Work kind = work(input);
        if (sieve.sifting != input.getItem()) { // another block starts from the beginning
            if (sieve.sifting != null) sieve.progress = 0;
            sieve.sifting = input.getItem();
        }
        boolean ready = kind != AutoSieveBlock.Work.NONE && !sieve.items.get(MESH).isEmpty() && sieve.room();
        if (ready && sieve.energy.use(MachineEnergy.scale(COST))) {
            sieve.idle = 0;
            if (++sieve.progress >= sieve.ticks) {
                sieve.progress = 0;
                input.shrink(1);
                sieve.sift(level, kind);
                TrophyProgress.sifted((ServerLevel) level);
            }
            sieve.setChanged();
        } else if (sieve.idle < IDLE_AFTER) {
            sieve.idle++;
        }
        AutoSieveBlock.Work shown = sieve.idle == 0 ? kind
                : sieve.idle < IDLE_AFTER ? state.getValue(AutoSieveBlock.WORK) : AutoSieveBlock.Work.NONE;
        MeshTier mesh = MeshTier.of(sieve.items.get(MESH));
        BlockState next = state.setValue(AutoSieveBlock.MESH, mesh != null).setValue(AutoSieveBlock.WORK, shown);
        if (mesh != null) next = next.setValue(AutoSieveBlock.TIER, mesh);
        if (next != state) level.setBlockAndUpdate(pos, next);
    }

    private void sift(Level level, AutoSieveBlock.Work kind) {
        List<SieveTable.Drop> table = kind == AutoSieveBlock.Work.GRAVEL ? SieveTable.GRAVEL : SieveTable.DIRT;
        MeshTier mesh = MeshTier.of(items.get(MESH));
        for (String id : SieveTable.roll(table, mesh == null ? 1.0 : mesh.strength, level.getRandom()::nextDouble)) {
            keep(BuiltInRegistries.ITEM.getValue(Identifier.parse(id)));
        }
        store();
    }

    /** Adds a find to what is waiting for room: onto its own kind, or into an empty place. */
    private void keep(Item item) {
        for (ItemStack waiting : found) {
            if (waiting.is(item)) {
                waiting.grow(1);
                return;
            }
        }
        for (int i = 0; i < found.size(); i++) {
            if (found.get(i).isEmpty()) {
                found.set(i, new ItemStack(item));
                return;
            }
        }
    }

    /**
     * Whether to sift another block. A block can hold more kinds than there are output slots, so a kind with no slot of its own
     * waits beside them while every stack still has room; once one is full, anything waiting stops the sieve.
     */
    private boolean room() {
        if (found.stream().allMatch(ItemStack::isEmpty)) return true;
        for (int slot = FIRST_OUTPUT; slot < SIZE; slot++) {
            ItemStack there = items.get(slot);
            if (!there.isEmpty() && there.getCount() >= there.getMaxStackSize()) return false;
        }
        return found.stream().allMatch(waiting -> waiting.isEmpty() || waiting.getCount() < waiting.getMaxStackSize());
    }

    /** Moves finds into the output: onto stacks of their own kind first, then into empty slots. */
    private void store() {
        for (ItemStack stack : found) {
            for (int slot = FIRST_OUTPUT; slot < SIZE && !stack.isEmpty(); slot++) {
                ItemStack there = items.get(slot);
                if (!ItemStack.isSameItemSameComponents(there, stack)) continue;
                int moved = Math.min(stack.getCount(), there.getMaxStackSize() - there.getCount());
                if (moved <= 0) continue;
                there.grow(moved);
                stack.shrink(moved);
                setChanged();
            }
            for (int slot = FIRST_OUTPUT; slot < SIZE && !stack.isEmpty(); slot++) {
                if (!items.get(slot).isEmpty()) continue;
                items.set(slot, stack.split(stack.getCount()));
                setChanged();
            }
        }
    }

    // ---- as a container

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == INPUT) return work(stack) != AutoSieveBlock.Work.NONE;
        return slot == MESH && MeshTier.of(stack) != null && items.get(MESH).isEmpty();
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return MeshTier.of(stack) != null ? 1 : super.getMaxStackSize(stack); // one mesh is all it takes
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot >= FIRST_OUTPUT;
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.starseed_skies.auto_sieve");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new AutoSieveMenu(id, inventory, this, data);
    }

    /** The slots spill by themselves when the block goes; what was still waiting for room has to be added. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null) Containers.dropContents(level, pos, found);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        ContainerHelper.saveAllItems(output.child("Found"), found);
        output.putInt("Progress", progress);
        output.putLong("Energy", energy.stored());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        found.clear();
        ContainerHelper.loadAllItems(input.childOrEmpty("Found"), found);
        progress = input.getIntOr("Progress", 0);
        energy.set(input.getLongOr("Energy", 0));
    }
}
