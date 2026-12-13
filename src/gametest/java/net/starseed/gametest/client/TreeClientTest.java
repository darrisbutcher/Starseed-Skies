package net.starseed.gametest.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SaplingBlock;
import net.starseed.ModContent;
import net.starseed.StarseedSkies;
import net.starseed.client.ChartScreen;
import net.starseed.client.StarseedSkiesClient;
import net.starseed.quest.Chart;
import net.starseed.quest.ChartItems;
import net.starseed.quest.QuestProgress;

/** The Star Trees in a real Starseed world: trees light their stars as they grow, and harvests are handed in and paid for. */
public class TreeClientTest implements FabricClientGameTest {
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
            growing(ctx, world);
            harvesting(ctx, world);
        }
    }

    /** A new world's trees: only the first two columns are open, and every star has words that fit the panel. */
    private static void fresh(ClientGameTestContext ctx) {
        openTrees(ctx);
        ctx.takeScreenshot("trees_fresh");
        ctx.runOnClient(client -> {
            ChartScreen chart = (ChartScreen) client.gui.screen();
            for (Chart.Quest quest : Chart.TREES.quests()) {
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

    /** A grown tree lights its own star, but a column that is not open yet waits and remembers. */
    private static void growing(ClientGameTestContext ctx, TestSingleplayerContext world) {
        world.getServer().runCommand("fill 18 64 -12 42 64 12 grass_block");
        world.getServer().runOnServer(server -> {
            ServerLevel level = server.overworld();
            Block[] seeds = {ModContent.STAR_SAPLING, ModContent.STONE_SAPLING, ModContent.IRON_SAPLING};
            for (int i = 0; i < seeds.length; i++) {
                BlockPos at = LAWN.offset(-8 + 8 * i, 0, -6);
                level.setBlockAndUpdate(at, seeds[i].defaultBlockState());
                SaplingBlock seed = (SaplingBlock) seeds[i];
                for (int stage = 0; stage < 2; stage++) seed.advanceTree(level, at, level.getBlockState(at), level.getRandom());
                if (level.getBlockState(at).is(seed)) throw new AssertionError(seed + " did not grow");
            }
        });
        ctx.waitTicks(40); // the trees are looked at once a second
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            var lit = QuestProgress.lit(player);
            if (!lit.contains("grow_starwood") || !lit.contains("grow_stonebloom")) throw new AssertionError("lit: " + lit);
            if (lit.contains("grow_ironbloom")) throw new AssertionError("iron lit before chapter II");
            // The Gate opens chapter II, and with it the iron column
            for (Chart.Quest quest : Chart.DRIFTWOOD) light(player, quest.id(), quest.relic() == null);
            player.getInventory().clearContent();
        });
        ctx.waitTicks(40);
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            if (!QuestProgress.lit(player).contains("grow_ironbloom")) throw new AssertionError("the grown iron tree was forgotten");
        });
    }

    /** Sixteen logs handed in and the bone meal claimed; twenty nuggets of thirty-two; and what the panel shows of a tree's own star. */
    private static void harvesting(ClientGameTestContext ctx, TestSingleplayerContext world) {
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            player.getInventory().add(new ItemStack(ModContent.STAR_LOG, 16));
            player.getInventory().add(new ItemStack(Items.IRON_NUGGET, 20));
        });
        ctx.waitTicks(10);
        openTrees(ctx);
        hover(ctx, "starwood_1");
        ctx.waitTicks(5);
        ctx.takeScreenshot("trees_hand_in");
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.isLit("starwood_1"));
        ctx.waitTicks(10);
        ctx.takeScreenshot("trees_claim");
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.isClaimed("starwood_1"));
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            int logs = player.getInventory().countItem(ModContent.STAR_LOG.asItem()), meal = player.getInventory().countItem(Items.BONE_MEAL);
            if (logs != 0 || meal != 8) throw new AssertionError("holding " + logs + " logs and " + meal + " bone meal");
        });

        hover(ctx, "ironbloom_1");
        ctx.waitTicks(5);
        ctx.takeScreenshot("trees_part_way");
        hover(ctx, "grow_goldbloom");
        ctx.waitTicks(5);
        ctx.takeScreenshot("trees_recipe");
        hover(ctx, "grow_supernova");
        ctx.waitTicks(5);
        ctx.takeScreenshot("trees_last");

        ctx.getInput().resizeWindow(854, 480);
        ctx.waitTicks(20);
        ctx.takeScreenshot("trees_small_window");
        ctx.runOnClient(client -> {
            ChartScreen chart = (ChartScreen) client.gui.screen();
            for (Chart.Quest quest : Chart.TREES.quests()) {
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

    private static void openTrees(ClientGameTestContext ctx) {
        ctx.getInput().pressKey(StarseedSkiesClient.STAR_CHART);
        ctx.waitForScreen(ChartScreen.class);
        ctx.waitTicks(10);
        clickChapter(ctx, "trees");
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.chapter().equals("trees"));
        ctx.waitTicks(10);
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

    private static void clickChapter(ClientGameTestContext ctx, String chapter) {
        int[] at = ctx.computeOnClient(client -> ((ChartScreen) client.gui.screen()).chapterInWindow(chapter));
        ctx.getInput().setCursorPos(at[0], at[1]);
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
    }
}
