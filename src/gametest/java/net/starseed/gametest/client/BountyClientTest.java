package net.starseed.gametest.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.starseed.ModContent;
import net.starseed.StarseedSkies;
import net.starseed.client.ChartScreen;
import net.starseed.client.StarseedSkiesClient;
import net.starseed.quest.Bounties;
import net.starseed.quest.BountyBoard;
import net.starseed.quest.Chart;
import net.starseed.quest.ChartItems;
import net.starseed.quest.ChartNetwork;
import net.starseed.quest.QuestProgress;

/** The chart's bounty board: it opens from the list with six jobs, pays for a filled one, swaps one and fits a small window. */
public class BountyClientTest implements FabricClientGameTest {
    private static final String LONG = "nexium:compressed_cobblestone*16";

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
            ctx.waitTicks(10);
            fresh(ctx, world);
            filling(ctx, world);
            swapping(ctx, world);
            small(ctx, world);
            // Back to a chapter's map, which is what the chart shows the next time it opens
            click(ctx, chart -> chart.chapterInWindow("driftwood"));
            ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.chapter().equals("driftwood"));
            ctx.setScreen(() -> null);
        }
    }

    /** With nothing to give: the list opens the board, six jobs stand on it and a click does nothing. */
    private static void fresh(ClientGameTestContext ctx, TestSingleplayerContext world) {
        world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().get(0).getInventory().clearContent());
        ctx.waitTicks(10);
        ctx.getInput().pressKey(StarseedSkiesClient.STAR_CHART);
        ctx.waitForScreen(ChartScreen.class);
        ctx.waitTicks(10);
        click(ctx, chart -> chart.chapterInWindow("bounties"));
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.chapter().equals("bounties"));
        ctx.waitTicks(10);
        List<String> jobs = jobs(ctx);
        if (jobs.size() != Bounties.SIZE) throw new AssertionError("the board holds " + jobs);
        hover(ctx, chart -> chart.bountyInWindow(0));
        ctx.waitTicks(5);
        ctx.takeScreenshot("bounty_fresh");
        click(ctx, chart -> chart.bountyInWindow(0));
        click(ctx, chart -> chart.swapInWindow(0));
        ctx.waitTicks(10);
        if (!jobs(ctx).equals(jobs)) throw new AssertionError("a job changed for nothing: " + jobs(ctx));
    }

    /** The first job's things are handed in with a click, its stardust arrives and another job takes its place. */
    private static void filling(ClientGameTestContext ctx, TestSingleplayerContext world) {
        List<String> before = jobs(ctx);
        Bounties.Job job = Bounties.find(before.get(0));
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            for (int left = job.count(); left > 0; left -= 64) {
                player.getInventory().add(new ItemStack(ChartItems.of(job.item()), Math.min(64, left)));
            }
        });
        ctx.waitTicks(10);
        hover(ctx, chart -> chart.bountyInWindow(0));
        ctx.waitTicks(5);
        ctx.takeScreenshot("bounty_ready");
        click(ctx, chart -> chart.bountyInWindow(0));
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.bountiesFilled() == 1);
        ctx.waitTicks(10);
        ctx.takeScreenshot("bounty_filled");
        if (jobs(ctx).get(0).equals(before.get(0))) throw new AssertionError("the same job again");
        if (!jobs(ctx).subList(1, Bounties.SIZE).equals(before.subList(1, Bounties.SIZE))) {
            throw new AssertionError("other jobs changed: " + jobs(ctx));
        }
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            int dust = player.getInventory().countItem(ModContent.STARDUST);
            if (dust != job.pay()) throw new AssertionError(job.key() + " paid " + dust);
        });
    }

    private static void swapping(ClientGameTestContext ctx, TestSingleplayerContext world) {
        List<String> before = jobs(ctx);
        int dust = ctx.computeOnClient(client -> client.player.getInventory().countItem(ModContent.STARDUST));
        hover(ctx, chart -> chart.swapInWindow(1));
        ctx.waitTicks(5);
        ctx.takeScreenshot("bounty_swap");
        click(ctx, chart -> chart.swapInWindow(1));
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && !chart.jobs().get(1).equals(before.get(1)));
        ctx.waitFor(client -> client.player.getInventory().countItem(ModContent.STARDUST) == dust - Bounties.SWAP_COST);
    }

    /** With chapter II open, the longest name is put up and the board is looked at in a small window, top and bottom. */
    private static void small(ClientGameTestContext ctx, TestSingleplayerContext world) {
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            throughChapterOne(player);
            player.getInventory().clearContent();
            for (int tries = 0; !BountyBoard.jobs(player).stream().anyMatch(job -> job.key().equals(LONG)); tries++) {
                if (tries == 2000) throw new AssertionError(LONG + " never came up");
                player.getInventory().add(new ItemStack(ModContent.STARDUST, Bounties.SWAP_COST));
                BountyBoard.swap(player, BountyBoard.jobs(player).get(0).key());
            }
            ChartNetwork.send(player, false, "");
        });
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.jobs().get(0).equals(LONG));
        hover(ctx, chart -> chart.bountyInWindow(0));
        ctx.waitTicks(5);
        ctx.takeScreenshot("bounty_long_name");
        ctx.getInput().resizeWindow(854, 480);
        ctx.waitTicks(20);
        ctx.takeScreenshot("bounty_small");
        hover(ctx, chart -> chart.bountyInWindow(0));
        for (int turn = 0; turn < 8; turn++) ctx.getInput().scroll(-1);
        ctx.waitTicks(10);
        ctx.takeScreenshot("bounty_small_scrolled");
        ctx.getInput().resizeWindow(1280, 720);
        ctx.waitTicks(20);
    }

    /** Lights every star of the first chapter, giving the player what each one asks for. */
    private static void throughChapterOne(ServerPlayer player) {
        for (int pass = 0; pass < Chart.DRIFTWOOD.size(); pass++) {
            for (Chart.Quest quest : Chart.DRIFTWOOD) {
                if (!Chart.open(quest, QuestProgress.lit(player))) continue;
                player.getInventory().clearContent();
                if (quest.needs() != null) {
                    String item = quest.needs().startsWith("#") ? quest.icon() : quest.needs();
                    player.getInventory().add(new ItemStack(ChartItems.of(item), quest.count()));
                }
                QuestProgress.handIn(player, quest.id());
            }
        }
        if (Bounties.chapter(QuestProgress.lit(player)) != 2) throw new AssertionError("chapter II did not open");
    }

    private static List<String> jobs(ClientGameTestContext ctx) {
        return ctx.computeOnClient(client -> ((ChartScreen) client.gui.screen()).jobs());
    }

    private static void hover(ClientGameTestContext ctx, Function<ChartScreen, int[]> where) {
        int[] at = ctx.computeOnClient(client -> where.apply((ChartScreen) client.gui.screen()));
        ctx.getInput().setCursorPos(at[0], at[1]);
    }

    private static void click(ClientGameTestContext ctx, Function<ChartScreen, int[]> where) {
        hover(ctx, where);
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
    }
}
