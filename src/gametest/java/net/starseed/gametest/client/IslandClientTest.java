package net.starseed.gametest.client;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.starseed.ModContent;
import net.starseed.StarseedSkies;
import net.starseed.island.SkyStart;
import net.starseed.resource.SieveBlock;

/** Creates a real Starseed Skies world, checks the player starts on the island and photographs it. */
public class IslandClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        try (TestSingleplayerContext world = ctx.worldBuilder().adjustSettings(creator -> creator.getNormalPresetList().stream()
                .filter(entry -> entry.preset().unwrapKey().map(key -> key.identifier().equals(StarseedSkies.id("starseed"))).orElse(false))
                .findFirst()
                .ifPresentOrElse(creator::setWorldType, () -> {
                    throw new AssertionError("Starseed Skies is not in the world type list");
                })).create()) {
            ctx.waitTicks(40);
            world.getServer().runOnServer(server -> {
                if (!server.overworld().getBlockState(SkyStart.CENTRE).is(Blocks.GRASS_BLOCK)) {
                    throw new AssertionError("no island at " + SkyStart.CENTRE);
                }
                BlockPos feet = server.getPlayerList().getPlayers().get(0).blockPosition();
                if (!feet.equals(SkyStart.CENTRE.above())) throw new AssertionError("player started at " + feet);
            });
            world.getServer().runCommand("time set noon");
            world.getServer().runCommand("gamemode spectator @a");
            world.getServer().runCommand("tp @a 8 70 10 facing 0 63 0");
            ctx.waitTicks(100);
            ctx.takeScreenshot("starting_island");

            // Both trees, both seeds and a log end, on a lawn beside the island
            for (String command : new String[] {"fill 8 64 -3 18 64 3 grass_block",
                    "place feature starseed_skies:starwood 10 65 -1", "place feature starseed_skies:stonebloom 16 65 -1",
                    "setblock 12 65 1 starseed_skies:star_sapling", "setblock 14 65 1 starseed_skies:stone_sapling",
                    "setblock 13 65 2 starseed_skies:star_log", "tp @a 13 70 10 facing 13 66 0"}) {
                world.getServer().runCommand(command);
            }
            ctx.waitTicks(100);
            ctx.takeScreenshot("trees");

            // Sieves up close: bare, meshed and holding gravel
            for (String command : new String[] {"fill 10 64 8 17 64 12 grass_block", "setblock 11 65 10 starseed_skies:sieve",
                    "setblock 13 65 10 starseed_skies:sieve[mesh=true]", "setblock 15 65 10 starseed_skies:sieve[mesh=true,load=gravel]",
                    "tp @a 13.5 65.4 13 facing 13.5 65.4 10.5"}) {
                world.getServer().runCommand(command);
            }
            ctx.waitTicks(60);
            ctx.takeScreenshot("sieves");

            // Chapter II's blocks: the metal trees, their seeds, a Dew Barrel empty and full, and a crucible at three stages
            for (String command : new String[] {"fill 21 64 -6 41 64 5 grass_block",
                    "place feature starseed_skies:ironbloom 24 65 -3", "place feature starseed_skies:copperbloom 31 65 -3",
                    "place feature starseed_skies:goldbloom 38 65 -3", "setblock 24 65 2 starseed_skies:iron_sapling",
                    "setblock 26 65 2 starseed_skies:copper_sapling", "setblock 28 65 2 starseed_skies:gold_sapling",
                    "setblock 30 65 2 starseed_skies:dew_barrel", "setblock 32 65 2 starseed_skies:dew_barrel[full=true]",
                    "setblock 34 65 2 starseed_skies:crucible", "setblock 36 65 2 starseed_skies:crucible[cobble=10]",
                    "setblock 38 65 2 torch", "setblock 38 66 2 starseed_skies:crucible[lava=true]",
                    "tp @a 31 70 13 facing 31 65.5 0"}) {
                world.getServer().runCommand(command);
            }
            ctx.waitTicks(100);
            ctx.takeScreenshot("ember_blocks");
            world.getServer().runCommand("tp @a 34 66.6 7 facing 34 65.3 2");
            ctx.waitTicks(40);
            ctx.takeScreenshot("ember_blocks_close");
            world.getServer().runCommand("tp @a 35 67.6 3.8 facing 35 66 2");
            ctx.waitTicks(40);
            ctx.takeScreenshot("ember_blocks_above");

            // The tools and mesh as they look held, in the hotbar and in the inventory, beside a meshed sieve
            world.getServer().runCommand("gamerule send_command_feedback false");
            world.getServer().runCommand("gamemode survival @a");
            world.getServer().runCommand("tp @a 0 65 2 facing 0 65 -1");
            world.getServer().runOnServer(server -> {
                server.overworld().setBlockAndUpdate(SkyStart.CENTRE.offset(0, 1, -1),
                        ModContent.SIEVE.defaultBlockState().setValue(SieveBlock.MESH, true));
                ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                Item[] items = {ModContent.WOODEN_HAMMER, ModContent.STONE_HAMMER, ModContent.WOODEN_CROOK,
                        ModContent.STONE_CROOK, ModContent.STRING_MESH,
                        ModContent.STARDUST, ModContent.PEBBLE, ModContent.STAR_SAPLING.asItem(), ModContent.STONE_SAPLING.asItem()};
                for (int slot = 0; slot < items.length; slot++) player.getInventory().setItem(slot, new ItemStack(items[slot]));
            });
            ctx.waitTicks(100);
            ctx.takeScreenshot("tools_in_hand");
            ctx.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
            ctx.waitTicks(20);
            ctx.takeScreenshot("tools_inventory");
            ctx.setScreen(() -> null);

            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                player.getInventory().clearContent();
                Item[] items = {ModContent.IRON_SAPLING.asItem(), ModContent.COPPER_SAPLING.asItem(), ModContent.GOLD_SAPLING.asItem(),
                        ModContent.IRON_LEAVES.asItem(), ModContent.COPPER_LEAVES.asItem(), ModContent.GOLD_LEAVES.asItem(),
                        ModContent.DEW_BARREL.asItem(), ModContent.CRUCIBLE.asItem(), ModContent.EMBER_RELIC};
                for (int slot = 0; slot < items.length; slot++) player.getInventory().setItem(slot, new ItemStack(items[slot]));
            });
            ctx.waitTicks(20);
            ctx.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
            ctx.waitTicks(20);
            ctx.takeScreenshot("ember_inventory");
            ctx.setScreen(() -> null);
        }
    }
}
