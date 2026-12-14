package net.starseed.gametest.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.starseed.ModContent;
import net.starseed.StarseedSkies;
import net.starseed.client.ChartScreen;
import net.starseed.client.StarseedSkiesClient;
import net.starseed.quest.Shop;

/** The chart's shop: it opens from the list, names every thing, sells for stardust on both tabs and fits a small window. */
public class ShopClientTest implements FabricClientGameTest {
    private static final String SHERD = "minecraft:angler_pottery_sherd", TRIM = "minecraft:sentry_armor_trim_smithing_template";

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
            buying(ctx, world);
            small(ctx);
            // Back to a chapter's map, which is what the chart shows the next time it opens
            click(ctx, chart -> chart.chapterInWindow("driftwood"));
            ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.chapter().equals("driftwood"));
            ctx.setScreen(() -> null);
        }
    }

    /** With no stardust: the list opens the shop, every thing has a name of its own and words, and a click buys nothing. */
    private static void fresh(ClientGameTestContext ctx, TestSingleplayerContext world) {
        ctx.getInput().pressKey(StarseedSkiesClient.STAR_CHART);
        ctx.waitForScreen(ChartScreen.class);
        ctx.waitTicks(10);
        click(ctx, chart -> chart.chapterInWindow("shop"));
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.chapter().equals("keepsakes"));
        ctx.waitTicks(10);
        hover(ctx, TRIM);
        ctx.waitTicks(5);
        ctx.takeScreenshot("shop_fresh");
        ctx.runOnClient(client -> {
            words((ChartScreen) client.gui.screen(), "in a full window");
            whole((ChartScreen) client.gui.screen(), Shop.STALLS.get(0));
        });
        click(ctx, chart -> chart.wareInWindow(SHERD));
        ctx.waitTicks(10);
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            if (player.getInventory().countItem(Items.ANGLER_POTTERY_SHERD) != 0) throw new AssertionError("a sherd for nothing");
        });
        ctx.setScreen(() -> null);
    }

    /** In a full window no tab has to be dragged: every slot is on the screen, clear of the list and of the panel. */
    private static void whole(ChartScreen chart, Shop.Stall stall) {
        for (Shop.Ware ware : stall.wares()) {
            int[] at = chart.wareInWindow(ware.item());
            if (at[0] < 300 || at[0] > 1280 - 24 || at[1] < 90 || at[1] > 500) {
                throw new AssertionError(ware.item() + " is at " + at[0] + ", " + at[1]);
            }
        }
    }

    private static void words(ChartScreen chart, String where) {
        Set<String> names = new HashSet<>();
        for (Shop.Stall stall : Shop.STALLS) {
            for (Shop.Ware ware : stall.wares()) {
                String name = chart.wareName(ware.item());
                if (name.contains("minecraft") || !names.add(name)) throw new AssertionError(ware.item() + " is called " + name);
                if (chart.descriptionLines(ware.item()) > 3) throw new AssertionError(ware.item() + " is too long " + where);
            }
        }
    }

    /** Forty stardust buys a sherd and then, on the other tab, a sapling. The chart opens on the shop again. */
    private static void buying(ClientGameTestContext ctx, TestSingleplayerContext world) {
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            player.getInventory().clearContent();
            player.getInventory().add(new ItemStack(ModContent.STARDUST, 40));
        });
        ctx.waitTicks(10);
        ctx.getInput().pressKey(StarseedSkiesClient.STAR_CHART);
        ctx.waitForScreen(ChartScreen.class);
        ctx.waitTicks(10);
        ctx.runOnClient(client -> {
            String shown = ((ChartScreen) client.gui.screen()).chapter();
            if (!shown.equals("keepsakes")) throw new AssertionError("the chart opened on " + shown);
        });
        click(ctx, chart -> chart.wareInWindow(SHERD));
        ctx.waitFor(client -> client.player.getInventory().countItem(Items.ANGLER_POTTERY_SHERD) == 1);
        ctx.waitTicks(10);
        ctx.takeScreenshot("shop_bought");
        click(ctx, chart -> chart.tabInWindow("supplies"));
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.chapter().equals("supplies"));
        hover(ctx, "minecraft:echo_shard");
        ctx.waitTicks(5);
        ctx.takeScreenshot("shop_supplies");
        ctx.runOnClient(client -> whole((ChartScreen) client.gui.screen(), Shop.STALLS.get(1)));
        click(ctx, chart -> chart.wareInWindow("minecraft:oak_sapling"));
        ctx.waitFor(client -> client.player.getInventory().countItem(Items.OAK_SAPLING) == 1);
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            int dust = player.getInventory().countItem(ModContent.STARDUST);
            if (dust != 16) throw new AssertionError("40 less a sherd and a sapling left " + dust);
        });
    }

    private static void small(ClientGameTestContext ctx) {
        ctx.getInput().resizeWindow(854, 480);
        ctx.waitTicks(20);
        ctx.takeScreenshot("shop_small_supplies");
        ctx.runOnClient(client -> words((ChartScreen) client.gui.screen(), "in a small window"));
        click(ctx, chart -> chart.tabInWindow("keepsakes"));
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.chapter().equals("keepsakes"));
        ctx.waitTicks(10);
        ctx.takeScreenshot("shop_small_keepsakes");
        ctx.getInput().resizeWindow(1280, 720);
        ctx.waitTicks(20);
    }

    private static void hover(ClientGameTestContext ctx, String ware) {
        int[] at = ctx.computeOnClient(client -> ((ChartScreen) client.gui.screen()).wareInWindow(ware));
        ctx.getInput().setCursorPos(at[0], at[1]);
    }

    private static void click(ClientGameTestContext ctx, java.util.function.Function<ChartScreen, int[]> where) {
        int[] at = ctx.computeOnClient(client -> where.apply((ChartScreen) client.gui.screen()));
        ctx.getInput().setCursorPos(at[0], at[1]);
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
    }
}
