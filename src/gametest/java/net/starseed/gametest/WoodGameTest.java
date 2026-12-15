package net.starseed.gametest;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.starseed.ModContent;
import net.starseed.resource.HammerEvents;

/** Starwood's own wood set, and hammers on Nexium's compressed blocks. */
public class WoodGameTest {
    /** Every piece a player holds, by the item's name. */
    private static final List<String> PIECES = List.of("stripped_star_log", "star_wood", "stripped_star_wood", "star_planks",
            "star_stairs", "star_slab", "star_fence", "star_fence_gate", "star_door", "star_trapdoor", "star_pressure_plate",
            "star_button", "star_sign", "star_hanging_sign", "star_shelf", "star_boat", "star_chest_boat");

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.getValue(Identifier.parse(id.contains(":") ? id : "starseed_skies:" + id));
    }

    /** What a crafting grid three wide makes of these names, a dash being an empty square, or nothing. */
    private static ItemStack crafted(GameTestHelper h, int width, String... grid) {
        List<ItemStack> stacks = new ArrayList<>();
        for (String name : grid) stacks.add(name.equals("-") ? ItemStack.EMPTY : new ItemStack(item(name)));
        CraftingInput input = CraftingInput.of(width, grid.length / width, stacks);
        return h.getLevel().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, h.getLevel())
                .map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
    }

    @GameTest
    public void everyPieceIsThereAndBurns(GameTestHelper h) {
        for (String name : PIECES) {
            ItemStack stack = new ItemStack(item(name));
            h.assertTrue(!stack.isEmpty(), name + " is an item");
            h.assertTrue(stack.has(DataComponents.COOKING_FUEL), name + " fuels a furnace");
        }
        h.assertTrue(new ItemStack(ModContent.STAR_LOG).has(DataComponents.COOKING_FUEL), "so does the log");
        for (String recipe : List.of("star_planks", "star_wood", "stripped_star_wood", "star_stairs", "star_slab", "star_fence",
                "star_fence_gate", "star_door", "star_trapdoor", "star_pressure_plate", "star_button", "star_sign", "star_hanging_sign",
                "star_shelf", "star_boat", "star_chest_boat", "oak_drawer_1x1_from_starwood", "oak_drawer_1x2_from_starwood",
                "oak_drawer_2x2_from_starwood", "star_planks_from_slabs", "star_planks_from_stairs")) {
            h.assertTrue(h.getLevel().getServer().getRecipeManager()
                    .byKey(ResourceKey.create(Registries.RECIPE, Identifier.parse("starseed_skies:" + recipe))).isPresent(),
                    "recipe " + recipe);
        }
        h.succeed();
    }

    @GameTest
    public void starwoodMakesItsOwnPlanksAndStillStandsInForOak(GameTestHelper h) {
        ItemStack planks = crafted(h, 1, "star_log");
        h.assertTrue(planks.is(item("star_planks")) && planks.getCount() == 4, "a log makes Starwood planks, got " + planks);
        h.assertTrue(crafted(h, 1, "stripped_star_wood").is(item("star_planks")), "so does stripped wood");
        h.assertTrue(crafted(h, 1, "supernova_log").is(Items.OAK_PLANKS), "Supernova logs are still oak");
        h.assertTrue(crafted(h, 2, "star_planks", "star_planks", "star_planks", "star_planks").is(Items.CRAFTING_TABLE), "a table");
        h.assertTrue(crafted(h, 1, "star_planks", "star_planks").is(Items.STICK), "sticks");
        ItemStack drawer = crafted(h, 3, "star_planks", "star_slab", "star_planks", "star_slab", "-", "star_slab",
                "star_planks", "star_slab", "star_planks");
        h.assertTrue(drawer.is(item("nexium:oak_drawer_1x1")), "Nexium's drawer, got " + drawer);
        ItemStack stairs = crafted(h, 3, "star_planks", "-", "-", "star_planks", "star_planks", "-", "star_planks", "star_planks",
                "star_planks");
        h.assertTrue(stairs.is(item("star_stairs")) && stairs.getCount() == 4, "four stairs, got " + stairs);
        h.succeed();
    }

    @GameTest
    public void eachPieceDropsItself(GameTestHelper h) {
        BlockPos pos = h.absolutePos(new BlockPos(1, 1, 1));
        List<Block> blocks = List.of(ModContent.STRIPPED_STAR_LOG, ModContent.STAR_WOOD, ModContent.STRIPPED_STAR_WOOD,
                ModContent.STAR_PLANKS, ModContent.STAR_STAIRS, ModContent.STAR_SLAB, ModContent.STAR_FENCE, ModContent.STAR_FENCE_GATE,
                ModContent.STAR_DOOR, ModContent.STAR_TRAPDOOR, ModContent.STAR_PRESSURE_PLATE, ModContent.STAR_BUTTON,
                ModContent.STAR_SIGN, ModContent.STAR_HANGING_SIGN, ModContent.STAR_SHELF);
        for (Block block : blocks) {
            List<ItemStack> drops = Block.getDrops(block.defaultBlockState(), h.getLevel(), pos, null);
            h.assertTrue(drops.size() == 1 && drops.getFirst().is(block.asItem()) && drops.getFirst().getCount() == 1,
                    block + " drops " + drops);
        }
        h.assertTrue(Block.getDrops(ModContent.STAR_WALL_SIGN.defaultBlockState(), h.getLevel(), pos, null).getFirst()
                .is(ModContent.STAR_SIGN_ITEM), "a sign off a wall");
        h.assertTrue(Block.getDrops(ModContent.STAR_WALL_HANGING_SIGN.defaultBlockState(), h.getLevel(), pos, null).getFirst()
                .is(ModContent.STAR_HANGING_SIGN_ITEM), "a hanging sign off a wall");
        BlockState two = ModContent.STAR_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE);
        h.assertTrue(Block.getDrops(two, h.getLevel(), pos, null).getFirst().getCount() == 2, "a double slab is two");
        BlockState top = ModContent.STAR_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER);
        h.assertTrue(Block.getDrops(top, h.getLevel(), pos, null).isEmpty(), "a door drops once, from its foot");
        h.succeed();
    }

    /** A sign or a shelf the game has not been told of would fail as soon as it was placed. */
    @GameTest
    public void signsAndShelvesHoldWhatTheyShould(GameTestHelper h) {
        List<Block> holders = List.of(ModContent.STAR_SIGN, ModContent.STAR_WALL_SIGN, ModContent.STAR_HANGING_SIGN,
                ModContent.STAR_WALL_HANGING_SIGN, ModContent.STAR_SHELF);
        for (int i = 0; i < holders.size(); i++) {
            BlockPos pos = new BlockPos(1 + i, 2, 1);
            h.setBlock(pos, holders.get(i));
            h.assertTrue(h.getLevel().getBlockEntity(h.absolutePos(pos)) != null, holders.get(i) + " has its block entity");
        }
        h.succeed();
    }

    @GameTest
    public void anAxeStripsStarwood(GameTestHelper h) {
        BlockPos log = new BlockPos(1, 1, 1), wood = new BlockPos(3, 1, 1);
        h.setBlock(log, ModContent.STAR_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        h.setBlock(wood, ModContent.STAR_WOOD);
        ServerPlayer player = SkiesGameTest.survivalPlayer(h);
        ItemStack axe = new ItemStack(Items.IRON_AXE);
        player.setItemInHand(InteractionHand.MAIN_HAND, axe);
        for (BlockPos pos : List.of(log, wood)) {
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(h.absolutePos(pos)), Direction.UP, h.absolutePos(pos), false);
            axe.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        }
        h.assertTrue(h.getBlockState(log).is(ModContent.STRIPPED_STAR_LOG), "stripped log, got " + h.getBlockState(log));
        h.assertTrue(h.getBlockState(log).getValue(RotatedPillarBlock.AXIS) == Direction.Axis.X, "lying as it lay");
        h.assertTrue(h.getBlockState(wood).is(ModContent.STRIPPED_STAR_WOOD), "stripped wood, got " + h.getBlockState(wood));
        player.discard();
        h.succeed();
    }

    @GameTest
    public void aHammerCrushesCompressedBlocks(GameTestHelper h) {
        for (String press : List.of("compressed_", "double_compressed_", "triple_compressed_")) {
            String[][] steps = {{"stone", "cobblestone"}, {"cobblestone", "gravel"}, {"gravel", "sand"}, {"sand", "clay"},
                    {"soul_sand", "soul_soil"}};
            for (String[] step : steps) {
                Block from = BuiltInRegistries.BLOCK.getValue(Identifier.parse("nexium:" + press + step[0]));
                Block to = BuiltInRegistries.BLOCK.getValue(Identifier.parse("nexium:" + press + step[1]));
                h.assertTrue(from != Blocks.AIR && to != Blocks.AIR, "Nexium has " + press + step[0] + " and " + press + step[1]);
                h.assertTrue(HammerEvents.crushed(from) == to, press + step[0] + " into " + press + step[1]);
            }
        }
        BlockPos pos = new BlockPos(1, 1, 1);
        h.setBlock(pos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("nexium:compressed_cobblestone")));
        ServerPlayer player = SkiesGameTest.survivalPlayer(h);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModContent.WOODEN_HAMMER));
        player.gameMode.destroyBlock(h.absolutePos(pos));
        List<ItemEntity> items = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(pos)).inflate(1.5));
        h.assertTrue(items.size() == 1 && items.getFirst().getItem().is(item("nexium:compressed_gravel")), "got " + items);
        h.assertTrue(player.getMainHandItem().getDamageValue() == 1, "hammer wore by one");
        player.discard();
        h.succeed();
    }
}
