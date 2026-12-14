package net.starseed.gametest.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.starseed.ModContent;
import net.starseed.StarseedSkies;
import net.starseed.client.ChartScreen;
import net.starseed.client.StarseedSkiesClient;
import net.starseed.quest.Chart;
import net.starseed.quest.QuestProgress;

/** The four Nexium maps behind the chart's one entry: their tabs are turned, a star is shown and claimed, and the small window. */
public class NexiumClientTest implements FabricClientGameTest {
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
            fresh(ctx);
            showing(ctx, world);
            turning(ctx);
            small(ctx);
            // Back to a chapter's map, which is what the chart shows the next time it opens
            click(ctx, chart -> chart.chapterInWindow("driftwood"));
            ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.chapter().equals("driftwood"));
            ctx.setScreen(() -> null);
        }
    }

    /** A new world: the entry opens on Storage, every star has words that fit the panel, and Power does not open yet. */
    private static void fresh(ClientGameTestContext ctx) {
        ctx.getInput().pressKey(StarseedSkiesClient.STAR_CHART);
        ctx.waitForScreen(ChartScreen.class);
        ctx.waitTicks(10);
        click(ctx, chart -> chart.chapterInWindow("nexium"));
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.chapter().equals("storage"));
        ctx.waitTicks(10);
        ctx.takeScreenshot("nexium_fresh");
        click(ctx, chart -> chart.tabInWindow("power"));
        ctx.waitTicks(10);
        ctx.runOnClient(client -> {
            ChartScreen chart = (ChartScreen) client.gui.screen();
            if (!chart.chapter().equals("storage")) throw new AssertionError("Power opened in chapter I");
            words(chart, "in a full window");
        });
        ctx.setScreen(() -> null);
    }

    private static void words(ChartScreen chart, String where) {
        for (Chart.Tab tab : Chart.TABS) {
            for (Chart.Quest quest : tab.chapter().quests()) {
                String key = "quest.starseed_skies." + quest.id();
                if (!Language.getInstance().has(key) || !Language.getInstance().has(key + ".desc")) {
                    throw new AssertionError("no words for " + quest.id());
                }
                if (chart.descriptionLines(quest.id()) > 3) throw new AssertionError(quest.id() + " is too long " + where);
            }
        }
    }

    /** With the first two gates lit, a drawer of any wood is shown, kept and paid for. */
    private static void showing(ClientGameTestContext ctx, TestSingleplayerContext world) {
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            for (Chart.Chapter chapter : Chart.CHAPTERS.subList(0, 2)) {
                for (Chart.Quest quest : chapter.quests()) {
                    player.getInventory().clearContent();
                    if (quest.needs() != null) {
                        Item item = BuiltInRegistries.ITEM.stream()
                                .filter(each -> net.starseed.quest.ChartItems.matches(new ItemStack(each), quest.needs()))
                                .findFirst().orElseThrow();
                        for (int left = quest.count(); left > 0; left -= item.getDefaultMaxStackSize()) {
                            player.getInventory().add(new ItemStack(item, Math.min(left, item.getDefaultMaxStackSize())));
                        }
                    }
                    QuestProgress.Result result = QuestProgress.handIn(player, quest.id());
                    if (result != QuestProgress.Result.DONE) throw new AssertionError(quest.id() + ": " + result);
                }
            }
            player.getInventory().clearContent();
            player.getInventory().add(new ItemStack(item("nexium:birch_drawer_1x2")));
        });
        ctx.waitTicks(10);
        ctx.getInput().pressKey(StarseedSkiesClient.STAR_CHART);
        ctx.waitForScreen(ChartScreen.class);
        ctx.waitTicks(10);
        click(ctx, chart -> chart.chapterInWindow("nexium"));
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.chapter().equals("storage"));
        ctx.waitTicks(10);
        hover(ctx, "nx_drawer");
        ctx.waitTicks(5);
        ctx.takeScreenshot("nexium_show");
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.isLit("nx_drawer"));
        ctx.waitTicks(10);
        ctx.takeScreenshot("nexium_claim");
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.isClaimed("nx_drawer"));
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            int drawers = player.getInventory().countItem(item("nexium:birch_drawer_1x2")),
                    dust = player.getInventory().countItem(ModContent.STARDUST);
            if (drawers != 1 || dust < 2) throw new AssertionError("holding " + drawers + " drawers and " + dust + " stardust");
        });
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
    }

    /** Power, Farms and Gear by their tabs: the Ember Gate is lit, so chapter III has brought the Farms too. */
    private static void turning(ClientGameTestContext ctx) {
        click(ctx, chart -> chart.tabInWindow("power"));
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.chapter().equals("power"));
        hover(ctx, "nx_gold_battery");
        ctx.waitTicks(5);
        ctx.takeScreenshot("nexium_power");
        click(ctx, chart -> chart.tabInWindow("farms"));
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.chapter().equals("farms"));
        hover(ctx, "nx_iron_farm");
        ctx.waitTicks(5);
        ctx.takeScreenshot("nexium_farms");
        click(ctx, chart -> chart.tabInWindow("gear"));
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.chapter().equals("gear"));
        hover(ctx, "nx_nexium_mace");
        ctx.waitTicks(5);
        ctx.takeScreenshot("nexium_gear");
    }

    private static void small(ClientGameTestContext ctx) {
        ctx.getInput().resizeWindow(854, 480);
        ctx.waitTicks(20);
        ctx.takeScreenshot("nexium_small_window");
        ctx.runOnClient(client -> words((ChartScreen) client.gui.screen(), "in a small window"));
        ctx.getInput().resizeWindow(1280, 720);
        ctx.waitTicks(20);
    }

    private static void hover(ClientGameTestContext ctx, String star) {
        int[] at = ctx.computeOnClient(client -> ((ChartScreen) client.gui.screen()).starInWindow(star));
        ctx.getInput().setCursorPos(at[0], at[1]);
    }

    private static void click(ClientGameTestContext ctx, java.util.function.Function<ChartScreen, int[]> where) {
        int[] at = ctx.computeOnClient(client -> where.apply((ChartScreen) client.gui.screen()));
        ctx.getInput().setCursorPos(at[0], at[1]);
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
    }
}
