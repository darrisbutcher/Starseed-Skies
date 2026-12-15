package net.starseed.gametest.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.ShelfBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.ShelfBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.starseed.ModContent;
import net.starseed.StarseedSkies;
import net.starseed.client.SieveBar;
import net.starseed.resource.SieveBlock;

/** Starwood's wood set and the sieve's progress, seen in a real Starseed world. */
public class WoodClientTest implements FabricClientGameTest {
    private static final BlockPos LAWN = new BlockPos(30, 65, 0);

    @Override
    public void runTest(ClientGameTestContext ctx) {
        ctx.getInput().resizeWindow(1280, 720);
        try (TestSingleplayerContext world = ctx.worldBuilder().adjustSettings(creator -> creator.getNormalPresetList().stream()
                .filter(entry -> entry.preset().unwrapKey().map(key -> key.identifier().equals(StarseedSkies.id("starseed"))).orElse(false))
                .findFirst()
                .ifPresentOrElse(creator::setWorldType, () -> {
                    throw new AssertionError("Starseed Skies is not in the world type list");
                })).create()) {
            ctx.waitTicks(40);
            ctx.takeScreenshot("wood_first_join"); // the line that says how to open the chart
            world.getServer().runCommand("gamerule send_command_feedback false");
            world.getServer().runCommand("gamemode survival @a");
            world.getServer().runCommand("time set noon");
            world.getServer().runCommand("fill 22 64 -7 38 64 9 smooth_stone");
            ctx.waitTicks(10);
            pieces(ctx, world);
            signs(ctx, world);
            sieves(ctx, world);
        }
    }

    private static void pieces(ClientGameTestContext ctx, TestSingleplayerContext world) {
        world.getServer().runOnServer(server -> {
            ServerLevel level = server.overworld();
            List<Block> back = List.of(ModContent.STAR_LOG, ModContent.STRIPPED_STAR_LOG, ModContent.STAR_WOOD,
                    ModContent.STRIPPED_STAR_WOOD, ModContent.STAR_PLANKS, ModContent.STAR_STAIRS, ModContent.STAR_SLAB);
            for (int i = 0; i < back.size(); i++) place(level, -6 + 2 * i, 0, -3, back.get(i).defaultBlockState());
            place(level, 8, 0, -3, ModContent.STAR_FENCE.defaultBlockState().setValue(FenceBlock.EAST, true));
            place(level, 9, 0, -3, ModContent.STAR_FENCE.defaultBlockState().setValue(FenceBlock.WEST, true));

            BlockState door = ModContent.STAR_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
            place(level, -6, 0, 0, door);
            place(level, -6, 1, 0, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
            place(level, -4, 0, 0, ModContent.STAR_TRAPDOOR.defaultBlockState());
            place(level, -3, 0, 1, ModContent.STAR_PRESSURE_PLATE.defaultBlockState());
            place(level, -2, 0, 0, ModContent.STAR_BUTTON.defaultBlockState());
            place(level, -1, 0, 0, ModContent.STAR_FENCE_GATE.defaultBlockState());
            place(level, 1, 0, 0, ModContent.STAR_SHELF.defaultBlockState().setValue(ShelfBlock.FACING, Direction.SOUTH));
            ShelfBlockEntity shelf = (ShelfBlockEntity) level.getBlockEntity(LAWN.offset(1, 0, 0));
            shelf.setItem(0, new ItemStack(ModContent.STARDUST));
            shelf.setItem(1, new ItemStack(Items.APPLE));
            shelf.setItem(2, new ItemStack(ModContent.STAR_SAPLING));
            level.sendBlockUpdated(LAWN.offset(1, 0, 0), shelf.getBlockState(), shelf.getBlockState(), Block.UPDATE_ALL);
            place(level, 3, 0, 0, ModContent.STAR_SIGN.defaultBlockState());
            place(level, 5, 0, -1, ModContent.STAR_PLANKS.defaultBlockState());
            place(level, 5, 0, 0, ModContent.STAR_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, Direction.SOUTH));
            place(level, 7, 2, 0, ModContent.STAR_PLANKS.defaultBlockState());
            place(level, 7, 1, 0, ModContent.STAR_HANGING_SIGN.defaultBlockState());
            place(level, 10, 1, 0, ModContent.STAR_PLANKS.defaultBlockState());
            place(level, 9, 1, 0, ModContent.STAR_WALL_HANGING_SIGN.defaultBlockState()
                    .setValue(WallHangingSignBlock.FACING, Direction.SOUTH));
        });
        world.getServer().runCommand("summon starseed_skies:star_boat 28 65 3 {Rotation:[90f,0f]}");
        world.getServer().runCommand("summon starseed_skies:star_chest_boat 33 65 3 {Rotation:[90f,0f]}");
        world.getServer().runCommand("setblock 31 67 8 glass");
        world.getServer().runCommand("tp @a 31.5 68 8.5 180 24");
        ctx.waitTicks(60);
        ctx.takeScreenshot("wood_pieces");
        // closer to the left half and the right half
        world.getServer().runCommand("setblock 26 66 4 glass");
        world.getServer().runCommand("tp @a 26.5 67 4.5 180 22");
        ctx.waitTicks(30);
        ctx.takeScreenshot("wood_left");
        world.getServer().runCommand("setblock 36 66 4 glass");
        world.getServer().runCommand("tp @a 36.5 67 4.5 180 22");
        ctx.waitTicks(30);
        ctx.takeScreenshot("wood_right");
    }


    private static void signs(ClientGameTestContext ctx, TestSingleplayerContext world) {
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            player.getInventory().clearContent();
            for (var item : List.of(ModContent.STRIPPED_STAR_LOG.asItem(), ModContent.STAR_WOOD.asItem(),
                    ModContent.STRIPPED_STAR_WOOD.asItem(), ModContent.STAR_PLANKS.asItem(), ModContent.STAR_STAIRS.asItem(),
                    ModContent.STAR_SLAB.asItem(), ModContent.STAR_FENCE.asItem(), ModContent.STAR_FENCE_GATE.asItem(),
                    ModContent.STAR_DOOR_ITEM, ModContent.STAR_TRAPDOOR.asItem(), ModContent.STAR_PRESSURE_PLATE.asItem(),
                    ModContent.STAR_BUTTON.asItem(), ModContent.STAR_SIGN_ITEM, ModContent.STAR_HANGING_SIGN_ITEM,
                    ModContent.STAR_SHELF.asItem(), ModContent.STAR_BOAT, ModContent.STAR_CHEST_BOAT)) {
                player.getInventory().add(new ItemStack(item));
            }
        });
        ctx.waitTicks(20);
        ctx.setScreen(() -> new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
        ctx.waitTicks(10);
        ctx.takeScreenshot("wood_items");
        ctx.setScreen(() -> null);
        world.getServer().runCommand("clear @a");

        // Looking straight at a sign and right-clicking opens its editor, drawn from the sign's own picture
        for (String[] sign : new String[][] {{"star_sign", "33.5 65 1.9 180 32"}, {"star_hanging_sign", "37.5 65 2.2 180 0"}}) {
            world.getServer().runCommand("tp @a " + sign[1]);
            ctx.waitTicks(20);
            ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            ctx.waitFor(client -> client.gui.screen() instanceof AbstractSignEditScreen);
            ctx.getInput().typeChars("Starwood");
            ctx.waitTicks(10);
            ctx.takeScreenshot("wood_edit_" + sign[0]);
            ctx.setScreen(() -> null);
            ctx.waitTicks(10);
        }
    }

    private static void sieves(ClientGameTestContext ctx, TestSingleplayerContext world) {
        world.getServer().runCommand("fill 22 65 -7 38 68 9 air");
        world.getServer().runCommand("kill @e[type=!player]");
        world.getServer().runOnServer(server -> {
            ServerLevel level = server.overworld();
            int[] shown = {0, 2, 4, 6, 7};
            for (int i = 0; i < shown.length; i++) {
                place(level, -4 + 2 * i, 0, 0, ModContent.SIEVE.defaultBlockState().setValue(SieveBlock.MESH, true)
                        .setValue(SieveBlock.LOAD, SieveBlock.Load.GRAVEL).setValue(SieveBlock.PROGRESS, shown[i]));
            }
        });
        world.getServer().runCommand("setblock 30 66 4 glass");
        world.getServer().runCommand("tp @a 30.5 67 4.5 180 30");
        ctx.waitTicks(40);
        ctx.takeScreenshot("wood_sieves");

        // Close enough to click: the middle sieve, four eighths through
        world.getServer().runCommand("fill 30 66 4 30 66 4 air");
        world.getServer().runCommand("tp @a 30.5 65 2.2 180 32");
        ctx.waitTicks(30);
        ctx.waitFor(client -> SieveBar.lit(client) == 4);
        ctx.takeScreenshot("wood_sieve_bar");
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
        ctx.waitFor(client -> SieveBar.lit(client) == 5);
        ctx.takeScreenshot("wood_sieve_bar_next");
    }

    private static void place(ServerLevel level, int x, int y, int z, BlockState state) {
        level.setBlock(LAWN.offset(x, y, z), state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }
}
