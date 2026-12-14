package net.starseed.gametest;

import static net.starseed.machine.AutoSieveBlockEntity.COST;
import static net.starseed.machine.AutoSieveBlockEntity.FIRST_OUTPUT;
import static net.starseed.machine.AutoSieveBlockEntity.INPUT;
import static net.starseed.machine.AutoSieveBlockEntity.MESH;
import static net.starseed.machine.AutoSieveBlockEntity.SIZE;
import static net.starseed.machine.AutoSieveBlockEntity.TICKS;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.AABB;
import net.nexium.energy.MachineEnergy;
import net.nexium.energy.NexusEnergy;
import net.starseed.ModContent;
import net.starseed.machine.AutoSieveBlock;
import net.starseed.machine.AutoSieveBlockEntity;
import net.starseed.resource.MeshTier;
import net.starseed.resource.SieveBlock;
import net.starseed.resource.SieveTable;

public class AutoSieveGameTest {
    private static final BlockPos POS = new BlockPos(1, 2, 1);

    private static AutoSieveBlockEntity place(GameTestHelper h, BlockPos pos) {
        h.setBlock(pos, ModContent.AUTO_SIEVE);
        return h.getBlockEntity(pos, AutoSieveBlockEntity.class);
    }

    /** Through the lookup conduits and generators use. */
    private static void charge(GameTestHelper h, BlockPos pos) {
        NexusEnergy energy = NexusEnergy.SIDED.find(h.getLevel(), h.absolutePos(pos), Direction.NORTH);
        h.assertTrue(energy != null && energy.takesIn(), "power can be put in");
        energy.insert(energy.capacity(), false);
    }

    private static int finds(AutoSieveBlockEntity sieve) {
        int count = 0;
        for (int slot = FIRST_OUTPUT; slot < SIZE; slot++) count += sieve.getItem(slot).getCount();
        return count;
    }

    @GameTest(maxTicks = 600)
    public void anAutoSieveSiftsWithPowerAndItsMesh(GameTestHelper h) {
        AutoSieveBlockEntity sieve = place(h, POS);
        sieve.setItem(INPUT, new ItemStack(Items.GRAVEL, 10));
        sieve.setItem(MESH, new ItemStack(ModContent.STRING_MESH));
        charge(h, POS);
        long full = sieve.energy().stored();
        h.runAfterDelay(TICKS / 2, () -> {
            h.assertBlockProperty(POS, AutoSieveBlock.MESH, true);
            h.assertBlockProperty(POS, AutoSieveBlock.WORK, AutoSieveBlock.Work.GRAVEL);
            h.assertTrue(sieve.getItem(INPUT).getCount() == 10, "not done yet");
        });
        h.runAfterDelay(TICKS + 5, () -> h.assertTrue(sieve.getItem(INPUT).getCount() == 9, "one block in"));
        h.runAfterDelay(10 * TICKS + 30, () -> {
            h.assertTrue(sieve.getItem(INPUT).isEmpty(), "all sifted: " + sieve.getItem(INPUT));
            long used = full - sieve.energy().stored();
            h.assertTrue(used == MachineEnergy.scale(COST) * 10L * TICKS, "used " + used);
            // Ten gravel finding nothing at all would be a chance of about one in thirty thousand
            h.assertTrue(finds(sieve) > 0, "finds");
            var possible = SieveTable.GRAVEL.stream().map(SieveTable.Drop::item).collect(Collectors.toSet());
            for (int slot = FIRST_OUTPUT; slot < SIZE; slot++) {
                ItemStack stack = sieve.getItem(slot);
                h.assertTrue(stack.isEmpty() || possible.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()),
                        "gravel does not hold " + stack);
            }
            h.assertBlockProperty(POS, AutoSieveBlock.WORK, AutoSieveBlock.Work.NONE);
            h.succeed();
        });
    }

    @GameTest(maxTicks = 200)
    public void anAutoSieveSiftsEachMaterial(GameTestHelper h) {
        List<SieveBlock.Load> loads = Arrays.stream(SieveBlock.Load.values()).filter(load -> load != SieveBlock.Load.EMPTY).toList();
        List<BlockPos> spots = loads.stream()
                .map(load -> new BlockPos(1 + 2 * ((load.ordinal() - 1) % 3), 2, 1 + 2 * ((load.ordinal() - 1) / 3))).toList();
        for (int i = 0; i < loads.size(); i++) {
            AutoSieveBlockEntity sieve = place(h, spots.get(i));
            h.assertTrue(sieve.canPlaceItem(INPUT, new ItemStack(loads.get(i).item)), loads.get(i) + " can go in");
            sieve.setItem(INPUT, new ItemStack(loads.get(i).item, 2));
            sieve.setItem(MESH, new ItemStack(ModContent.DIAMOND_MESH));
            charge(h, spots.get(i));
        }
        h.runAfterDelay(TICKS / 2, () -> {
            for (int i = 0; i < loads.size(); i++) {
                h.assertBlockProperty(spots.get(i), AutoSieveBlock.WORK, AutoSieveBlock.Work.valueOf(loads.get(i).name()));
            }
        });
        h.runAfterDelay(2 * TICKS + 10, () -> {
            for (int i = 0; i < loads.size(); i++) {
                AutoSieveBlockEntity sieve = h.getBlockEntity(spots.get(i), AutoSieveBlockEntity.class);
                h.assertTrue(sieve.getItem(INPUT).isEmpty(), loads.get(i) + " sifted: " + sieve.getItem(INPUT));
                Set<String> possible = loads.get(i).drops.stream().map(SieveTable.Drop::item).collect(Collectors.toSet());
                for (int slot = FIRST_OUTPUT; slot < SIZE; slot++) {
                    ItemStack stack = sieve.getItem(slot);
                    h.assertTrue(stack.isEmpty() || possible.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()),
                            loads.get(i) + " does not hold " + stack);
                }
            }
            h.succeed();
        });
    }

    @GameTest(maxTicks = 200)
    public void anAutoSieveWaitsForPowerAndForAMesh(GameTestHelper h) {
        BlockPos dark = new BlockPos(1, 2, 1), bare = new BlockPos(4, 2, 1);
        AutoSieveBlockEntity unpowered = place(h, dark), meshless = place(h, bare);
        unpowered.setItem(INPUT, new ItemStack(Items.GRAVEL, 3));
        unpowered.setItem(MESH, new ItemStack(ModContent.STRING_MESH));
        meshless.setItem(INPUT, new ItemStack(Items.GRAVEL, 3));
        charge(h, bare);
        long full = meshless.energy().stored();
        h.runAfterDelay(100, () -> {
            h.assertTrue(unpowered.getItem(INPUT).getCount() == 3, "no power, no sifting");
            h.assertTrue(meshless.getItem(INPUT).getCount() == 3, "no mesh, no sifting");
            h.assertTrue(meshless.energy().stored() == full, "and no power spent");
            h.assertBlockProperty(dark, AutoSieveBlock.WORK, AutoSieveBlock.Work.NONE);
            h.assertBlockProperty(dark, AutoSieveBlock.MESH, true);
            h.assertBlockProperty(bare, AutoSieveBlock.MESH, false);
            h.succeed();
        });
    }

    @GameTest(maxTicks = 400)
    public void hoppersFeedAnAutoSieveAndTakeOnlyItsFinds(GameTestHelper h) {
        h.setBlock(POS.below(), Blocks.HOPPER);
        AutoSieveBlockEntity sieve = place(h, POS);
        h.setBlock(POS.above(), Blocks.HOPPER); // pointing down, into the sieve
        HopperBlockEntity above = h.getBlockEntity(POS.above(), HopperBlockEntity.class);
        above.setItem(0, new ItemStack(ModContent.STRING_MESH, 3));
        above.setItem(1, new ItemStack(Items.GRAVEL, 5));
        sieve.setItem(FIRST_OUTPUT, new ItemStack(Items.FLINT, 5));
        h.runAfterDelay(150, () -> {
            h.assertTrue(sieve.getItem(MESH).getCount() == 1, "one mesh: " + sieve.getItem(MESH));
            h.assertTrue(above.getItem(0).getCount() == 2, "the spare meshes stay: " + above.getItem(0));
            h.assertTrue(sieve.getItem(INPUT).getCount() == 5 && above.getItem(1).isEmpty(), "the gravel went in");
            HopperBlockEntity below = h.getBlockEntity(POS.below(), HopperBlockEntity.class);
            h.assertTrue(below.countItem(Items.FLINT) == 5, "the finds come out: " + below.countItem(Items.FLINT));
            h.assertTrue(below.countItem(Items.GRAVEL) == 0 && below.countItem(ModContent.STRING_MESH) == 0, "and nothing else");
            h.succeed();
        });
    }

    /** A diamond mesh goes in as a string one does, shows on the block, and doubles the odds: each dirt then has a pebble. */
    @GameTest(maxTicks = 500)
    public void anAutoSieveSiftsByWhicheverMeshItHas(GameTestHelper h) {
        AutoSieveBlockEntity sieve = place(h, POS);
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(h.getLevel(), h.absolutePos(POS), Direction.NORTH);
        try (Transaction transaction = Transaction.openOuter()) {
            long meshes = storage.insert(ItemVariant.of(ModContent.DIAMOND_MESH), 5, transaction);
            h.assertTrue(meshes == 1, meshes + " meshes went in");
            h.assertTrue(storage.insert(ItemVariant.of(ModContent.IRON_MESH), 1, transaction) == 0, "one mesh is all");
            transaction.commit();
        }
        sieve.setItem(INPUT, new ItemStack(Items.DIRT, 5));
        charge(h, POS);
        h.runAfterDelay(2, () -> {
            h.assertBlockProperty(POS, AutoSieveBlock.MESH, true);
            h.assertBlockProperty(POS, AutoSieveBlock.TIER, MeshTier.DIAMOND);
        });
        h.runAfterDelay(5 * TICKS + 30, () -> {
            h.assertTrue(sieve.getItem(INPUT).isEmpty(), "all sifted: " + sieve.getItem(INPUT));
            int pebbles = 0;
            for (int slot = FIRST_OUTPUT; slot < SIZE; slot++) {
                if (sieve.getItem(slot).is(ModContent.PEBBLE)) pebbles += sieve.getItem(slot).getCount();
            }
            h.assertTrue(pebbles == 5, "a pebble from each of five dirt: " + pebbles);
            h.succeed();
        });
    }

    /** Conduits go through Fabric's item storage, which has to hold to the same rules as hoppers. */
    @GameTest
    public void conduitsPutInOnlyWhatItSifts(GameTestHelper h) {
        AutoSieveBlockEntity sieve = place(h, POS);
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(h.getLevel(), h.absolutePos(POS), Direction.NORTH);
        try (Transaction transaction = Transaction.openOuter()) {
            long meshes = storage.insert(ItemVariant.of(ModContent.STRING_MESH), 5, transaction);
            h.assertTrue(meshes == 1, meshes + " meshes went in");
            h.assertTrue(storage.insert(ItemVariant.of(Items.DIRT), 10, transaction) == 10, "dirt goes in");
            h.assertTrue(storage.insert(ItemVariant.of(Items.STONE), 10, transaction) == 0, "stone does not");
            h.assertTrue(storage.extract(ItemVariant.of(Items.DIRT), 10, transaction) == 0, "and it keeps what it is sifting");
            transaction.commit();
        }
        h.assertTrue(sieve.getItem(INPUT).is(Items.DIRT) && sieve.getItem(MESH).getCount() == 1, "in their own slots");
        h.succeed();
    }

    @GameTest(maxTicks = 800)
    public void aFullAutoSieveWaitsAndThenTakesUpAgain(GameTestHelper h) {
        AutoSieveBlockEntity sieve = place(h, POS);
        sieve.setItem(INPUT, new ItemStack(Items.GRAVEL, 10));
        sieve.setItem(MESH, new ItemStack(ModContent.STRING_MESH));
        for (int slot = FIRST_OUTPUT; slot < SIZE; slot++) sieve.setItem(slot, new ItemStack(Items.STONE, 64));
        charge(h, POS);
        int[] left = {0};
        h.runAfterDelay(10 * TICKS + 30, () -> {
            left[0] = sieve.getItem(INPUT).getCount();
            h.assertBlockProperty(POS, AutoSieveBlock.WORK, AutoSieveBlock.Work.NONE);
            h.assertTrue(finds(sieve) == 64 * 9, "nothing fitted");
        });
        h.runAfterDelay(10 * TICKS + 60, () -> {
            h.assertTrue(sieve.getItem(INPUT).getCount() == left[0], "it waits rather than sift more");
            sieve.setItem(FIRST_OUTPUT, ItemStack.EMPTY);
        });
        h.runAfterDelay(10 * TICKS + 65, () -> {
            h.assertTrue(!sieve.getItem(FIRST_OUTPUT).isEmpty(), "what was waiting moved in");
            h.succeed();
        });
    }

    /** A block can turn up more kinds than there are output slots, so one with no slot of its own does not stop the work. */
    @GameTest(maxTicks = 800)
    public void aKindWithNoSlotDoesNotStopAnAutoSieveWithRoom(GameTestHelper h) {
        AutoSieveBlockEntity sieve = place(h, POS);
        sieve.setItem(INPUT, new ItemStack(Items.GRAVEL, 10));
        sieve.setItem(MESH, new ItemStack(ModContent.STRING_MESH));
        // Nine kinds that gravel never holds, one of each: no stack is full, but nothing sifted has a slot
        Item[] others = {Items.STONE, Items.ANDESITE, Items.DIORITE, Items.GRANITE, Items.TUFF, Items.BASALT, Items.CALCITE,
                Items.SMOOTH_STONE, Items.SANDSTONE};
        for (int i = 0; i < others.length; i++) sieve.setItem(FIRST_OUTPUT + i, new ItemStack(others[i]));
        charge(h, POS);
        h.runAfterDelay(10 * TICKS + 30, () -> {
            h.assertTrue(sieve.getItem(INPUT).isEmpty(), "sifted on: " + sieve.getItem(INPUT));
            h.assertTrue(finds(sieve) == others.length, "nothing fitted");
            sieve.setItem(FIRST_OUTPUT, ItemStack.EMPTY);
        });
        h.runAfterDelay(10 * TICKS + 35, () -> {
            h.assertTrue(!sieve.getItem(FIRST_OUTPUT).isEmpty(), "what was waiting moved in");
            h.succeed();
        });
    }

    @GameTest
    public void aBrokenAutoSieveDropsWhatItHeld(GameTestHelper h) {
        AutoSieveBlockEntity sieve = place(h, POS);
        sieve.setItem(INPUT, new ItemStack(Items.GRAVEL, 3));
        sieve.setItem(MESH, new ItemStack(ModContent.STRING_MESH));
        sieve.setItem(FIRST_OUTPUT, new ItemStack(Items.FLINT, 7));
        h.runAfterDelay(2, () -> {
            h.getLevel().destroyBlock(h.absolutePos(POS), true);
            List<ItemEntity> dropped = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(POS)).inflate(3));
            Object[][] expected = {{ModContent.AUTO_SIEVE.asItem(), 1}, {Items.GRAVEL, 3}, {ModContent.STRING_MESH, 1}, {Items.FLINT, 7}};
            for (Object[] one : expected) {
                int count = dropped.stream().filter(e -> e.getItem().is((Item) one[0])).mapToInt(e -> e.getItem().getCount()).sum();
                h.assertTrue(count == (int) one[1], count + " of " + one[0]);
            }
            h.succeed();
        });
    }

    @GameTest
    public void anAutoSieveRemembersWhatItHeld(GameTestHelper h) {
        AutoSieveBlockEntity sieve = place(h, POS);
        sieve.setItem(INPUT, new ItemStack(Items.GRAVEL, 5));
        sieve.setItem(MESH, new ItemStack(ModContent.STRING_MESH));
        sieve.setItem(FIRST_OUTPUT, new ItemStack(Items.FLINT, 3));
        sieve.energy().insert(5000, false);
        var registries = h.getLevel().registryAccess();
        BlockEntity loaded = BlockEntity.loadStatic(h.absolutePos(POS), h.getBlockState(POS),
                sieve.saveWithFullMetadata(registries), registries);
        h.assertTrue(loaded instanceof AutoSieveBlockEntity, "loads: " + loaded);
        AutoSieveBlockEntity copy = (AutoSieveBlockEntity) loaded;
        h.assertTrue(copy.getItem(INPUT).getCount() == 5 && copy.getItem(MESH).is(ModContent.STRING_MESH)
                && copy.getItem(FIRST_OUTPUT).getCount() == 3, "items");
        h.assertTrue(copy.energy().stored() == 5000, "power " + copy.energy().stored());
        h.succeed();
    }

    /** One of Nexium's first generators makes just what one Auto Sieve uses, with Nexium's settings as they come. */
    @GameTest(maxTicks = 300)
    public void aCombustionGeneratorRunsAnAutoSieve(GameTestHelper h) {
        BlockPos beside = POS.east();
        AutoSieveBlockEntity sieve = place(h, POS);
        h.setBlock(beside, BuiltInRegistries.BLOCK.getValue(Identifier.parse("nexium:combustion_generator")));
        ((Container) h.getBlockEntity(beside, BlockEntity.class)).setItem(0, new ItemStack(Items.COAL, 4));
        sieve.setItem(INPUT, new ItemStack(Items.GRAVEL, 2));
        sieve.setItem(MESH, new ItemStack(ModContent.STRING_MESH));
        h.runAfterDelay(2 * TICKS + 60, () -> {
            h.assertTrue(sieve.getItem(INPUT).isEmpty(), "both sifted on its power: " + sieve.getItem(INPUT));
            h.succeed();
        });
    }
}
