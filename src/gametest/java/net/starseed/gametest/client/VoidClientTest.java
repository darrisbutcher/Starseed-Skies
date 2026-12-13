package net.starseed.gametest.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.serialization.Lifecycle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.starseed.ModContent;
import net.starseed.StarseedSkies;
import net.starseed.client.ChartScreen;
import net.starseed.client.FortressHint;
import net.starseed.client.StarseedSkiesClient;
import net.starseed.island.SkyStart;
import net.starseed.quest.Chart;
import net.starseed.quest.ChartItems;
import net.starseed.quest.ChartNetwork;
import net.starseed.quest.FortressFinder;
import net.starseed.quest.FortressWay;
import net.starseed.quest.QuestProgress;
import net.starseed.world.NetherRocks;
import net.starseed.world.VoidNetherGenerator;

/**
 * Chapter IV in a real Starseed world: its map, a portal frame picked up again, and a walk through a portal into the void Nether, where
 * the arrival island, the rocks, a fortress and a bastion have to be.
 */
public class VoidClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        ctx.getInput().resizeWindow(1280, 720);
        try (TestSingleplayerContext world = ctx.worldBuilder().adjustSettings(creator -> {
            creator.getNormalPresetList().stream()
                    .filter(entry -> entry.preset().unwrapKey().map(key -> key.identifier().equals(StarseedSkies.id("starseed"))).orElse(false))
                    .findFirst()
                    .ifPresentOrElse(creator::setWorldType, () -> {
                        throw new AssertionError("Starseed Skies is not in the world type list");
                    });
            creator.setGenerateStructures(true); // test worlds leave them out, and a player's world has them
        }).create()) {
            ctx.waitTicks(40);
            world.getServer().runOnServer(server -> {
                if (!(server.getLevel(Level.NETHER).getChunkSource().getGenerator() instanceof VoidNetherGenerator)) {
                    throw new AssertionError("this world's Nether is not the void one");
                }
                // Anything but stable and the game warns before every load of the world
                Lifecycle lifecycle = server.getWorldData().worldGenSettingsLifecycle();
                if (lifecycle != Lifecycle.stable()) throw new AssertionError("the world counts as " + lifecycle);
            });
            world.getServer().runCommand("gamerule send_command_feedback false");
            world.getServer().runCommand("gamemode survival @a");
            world.getServer().runCommand("time set noon");
            ctx.waitTicks(10);
            chart(ctx, world);
            frame(ctx, world);
            trees(ctx, world);
            nether(ctx, world);
        }
    }

    private static void chart(ClientGameTestContext ctx, TestSingleplayerContext world) {
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            for (Chart.Chapter chapter : Chart.CHAPTERS.subList(0, 3)) {
                if (chapter.id().equals("current")) QuestProgress.claim(player, "embergate");
                for (Chart.Quest quest : chapter.quests()) {
                    light(player, quest.id(), !quest.id().equals("embergate") && !quest.id().equals("currentgate"));
                }
            }
            player.getInventory().clearContent();
        });
        ctx.getInput().pressKey(StarseedSkiesClient.STAR_CHART);
        ctx.waitForScreen(ChartScreen.class);
        ctx.waitTicks(10);

        clickChapter(ctx, "current"); // the screen opens on whichever chapter was last looked at
        ctx.waitTicks(10);
        click(ctx, "currentgate");
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.isClaimed("currentgate"));
        ctx.waitTicks(10);
        world.getServer().runOnServer(server -> {
            int held = server.getPlayerList().getPlayers().get(0).getInventory().countItem(ModContent.VOID_RELIC);
            if (held != 1) throw new AssertionError("holding " + held + " void relics");
        });
        clickChapter(ctx, "void");
        ctx.waitTicks(10);
        ctx.takeScreenshot("void_fresh");
        click(ctx, "voidrelic");
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.isLit("voidrelic"));
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            QuestProgress.claim(player, "voidrelic");
            for (String id : new String[] {"portal", "rocks", "terminal"}) light(player, id, !id.equals("rocks"));
            player.getInventory().clearContent();
            ChartNetwork.send(player, false, "");
        });
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.isLit("terminal"));
        hover(ctx, "diamondbloom");
        ctx.waitTicks(5);
        ctx.takeScreenshot("void_chart");
        ctx.getInput().resizeWindow(854, 480);
        ctx.waitTicks(20);
        hover(ctx, "frames");
        ctx.waitTicks(5);
        ctx.takeScreenshot("void_small_window");
        ctx.getInput().resizeWindow(1280, 720);
        ctx.waitTicks(20);
        // Out of the Nether the star only says where to look. Pinned here, for the arrow once through the portal
        hover(ctx, "blaze");
        ctx.waitTicks(5);
        ctx.takeScreenshot("fortress_overworld");
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
        ctx.waitTicks(5);
        if (!ctx.computeOnClient(client -> ChartScreen.fortressPinned())) throw new AssertionError("Fortress Fire did not pin");
        ctx.setScreen(() -> null);
    }

    /** Sneaking with an empty hand picks a portal frame up again. */
    private static void frame(ClientGameTestContext ctx, TestSingleplayerContext world) {
        BlockPos at = SkyStart.CENTRE.offset(0, 1, -1);
        world.getServer().runOnServer(server -> {
            server.overworld().setBlockAndUpdate(at, Blocks.END_PORTAL_FRAME.defaultBlockState());
            server.getPlayerList().getPlayers().get(0).getInventory().clearContent();
        });
        world.getServer().runCommand("tp @a 0.5 65 2.2 180 22"); // north and down, onto the frame's near side
        ctx.waitTicks(20);
        ctx.takeScreenshot("portal_frame");
        ctx.getInput().holdKey(options -> options.keyShift);
        ctx.waitTicks(10);
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
        ctx.waitTicks(10);
        ctx.getInput().releaseKey(options -> options.keyShift);
        world.getServer().runOnServer(server -> {
            if (!server.overworld().getBlockState(at).isAir()) throw new AssertionError("the frame is still there");
            int held = server.getPlayerList().getPlayers().get(0).getInventory().countItem(Items.END_PORTAL_FRAME);
            if (held != 1) throw new AssertionError("holding " + held + " frames");
        });
    }

    /** Both gem trees and their seeds on a lawn, then the new things in the inventory. */
    private static void trees(ClientGameTestContext ctx, TestSingleplayerContext world) {
        for (String command : new String[] {"gamemode spectator @a", "fill 8 64 -5 24 64 5 grass_block",
                "place feature starseed_skies:diamondbloom 11 65 -1", "place feature starseed_skies:emeraldbloom 20 65 -1",
                "setblock 14 65 3 starseed_skies:diamond_sapling", "setblock 17 65 3 starseed_skies:emerald_sapling",
                "tp @a 16 70 14 facing 16 66 0"}) {
            world.getServer().runCommand(command);
        }
        ctx.waitTicks(100);
        ctx.takeScreenshot("gem_trees");
        world.getServer().runCommand("gamemode survival @a");
        world.getServer().runCommand("tp @a 16 65 4 180 0");
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            player.getInventory().clearContent();
            Item[] items = {ModContent.DIAMOND_SAPLING.asItem(), ModContent.EMERALD_SAPLING.asItem(), ModContent.DIAMOND_LEAVES.asItem(),
                    ModContent.EMERALD_LEAVES.asItem(), ModContent.VOID_RELIC, ModContent.NOVA_RELIC, Items.END_PORTAL_FRAME};
            for (int slot = 0; slot < items.length; slot++) player.getInventory().setItem(slot, new ItemStack(items[slot]));
        });
        ctx.waitTicks(20);
        ctx.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
        ctx.waitTicks(20);
        ctx.takeScreenshot("void_inventory");
        ctx.setScreen(() -> null);
    }

    /** Walks a survival player through a portal beside the starting island, then looks around what is on the other side. */
    private static void nether(ClientGameTestContext ctx, TestSingleplayerContext world) {
        for (String command : new String[] {"fill 6 64 4 9 68 4 obsidian", "fill 7 65 4 8 67 4 nether_portal[axis=x]",
                "tp @a 7.8 65 4.5 180 0"}) {
            world.getServer().runCommand(command);
        }
        ctx.waitFor(client -> client.level != null && client.level.dimension() == Level.NETHER, 600);
        ctx.waitTicks(100);
        ctx.takeScreenshot("nether_arrival");
        world.getServer().runOnServer(server -> {
            ServerLevel nether = server.getLevel(Level.NETHER);
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            if (!nether.getBlockState(new BlockPos(0, NetherRocks.HOME_TOP, 0)).is(Blocks.NETHERRACK)) {
                throw new AssertionError("no arrival island: " + nether.getBlockState(new BlockPos(0, NetherRocks.HOME_TOP, 0)));
            }
            BlockPos feet = player.blockPosition();
            if (Math.hypot(feet.getX(), feet.getZ()) > NetherRocks.HOME_RADIUS || Math.abs(feet.getY() - NetherRocks.HOME_TOP - 1) > 3) {
                throw new AssertionError("arrived at " + feet + ", not on the island");
            }
            if (player.getHealth() < player.getMaxHealth()) throw new AssertionError("hurt on arriving: " + player.getHealth());
        });
        fortressWay(ctx, world);
        world.getServer().runCommand("gamemode spectator @a");
        world.getServer().runCommand("execute in minecraft:the_nether run tp @a 16 76 18 facing -2 63 -2");
        ctx.waitTicks(100);
        ctx.takeScreenshot("nether_island");
        rocks(ctx, world);
        find(ctx, world, "fortress", 96);
        find(ctx, world, "bastion_remnant", 72);
    }

    /** The pinned star's arrow: it points at the fortress the server finds, in the corner of the screen and in the chart. */
    private static void fortressWay(ClientGameTestContext ctx, TestSingleplayerContext world) {
        ctx.waitFor(client -> FortressHint.way(1) != null, 200);
        // The distance, and the yaw that faces the fortress, worked out from where the server has the player
        double[] truth = world.getServer().computeOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            BlockPos found = FortressFinder.nearest(server.getLevel(Level.NETHER), player.blockPosition());
            double dx = found.getX() + 0.5 - player.getX(), dz = found.getZ() + 0.5 - player.getZ();
            return new double[] {FortressWay.blocks(dx, dz), Math.toDegrees(Math.atan2(-dx, dz))};
        });
        FortressHint.Way way = ctx.computeOnClient(client -> FortressHint.way(1));
        if (!way.found() || Math.abs(way.blocks() - truth[0]) > 1) {
            throw new AssertionError("the arrow says " + way + " but the fortress is " + truth[0] + " blocks off");
        }
        face(ctx, world, truth[1], 0);
        ctx.takeScreenshot("fortress_ahead");
        face(ctx, world, truth[1] - 90, 90); // turned a quarter left, the fortress is on the right
        ctx.takeScreenshot("fortress_right");

        ctx.getInput().pressKey(InputConstants.KEY_F1);
        ctx.waitTicks(5);
        ctx.takeScreenshot("fortress_interface_hidden");
        ctx.getInput().pressKey(InputConstants.KEY_F1);
        ctx.waitTicks(5);

        ctx.getInput().pressKey(StarseedSkiesClient.STAR_CHART);
        ctx.waitForScreen(ChartScreen.class);
        ctx.waitTicks(10);
        hover(ctx, "blaze");
        ctx.waitTicks(5);
        ctx.takeScreenshot("fortress_chart");
        hover(ctx, "skulls");
        ctx.waitTicks(5);
        ctx.takeScreenshot("fortress_skulls");
        ctx.getInput().resizeWindow(854, 480);
        ctx.waitTicks(20);
        ctx.getInput().setCursorPos(1, 1); // nothing under the mouse, so the pinned star is shown
        ctx.waitTicks(5);
        ctx.takeScreenshot("fortress_small_window");
        ctx.getInput().resizeWindow(1280, 720);
        ctx.waitTicks(20);
        hover(ctx, "blaze");
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
        ctx.waitTicks(5);
        if (ctx.computeOnClient(client -> ChartScreen.fortressPinned())) throw new AssertionError("Fortress Fire stayed pinned");
        ctx.setScreen(() -> null);
    }

    /** Turns the player to a yaw and waits for the arrow to read as it should from there. */
    private static void face(ClientGameTestContext ctx, TestSingleplayerContext world, double yaw, float turn) {
        world.getServer().runCommand("execute as @a at @s run tp @s ~ ~ ~ " + (float) yaw + " 0");
        ctx.waitFor(client -> Math.abs(FortressHint.way(1).turn() - turn) < 3, 100);
        ctx.waitTicks(20);
    }

    /** The nearest rock is where the seed puts it, and is in the picture. */
    private static void rocks(ClientGameTestContext ctx, TestSingleplayerContext world) {
        NetherRocks.Rock rock = world.getServer().computeOnServer(server -> {
            long seed = server.getLevel(Level.NETHER).getSeed();
            for (int ring = 1; ring < 8; ring++) {
                for (int x = -ring; x < ring; x++) {
                    for (int z = -ring; z < ring; z++) {
                        NetherRocks.Rock found = NetherRocks.rock(seed, x, z);
                        if (found != null) return found;
                    }
                }
            }
            throw new AssertionError("no rock near the island");
        });
        world.getServer().runCommand("execute in minecraft:the_nether run tp @a " + (rock.x() + 9) + " " + (rock.y() + 7) + " "
                + (rock.z() + 11) + " facing " + rock.x() + " " + (rock.y() - 2) + " " + rock.z());
        ctx.waitTicks(100);
        world.getServer().runOnServer(server -> {
            BlockPos middle = new BlockPos(rock.x(), rock.y() - 1, rock.z());
            if (server.getLevel(Level.NETHER).getBlockState(middle).isAir()) throw new AssertionError("no " + rock + " at " + middle);
        });
        ctx.takeScreenshot("nether_rock");
    }

    /** A structure of the Nether still generates, floating: finds the nearest, goes there and photographs it. */
    private static void find(ClientGameTestContext ctx, TestSingleplayerContext world, String name, int height) {
        BlockPos found = world.getServer().computeOnServer(server -> {
            ServerLevel nether = server.getLevel(Level.NETHER);
            var structure = nether.registryAccess().lookupOrThrow(Registries.STRUCTURE)
                    .getOrThrow(ResourceKey.create(Registries.STRUCTURE, Identifier.withDefaultNamespace(name)));
            var nearest = nether.getChunkSource().getGenerator()
                    .findNearestMapStructure(nether, HolderSet.direct(structure), new BlockPos(0, 64, 0), 100, false);
            if (nearest == null) throw new AssertionError("no " + name + " anywhere near");
            return nearest.getFirst();
        });
        StarseedSkies.LOGGER.info("Nearest {} of the void Nether: {} blocks from the arrival island", name,
                (int) Math.hypot(found.getX(), found.getZ()));
        world.getServer().runCommand("execute in minecraft:the_nether run tp @a " + (found.getX() + 36) + " " + height + " "
                + (found.getZ() + 40) + " facing " + found.getX() + " " + (height - 36) + " " + found.getZ());
        ctx.waitTicks(200);
        ctx.takeScreenshot("nether_" + name);
    }

    /** Hands a star exactly what it asks for, unless it takes a relic, which the player has to have. */
    private static void light(ServerPlayer player, String id, boolean claim) {
        Chart.Quest quest = Chart.find(id);
        if (quest.needs() != null && !quest.needs().endsWith("_relic")) {
            player.getInventory().clearContent();
            Item item = BuiltInRegistries.ITEM.stream().filter(each -> ChartItems.matches(new ItemStack(each), quest.needs()))
                    .findFirst().orElseThrow();
            for (int left = quest.count(); left > 0; left -= item.getDefaultMaxStackSize()) {
                player.getInventory().add(new ItemStack(item, Math.min(left, item.getDefaultMaxStackSize())));
            }
        }
        QuestProgress.Result result = QuestProgress.handIn(player, id);
        if (result != QuestProgress.Result.DONE) throw new AssertionError(id + ": " + result);
        if (claim) QuestProgress.claim(player, id);
    }

    private static void hover(ClientGameTestContext ctx, String star) {
        int[] at = ctx.computeOnClient(client -> ((ChartScreen) client.gui.screen()).starInWindow(star));
        ctx.getInput().setCursorPos(at[0], at[1]);
    }

    private static void click(ClientGameTestContext ctx, String star) {
        hover(ctx, star);
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
    }

    private static void clickChapter(ClientGameTestContext ctx, String chapter) {
        int[] at = ctx.computeOnClient(client -> ((ChartScreen) client.gui.screen()).chapterInWindow(chapter));
        ctx.getInput().setCursorPos(at[0], at[1]);
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
    }
}
