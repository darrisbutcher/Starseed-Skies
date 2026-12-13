package net.starseed.gametest.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.starseed.ModContent;
import net.starseed.StarseedSkies;
import net.starseed.client.AutoSieveScreen;
import net.starseed.client.ChartScreen;
import net.starseed.client.StarseedSkiesClient;
import net.starseed.dawn.NewDawn;
import net.starseed.island.Island;
import net.starseed.island.SkyStart;
import net.starseed.machine.AutoSieveBlockEntity;
import net.starseed.quest.Chart;
import net.starseed.quest.ChartItems;
import net.starseed.quest.ChartNetwork;
import net.starseed.quest.QuestProgress;
import net.starseed.resource.SieveBlock;

/**
 * Chapter V in a real Starseed world: its map, the great tree and the trophy, and the last star. Then a second new world, which has to
 * start with what the first one earned it.
 */
public class SupernovaClientTest implements FabricClientGameTest {
    private static final BlockPos SEED = new BlockPos(30, 65, 0);

    @Override
    public void runTest(ClientGameTestContext ctx) {
        ctx.getInput().resizeWindow(1280, 720);
        forget(); // left over from a run that stopped half way
        try {
            try (TestSingleplayerContext world = starseedWorld(ctx)) {
                chart(ctx, world);
                tree(ctx, world);
                newDawn(ctx, world);
            }
            try (TestSingleplayerContext world = starseedWorld(ctx)) {
                nextWorld(ctx, world);
            }
        } finally {
            forget(); // the other tests expect a first world
        }
    }

    private static void forget() {
        try {
            Files.deleteIfExists(SkyStart.dawnFile());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static TestSingleplayerContext starseedWorld(ClientGameTestContext ctx) {
        TestSingleplayerContext world = ctx.worldBuilder().adjustSettings(creator -> creator.getNormalPresetList().stream()
                .filter(entry -> entry.preset().unwrapKey().map(key -> key.identifier().equals(StarseedSkies.id("starseed"))).orElse(false))
                .findFirst()
                .ifPresentOrElse(creator::setWorldType, () -> {
                    throw new AssertionError("Starseed Skies is not in the world type list");
                })).create();
        ctx.waitTicks(40);
        world.getServer().runCommand("gamerule send_command_feedback false");
        world.getServer().runCommand("gamemode survival @a");
        world.getServer().runCommand("time set noon");
        ctx.waitTicks(10);
        return world;
    }

    /** Four chapters are walked first; then the last one's map, with a star clicked that takes and one that only looks. */
    private static void chart(ClientGameTestContext ctx, TestSingleplayerContext world) {
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            String gate = null;
            for (Chart.Chapter chapter : Chart.CHAPTERS.subList(0, 4)) {
                if (gate != null) QuestProgress.claim(player, gate); // its relic, kept until it is needed
                for (Chart.Quest quest : chapter.quests()) {
                    light(player, quest.id(), quest.relic() == null);
                    if (quest.relic() != null) gate = quest.id();
                }
            }
            player.getInventory().clearContent();
            QuestProgress.claim(player, gate);
        });
        ctx.getInput().pressKey(StarseedSkiesClient.STAR_CHART);
        ctx.waitForScreen(ChartScreen.class);
        ctx.waitTicks(10);
        clickChapter(ctx, "supernova");
        ctx.waitTicks(10);
        ctx.takeScreenshot("supernova_fresh");
        click(ctx, "novarelic");
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.isLit("novarelic"));

        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            QuestProgress.claim(player, "novarelic");
            for (String id : new String[] {"light", "weight", "novairon", "oldtool", "nexiumblock", "bottomless"}) {
                light(player, id, !id.equals("novairon"));
            }
            player.getInventory().clearContent();
            player.getInventory().add(new ItemStack(item("nexium:nexium_aiot")));
            ChartNetwork.send(player, false, "");
        });
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.isLit("bottomless"));
        hover(ctx, "onetool");
        ctx.waitTicks(5);
        ctx.takeScreenshot("supernova_show_star");
        click(ctx, "onetool");
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.isClaimed("onetool"));
        ctx.waitTicks(10);
        ctx.takeScreenshot("supernova_shown_star");
        world.getServer().runOnServer(server -> {
            int held = server.getPlayerList().getPlayers().get(0).getInventory().countItem(item("nexium:nexium_aiot"));
            if (held != 1) throw new AssertionError("holding " + held + " Nexium AIOT after showing it");
        });

        hover(ctx, "novaseed");
        ctx.waitTicks(5);
        ctx.takeScreenshot("supernova_chart");
        ctx.getInput().resizeWindow(854, 480);
        ctx.waitTicks(20);
        hover(ctx, "novaseed");
        ctx.waitTicks(5);
        ctx.takeScreenshot("supernova_small_window");
        ctx.runOnClient(client -> {
            ChartScreen chart = (ChartScreen) client.gui.screen();
            for (Chart.Chapter chapter : Chart.CHAPTERS) {
                for (Chart.Quest quest : chapter.quests()) {
                    int lines = chart.descriptionLines(quest.id());
                    if (lines > 3) throw new AssertionError(quest.id() + " takes " + lines + " lines");
                }
            }
        });
        ctx.getInput().resizeWindow(1280, 720);
        ctx.waitTicks(20);
        ctx.setScreen(() -> null);
    }

    /** The seed on a lawn beside the island, what it grows into, its heart, and the trophy. */
    private static void tree(ClientGameTestContext ctx, TestSingleplayerContext world) {
        world.getServer().runCommand("gamemode spectator @a");
        world.getServer().runCommand("fill 18 64 -12 42 64 12 grass_block");
        world.getServer().runOnServer(server -> {
            server.overworld().setBlockAndUpdate(SEED, ModContent.SUPERNOVA_SAPLING.defaultBlockState());
            server.overworld().setBlockAndUpdate(SEED.offset(-5, 0, 6), ModContent.SUPERNOVA_TROPHY.defaultBlockState());
        });
        world.getServer().runCommand("tp @a 30.5 66.3 4.5 180 30");
        ctx.waitTicks(60);
        ctx.takeScreenshot("supernova_seed");
        world.getServer().runCommand("tp @a 25.5 66.2 8.6 180 32");
        ctx.waitTicks(40);
        ctx.takeScreenshot("supernova_trophy");
        world.getServer().runOnServer(server -> {
            ServerLevel level = server.overworld();
            SaplingBlock seed = (SaplingBlock) ModContent.SUPERNOVA_SAPLING;
            for (int stage = 0; stage < 2; stage++) seed.advanceTree(level, SEED, level.getBlockState(SEED), level.getRandom());
            if (!level.getBlockState(SEED).is(ModContent.SUPERNOVA_LOG)) throw new AssertionError("no tree: " + level.getBlockState(SEED));
        });
        world.getServer().runCommand("tp @a 46 76 22 facing 31 74 1");
        ctx.waitTicks(100);
        ctx.takeScreenshot("supernova_tree");
        world.getServer().runCommand("tp @a 38 68 10 facing 34.5 72.5 4.5");
        ctx.waitTicks(40);
        ctx.takeScreenshot("supernova_heart");

        world.getServer().runCommand("gamemode survival @a");
        world.getServer().runCommand("tp @a 24 65 4 180 0");
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            player.getInventory().clearContent();
            Item[] items = {ModContent.SUPERNOVA_SAPLING.asItem(), ModContent.SUPERNOVA_LOG.asItem(), ModContent.SUPERNOVA_LEAVES.asItem(),
                    ModContent.SUPERNOVA_HEART.asItem(), ModContent.SUPERNOVA_TROPHY.asItem()};
            for (int slot = 0; slot < items.length; slot++) player.getInventory().setItem(slot, new ItemStack(items[slot]));
        });
        ctx.waitTicks(20);
        ctx.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
        ctx.waitTicks(20);
        ctx.takeScreenshot("supernova_inventory");
        ctx.setScreen(() -> null);
    }

    /** The rest of the way to the last star, which counts this world as finished and gives the trophy. */
    private static void newDawn(ClientGameTestContext ctx, TestSingleplayerContext world) {
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            for (String id : new String[] {"novacopper", "novagold", "novadiamond", "novaemerald", "novaseed"}) light(player, id, true);
            player.getInventory().clearContent();
            player.getInventory().add(new ItemStack(ModContent.SUPERNOVA_HEART));
            ChartNetwork.send(player, false, "");
        });
        ctx.getInput().pressKey(StarseedSkiesClient.STAR_CHART);
        ctx.waitForScreen(ChartScreen.class);
        ctx.waitTicks(10);
        click(ctx, "novaheart"); // looks at the heart
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.isLit("novaheart"));
        click(ctx, Chart.LAST); // takes it
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.isLit(Chart.LAST));
        ctx.waitTicks(10);
        click(ctx, Chart.LAST); // claims the trophy
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.isClaimed(Chart.LAST));
        ctx.waitTicks(10);
        ctx.takeScreenshot("supernova_done");
        ctx.setScreen(() -> null);
        ctx.waitTicks(10);
        ctx.takeScreenshot("supernova_message");
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            if (player.getInventory().countItem(ModContent.SUPERNOVA_TROPHY.asItem()) != 1) throw new AssertionError("no trophy");
            if (player.getInventory().countItem(ModContent.SUPERNOVA_HEART.asItem()) != 0) throw new AssertionError("the heart was kept");
            if (NewDawn.read(SkyStart.dawnFile()) != 1) throw new AssertionError("counted " + NewDawn.read(SkyStart.dawnFile()));
            if (SkyStart.dawn(server.overworld()) != 0) throw new AssertionError("this world's own dawn changed");
            if (SkyStart.finish(server) != 0) throw new AssertionError("counted twice");
        });
    }

    /** A world made after one was finished: a fuller chest, a click fewer on the sieve, a quicker Auto Sieve. */
    private static void nextWorld(ClientGameTestContext ctx, TestSingleplayerContext world) {
        BlockPos sieve = SkyStart.CENTRE.offset(0, 1, -1);
        world.getServer().runOnServer(server -> {
            ServerLevel level = server.overworld();
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            if (SkyStart.dawn(level) != 1) throw new AssertionError("made with New Dawn " + SkyStart.dawn(level));
            ChestBlockEntity chest = (ChestBlockEntity) level.getBlockEntity(Island.chestPos(SkyStart.CENTRE));
            String held = chest.getItem(11).getCount() + " " + chest.getItem(13).getCount() + " " + chest.getItem(15).getCount();
            if (!held.equals("4 20 12")) throw new AssertionError("the chest holds " + held);

            level.setBlockAndUpdate(sieve, ModContent.SIEVE.defaultBlockState().setValue(SieveBlock.MESH, true)
                    .setValue(SieveBlock.LOAD, SieveBlock.Load.GRAVEL));
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(sieve), Direction.UP, sieve, false);
            for (int click = 1; click <= 7; click++) {
                if (level.getBlockState(sieve).getValue(SieveBlock.LOAD) != SieveBlock.Load.GRAVEL) {
                    throw new AssertionError("sifted after " + (click - 1) + " clicks");
                }
                level.getBlockState(sieve).useWithoutItem(level, player, hit);
            }
            if (level.getBlockState(sieve).getValue(SieveBlock.LOAD) != SieveBlock.Load.EMPTY) {
                throw new AssertionError("still sifting after seven clicks");
            }

            level.setBlockAndUpdate(sieve, ModContent.AUTO_SIEVE.defaultBlockState());
            AutoSieveBlockEntity auto = (AutoSieveBlockEntity) level.getBlockEntity(sieve);
            auto.setItem(AutoSieveBlockEntity.INPUT, new ItemStack(net.minecraft.world.item.Items.GRAVEL, 64));
            auto.setItem(AutoSieveBlockEntity.MESH, new ItemStack(ModContent.STRING_MESH));
            auto.energy().insert(auto.energy().capacity(), false);
        });
        world.getServer().runCommand("tp @a 0.5 65 2.2 180 22"); // north and down, onto the sieve's near side
        ctx.waitTicks(60);
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
        ctx.waitForScreen(AutoSieveScreen.class);
        ctx.waitTicks(10);
        ctx.runOnClient(client -> {
            int ticks = ((AutoSieveScreen) client.gui.screen()).getMenu().ticks();
            if (ticks != 35) throw new AssertionError("a block takes " + ticks + " ticks");
        });
        ctx.setScreen(() -> null);
        ctx.waitTicks(5);

        ctx.getInput().pressKey(StarseedSkiesClient.STAR_CHART);
        ctx.waitForScreen(ChartScreen.class);
        ctx.waitTicks(10);
        ctx.runOnClient(client -> {
            int dawn = ((ChartScreen) client.gui.screen()).dawn();
            if (dawn != 1) throw new AssertionError("the chart says New Dawn " + dawn);
        });
        clickChapter(ctx, "driftwood");
        ctx.waitTicks(10);
        ctx.takeScreenshot("new_dawn_chart");
        ctx.setScreen(() -> null);
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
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
