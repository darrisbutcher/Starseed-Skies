package net.starseed.gametest.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.starseed.ModContent;
import net.starseed.StarseedSkies;
import net.starseed.client.ChartScreen;
import net.starseed.client.StarseedSkiesClient;
import net.starseed.quest.Chart;
import net.starseed.quest.ChartItems;
import net.starseed.quest.ChartNetwork;
import net.starseed.quest.QuestProgress;

/** Goes from the end of chapter I into chapter II with the mouse: the Gate's relic, losing it, and the second map. */
public class EmberClientTest implements FabricClientGameTest {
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
            world.getServer().runCommand("gamemode survival @a");
            ctx.waitTicks(10);
            ctx.getInput().pressKey(StarseedSkiesClient.STAR_CHART);
            ctx.waitForScreen(ChartScreen.class);
            ctx.waitTicks(10);

            // Chapter II stays shut until The Gate is lit
            clickChapter(ctx, "ember");
            ctx.waitTicks(10);
            expectChapter(ctx, "driftwood");

            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                for (Chart.Quest quest : Chart.DRIFTWOOD) light(player, quest.id(), !quest.id().equals("gate"));
                player.getInventory().clearContent();
                ChartNetwork.send(player, false, "");
            });
            ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.isLit("gate"));

            // The Gate hands out the relic with its diamond, and another once that one is gone
            click(ctx, "gate");
            ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.isClaimed("gate"));
            ctx.waitTicks(10);
            expectHeld(world, 1, 1);
            ctx.takeScreenshot("ember_gate_claimed");
            world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().get(0).getInventory().clearContent());
            ctx.waitTicks(10);
            ctx.takeScreenshot("ember_relic_again");
            click(ctx, "gate");
            ctx.waitTicks(10);
            expectHeld(world, 1, 0);

            clickChapter(ctx, "ember");
            ctx.waitTicks(10);
            expectChapter(ctx, "ember");
            ctx.takeScreenshot("ember_fresh");
            click(ctx, "relic");
            ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.isLit("relic"));
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                QuestProgress.claim(player, "relic");
                for (String id : new String[] {"bucket", "barrel", "ironbloom"}) light(player, id, !id.equals("barrel"));
                player.getInventory().clearContent();
                ChartNetwork.send(player, false, "");
            });
            ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.isLit("ironbloom"));
            hover(ctx, "water");
            ctx.waitTicks(5);
            ctx.takeScreenshot("ember_chart");

            // The game's usual size: the list still switches chapters, and every description still fits
            ctx.getInput().resizeWindow(854, 480);
            ctx.waitTicks(20);
            ctx.takeScreenshot("ember_small_window");
            ctx.runOnClient(client -> {
                ChartScreen chart = (ChartScreen) client.gui.screen();
                List<String> cut = Chart.CHAPTERS.stream().flatMap(chapter -> chapter.quests().stream()).map(Chart.Quest::id)
                        .filter(id -> chart.descriptionLines(id) > 3).toList();
                if (!cut.isEmpty()) throw new AssertionError("cut off in a small window: " + cut);
            });
            clickChapter(ctx, "driftwood");
            ctx.waitTicks(10);
            expectChapter(ctx, "driftwood");
            ctx.setScreen(() -> null);

            // It opens again where it was left
            ctx.getInput().pressKey(StarseedSkiesClient.STAR_CHART);
            ctx.waitForScreen(ChartScreen.class);
            expectChapter(ctx, "driftwood");
            ctx.setScreen(() -> null);
        }
    }

    /** Hands a star exactly what it asks for, unless it takes the relic, which the player has to have. */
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

    private static void expectHeld(TestSingleplayerContext world, int relics, int diamonds) {
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            int relic = player.getInventory().countItem(ModContent.EMBER_RELIC), diamond = player.getInventory().countItem(Items.DIAMOND);
            if (relic != relics || diamond != diamonds) throw new AssertionError("holding " + relic + " relics, " + diamond + " diamonds");
        });
    }

    private static void expectChapter(ClientGameTestContext ctx, String chapter) {
        String shown = ctx.computeOnClient(client -> ((ChartScreen) client.gui.screen()).chapter());
        if (!shown.equals(chapter)) throw new AssertionError("showing " + shown + ", not " + chapter);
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
