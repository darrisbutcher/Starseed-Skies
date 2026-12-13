package net.starseed.gametest.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.nexium.energy.NexusEnergy;
import net.starseed.ModContent;
import net.starseed.StarseedSkies;
import net.starseed.client.ChartScreen;
import net.starseed.client.StarseedSkiesClient;
import net.starseed.machine.AutoSieveBlockEntity;
import net.starseed.quest.Chart;
import net.starseed.quest.QuestProgress;
import net.starseed.resource.MeshTier;
import net.starseed.resource.SieveBlock;

/**
 * The two Sieving maps in a real Starseed world: their stars are shown and handed in, and the four meshes and six materials are seen in
 * their sieves.
 */
public class SievingClientTest implements FabricClientGameTest {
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
            world.getServer().runCommand("gamerule send_command_feedback false");
            world.getServer().runCommand("gamemode survival @a");
            world.getServer().runCommand("time set noon");
            ctx.waitTicks(10);
            fresh(ctx);
            handingIn(ctx, world);
            deep(ctx, world);
            meshes(ctx, world);
            materials(ctx, world);
        }
    }

    /** A new world's map: open from the start, nothing lit, and every star has words that fit the panel. */
    private static void fresh(ClientGameTestContext ctx) {
        openSieving(ctx);
        ctx.takeScreenshot("sieving_fresh");
        ctx.runOnClient(client -> {
            ChartScreen chart = (ChartScreen) client.gui.screen();
            for (Chart.Quest quest : Chart.SIEVING.quests()) {
                String key = "quest.starseed_skies." + quest.id();
                if (!Language.getInstance().has(key) || !Language.getInstance().has(key + ".desc")) {
                    throw new AssertionError("no words for " + quest.id());
                }
                if (chart.descriptionLines(quest.id()) > 3) throw new AssertionError(quest.id() + " is too long");
                if (chart.isLit(quest.id())) throw new AssertionError(quest.id() + " is lit in a new world");
            }
        });
        ctx.setScreen(() -> null);
    }

    /** The wheels and the tools are shown, flint is part way, and amethyst is handed in and paid for with stardust on top. */
    private static void handingIn(ClientGameTestContext ctx, TestSingleplayerContext world) {
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            show(player, new Item[] {Items.GRAVEL, Items.SAND, Items.DIRT, ModContent.WOODEN_HAMMER, ModContent.STONE_HAMMER,
                    ModContent.SIEVE.asItem(), ModContent.STRING_MESH},
                    "sift_gravel", "sift_sand", "sift_dirt", "sift_woodenhammer", "sift_stonehammer", "sift_sieve", "sift_stringmesh");
            player.getInventory().clearContent();
            player.getInventory().add(new ItemStack(Items.AMETHYST_SHARD, 4));
            player.getInventory().add(new ItemStack(Items.FLINT, 20));
        });
        ctx.waitTicks(10);
        openSieving(ctx);
        hover(ctx, "sift_flint");
        ctx.waitTicks(5);
        ctx.takeScreenshot("sieving_part_way");
        hover(ctx, "sift_amethyst");
        ctx.waitTicks(5);
        ctx.takeScreenshot("sieving_hand_in");
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.isLit("sift_amethyst"));
        ctx.waitTicks(10);
        ctx.takeScreenshot("sieving_claim");
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.isClaimed("sift_amethyst"));
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            int shards = player.getInventory().countItem(Items.AMETHYST_SHARD), gravel = player.getInventory().countItem(Items.GRAVEL),
                    dust = player.getInventory().countItem(ModContent.STARDUST);
            if (shards != 0 || gravel != 32 || dust != 2) {
                throw new AssertionError("holding " + shards + " shards, " + gravel + " gravel and " + dust + " stardust");
            }
        });
        hover(ctx, "sift_autosieve");
        ctx.waitTicks(5);
        ctx.takeScreenshot("sieving_tool");

        ctx.getInput().resizeWindow(854, 480);
        ctx.waitTicks(20);
        ctx.takeScreenshot("sieving_small_window");
        ctx.runOnClient(client -> {
            ChartScreen chart = (ChartScreen) client.gui.screen();
            for (Chart.Quest quest : Chart.SIEVING.quests()) {
                if (chart.descriptionLines(quest.id()) > 3) throw new AssertionError(quest.id() + " is too long when small");
            }
        });
        ctx.getInput().resizeWindow(1280, 720);
        ctx.waitTicks(20);
        // Back to a chapter's map, which is what the chart shows the next time it opens
        clickChapter(ctx, "driftwood");
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.chapter().equals("driftwood"));
        ctx.setScreen(() -> null);
    }

    /** Clay and the Nether's two, on their own map: a nylium is one of the rare finds. */
    private static void deep(ClientGameTestContext ctx, TestSingleplayerContext world) {
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            show(player, new Item[] {Items.CLAY, Items.SOUL_SAND, Items.SOUL_SOIL}, "sift_clay", "sift_soulsand", "sift_soulsoil");
            player.getInventory().clearContent();
            player.getInventory().add(new ItemStack(Items.CRIMSON_NYLIUM, 4));
            player.getInventory().add(new ItemStack(Items.QUARTZ, 9));
        });
        ctx.waitTicks(10);
        openChart(ctx, "deepsieving");
        ctx.runOnClient(client -> {
            ChartScreen chart = (ChartScreen) client.gui.screen();
            for (Chart.Quest quest : Chart.DEEP_SIEVING.quests()) {
                String key = "quest.starseed_skies." + quest.id();
                if (!Language.getInstance().has(key) || !Language.getInstance().has(key + ".desc")) {
                    throw new AssertionError("no words for " + quest.id());
                }
                if (chart.descriptionLines(quest.id()) > 3) throw new AssertionError(quest.id() + " is too long");
            }
        });
        hover(ctx, "sift_crimsonnylium");
        ctx.waitTicks(5);
        ctx.takeScreenshot("sieving_deep");
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.isLit("sift_crimsonnylium"));
        ctx.waitTicks(10);
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.isClaimed("sift_crimsonnylium"));
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            int soil = player.getInventory().countItem(Items.SOUL_SOIL), nylium = player.getInventory().countItem(Items.CRIMSON_NYLIUM);
            if (soil != 32 || nylium != 0) throw new AssertionError("holding " + soil + " soul soil and " + nylium + " nylium");
        });
        ctx.takeScreenshot("sieving_deep_claim");
        ctx.getInput().resizeWindow(854, 480);
        ctx.waitTicks(20);
        ctx.takeScreenshot("sieving_deep_small_window");
        ctx.getInput().resizeWindow(1280, 720);
        ctx.waitTicks(20);
        clickChapter(ctx, "driftwood");
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.chapter().equals("driftwood"));
        ctx.setScreen(() -> null);
    }

    /** Each thing in the player's hand in turn, shown to the star that asks for it. */
    private static void show(ServerPlayer player, Item[] things, String... stars) {
        for (int i = 0; i < things.length; i++) {
            player.getInventory().clearContent();
            player.getInventory().add(new ItemStack(things[i]));
            QuestProgress.Result result = QuestProgress.handIn(player, stars[i]);
            if (result != QuestProgress.Result.DONE) throw new AssertionError(stars[i] + ": " + result);
        }
    }

    /** A sieve and a working Auto Sieve for each of the six materials, in the order the maps name them. */
    private static void materials(ClientGameTestContext ctx, TestSingleplayerContext world) {
        world.getServer().runOnServer(server -> {
            ServerLevel level = server.overworld();
            server.getPlayerList().getPlayers().get(0).getInventory().clearContent();
            for (SieveBlock.Load load : SieveBlock.Load.values()) {
                if (load == SieveBlock.Load.EMPTY) continue;
                int x = -5 + 2 * (load.ordinal() - 1);
                level.setBlockAndUpdate(LAWN.offset(x, 0, 2), ModContent.SIEVE.defaultBlockState().setValue(SieveBlock.MESH, true)
                        .setValue(SieveBlock.TIER, MeshTier.DIAMOND).setValue(SieveBlock.LOAD, load));
                level.setBlockAndUpdate(LAWN.offset(x, 0, 0), ModContent.AUTO_SIEVE.defaultBlockState());
                AutoSieveBlockEntity auto = (AutoSieveBlockEntity) level.getBlockEntity(LAWN.offset(x, 0, 0));
                auto.setItem(AutoSieveBlockEntity.MESH, new ItemStack(ModContent.DIAMOND_MESH));
                auto.setItem(AutoSieveBlockEntity.INPUT, new ItemStack(load.item, 64));
                NexusEnergy energy = NexusEnergy.SIDED.find(level, LAWN.offset(x, 0, 0), Direction.NORTH);
                energy.insert(energy.capacity(), false);
            }
        });
        world.getServer().runCommand("tp @a 30.5 69 7.5 180 45");
        world.getServer().runCommand("setblock 30 68 7 glass");
        ctx.waitTicks(60);
        ctx.takeScreenshot("sieving_materials");
    }

    /** A row of sieves and a row of Auto Sieves, one of each mesh, with the meshes in hand below. */
    private static void meshes(ClientGameTestContext ctx, TestSingleplayerContext world) {
        world.getServer().runCommand("fill 24 64 -6 36 64 8 smooth_stone");
        world.getServer().runOnServer(server -> {
            ServerLevel level = server.overworld();
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            player.getInventory().clearContent();
            for (MeshTier tier : MeshTier.values()) {
                int x = -3 + 2 * tier.ordinal();
                level.setBlockAndUpdate(LAWN.offset(x, 0, 2), ModContent.SIEVE.defaultBlockState().setValue(SieveBlock.MESH, true)
                        .setValue(SieveBlock.TIER, tier));
                level.setBlockAndUpdate(LAWN.offset(x, 0, 0), ModContent.AUTO_SIEVE.defaultBlockState());
                ((AutoSieveBlockEntity) level.getBlockEntity(LAWN.offset(x, 0, 0))).setItem(AutoSieveBlockEntity.MESH,
                        new ItemStack(tier.item()));
                player.getInventory().add(new ItemStack(tier.item()));
            }
        });
        world.getServer().runCommand("setblock 30 67 5 glass"); // something to stand on, high enough to look into them
        world.getServer().runCommand("tp @a 30.5 68 5.5 180 47");
        ctx.waitTicks(60);
        ctx.takeScreenshot("sieving_meshes");
    }

    private static void openSieving(ClientGameTestContext ctx) {
        openChart(ctx, "sieving");
    }

    private static void openChart(ClientGameTestContext ctx, String chapter) {
        ctx.getInput().pressKey(StarseedSkiesClient.STAR_CHART);
        ctx.waitForScreen(ChartScreen.class);
        ctx.waitTicks(10);
        clickChapter(ctx, chapter);
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.chapter().equals(chapter));
        ctx.waitTicks(10);
    }

    private static void hover(ClientGameTestContext ctx, String star) {
        int[] at = ctx.computeOnClient(client -> ((ChartScreen) client.gui.screen()).starInWindow(star));
        ctx.getInput().setCursorPos(at[0], at[1]);
    }

    private static void clickChapter(ClientGameTestContext ctx, String chapter) {
        int[] at = ctx.computeOnClient(client -> ((ChartScreen) client.gui.screen()).chapterInWindow(chapter));
        ctx.getInput().setCursorPos(at[0], at[1]);
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
    }
}
