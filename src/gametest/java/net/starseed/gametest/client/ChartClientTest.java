package net.starseed.gametest.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.nexium.quest.QuestBook;
import net.nexium.quest.Quests;
import net.starseed.ModContent;
import net.starseed.StarseedSkies;
import net.starseed.client.ChartScreen;
import net.starseed.client.StarSky;
import net.starseed.client.StarseedSkiesClient;
import net.starseed.client.StarseedTitleScreen;
import net.starseed.quest.ChartNetwork;
import net.starseed.quest.QuestProgress;

/** Plays the star chart in a real Starseed Skies world: opens it both ways, lights and claims a star with the mouse. */
public class ChartClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        // At 1280 by 720 the chart has its whole 640 by 360 layout, two pixels a unit
        ctx.getInput().resizeWindow(1280, 720);
        TestWorldSave save;
        try (TestSingleplayerContext world = ctx.worldBuilder().adjustSettings(creator -> creator.getNormalPresetList().stream()
                .filter(entry -> entry.preset().unwrapKey().map(key -> key.identifier().equals(StarseedSkies.id("starseed"))).orElse(false))
                .findFirst()
                .ifPresentOrElse(creator::setWorldType, () -> {
                    throw new AssertionError("Starseed Skies is not in the world type list");
                })).create()) {
            ctx.waitTicks(40);
            ctx.runOnClient(client -> {
                List<String> others = Arrays.stream(client.options.keyMappings)
                        .filter(key -> key != StarseedSkiesClient.STAR_CHART && key.same(StarseedSkiesClient.STAR_CHART))
                        // Debug shortcuts need F3 held as well, which is checked below
                        .filter(key -> key.getCategory() != KeyMapping.Category.DEBUG)
                        .map(KeyMapping::getName).toList();
                if (!others.isEmpty()) throw new AssertionError("the chart's key is also " + others);
            });
            ctx.getInput().holdKey(InputConstants.KEY_F3);
            ctx.getInput().pressKey(StarseedSkiesClient.STAR_CHART);
            ctx.waitTicks(10);
            ctx.getInput().releaseKey(InputConstants.KEY_F3);
            ctx.waitTicks(10);
            ctx.runOnClient(client -> {
                if (client.gui.screen() != null) throw new AssertionError("F3 and N opened " + client.gui.screen());
            });
            world.getServer().runCommand("gamemode survival @a");
            ctx.waitTicks(10);
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                int charts = player.getInventory().countItem(ModContent.STAR_CHART);
                if (charts != 1) throw new AssertionError("joined with " + charts + " star charts");
                // Nexium's own book must not finish anything here
                QuestBook.Quest first = QuestBook.inPlay().getFirst().quests().stream().filter(q -> q.needs().isEmpty()).findFirst().orElseThrow();
                player.getInventory().setItem(8, new ItemStack(first.item(), first.count()));
                if (!Quests.check(player).isEmpty()) throw new AssertionError("Nexium's quest " + first.key() + " finished");
                player.getInventory().clearContent();
            });

            // The key opens it
            ctx.getInput().pressKey(StarseedSkiesClient.STAR_CHART);
            ctx.waitForScreen(ChartScreen.class);
            ctx.waitTicks(10);

            // One click lights the first star, the next claims its reward
            click(ctx, "start");
            ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.isLit("start"));
            ctx.takeScreenshot("chart_reward_waiting");
            click(ctx, "start");
            ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.isClaimed("start"));
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                int boneMeal = player.getInventory().countItem(Items.BONE_MEAL);
                if (boneMeal != 4) throw new AssertionError("claimed " + boneMeal + " bone meal");
                // Hand in up to where the approved picture was: nine stars lit, the Stonebloom next
                for (String id : new String[] {"chest", "plant", "logs", "planks", "crook", "seeds", "string", "stardust"}) {
                    player.getInventory().clearContent();
                    player.getInventory().add(new ItemStack(ModContent.STAR_LOG, 3));
                    player.getInventory().add(new ItemStack(Items.OAK_PLANKS, 4));
                    player.getInventory().add(new ItemStack(ModContent.WOODEN_CROOK));
                    player.getInventory().add(new ItemStack(ModContent.STAR_SAPLING, 4));
                    player.getInventory().add(new ItemStack(Items.STRING, 2));
                    player.getInventory().add(new ItemStack(ModContent.STARDUST, 4));
                    QuestProgress.Result result = QuestProgress.handIn(player, id);
                    if (result != QuestProgress.Result.DONE) throw new AssertionError(id + ": " + result);
                }
                player.getInventory().clearContent();
                ChartNetwork.send(player, false, "");
            });
            ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.isLit("stardust"));
            hover(ctx, "stonebloom");
            ctx.waitTicks(5);
            ctx.takeScreenshot("chart");

            // The key closes it again, and the item opens it
            ctx.getInput().pressKey(StarseedSkiesClient.STAR_CHART);
            ctx.waitFor(client -> client.gui.screen() == null);
            world.getServer().runCommand("tp @a 0 65 1 0 -60");
            world.getServer().runOnServer(server ->
                    server.getPlayerList().getPlayers().get(0).getInventory().setItem(0, new ItemStack(ModContent.STAR_CHART)));
            ctx.waitTicks(20);
            ctx.takeScreenshot("chart_item");
            ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            ctx.waitForScreen(ChartScreen.class);

            // The game's usual size, where the map no longer all fits
            ctx.getInput().resizeWindow(854, 480);
            ctx.waitTicks(20);
            ctx.takeScreenshot("chart_small_window");
            ctx.setScreen(() -> null);

            // Inside a world, menus have the world behind them, not the sky
            ctx.setScreen(() -> new OptionsScreen(null, Minecraft.getInstance().options));
            ctx.waitTicks(5);
            int skies = ctx.computeOnClient(client -> StarSky.timesDrawn());
            ctx.waitTicks(5);
            if (ctx.computeOnClient(client -> StarSky.timesDrawn()) != skies) throw new AssertionError("the sky is drawn inside a world");
            ctx.takeScreenshot("menu_in_world");
            ctx.setScreen(() -> null);
            save = world.getWorldSave();
        }

        // Leaving a world comes back to our own title screen
        ctx.runOnClient(client -> {
            if (!(client.gui.screen() instanceof StarseedTitleScreen)) throw new AssertionError("left to " + client.gui.screen());
        });

        // Progress is still there after leaving and coming back, and no second chart turns up
        try (TestSingleplayerContext again = save.open()) {
            ctx.waitTicks(40);
            again.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                if (QuestProgress.lit(player).size() != 9 || !QuestProgress.claimed(player).contains("start")) {
                    throw new AssertionError("after reloading: lit " + QuestProgress.lit(player) + ", claimed " + QuestProgress.claimed(player));
                }
                int charts = player.getInventory().countItem(ModContent.STAR_CHART);
                if (charts != 1) throw new AssertionError("came back with " + charts + " star charts");
            });
        }

        // In any other world the chart stays shut, however it is asked for, and nothing is taken or paid out
        try (TestSingleplayerContext other = ctx.worldBuilder().create()) {
            ctx.waitTicks(40);
            other.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                if (player.getInventory().countItem(ModContent.STAR_CHART) != 0) throw new AssertionError("given a star chart");
                player.getInventory().setItem(0, new ItemStack(ModContent.STAR_CHART));
            });
            ctx.waitTicks(20);
            ctx.getInput().pressKey(StarseedSkiesClient.STAR_CHART);
            ctx.waitTicks(20);
            ctx.runOnClient(client -> {
                if (client.gui.screen() != null) throw new AssertionError("the key opened " + client.gui.screen());
            });
            ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            ctx.waitTicks(20);
            ctx.runOnClient(client -> {
                if (client.gui.screen() != null) throw new AssertionError("the item opened " + client.gui.screen());
                // What the screen would send, sent without it
                ClientPlayNetworking.send(new ChartNetwork.Request(ChartNetwork.HAND_IN, "start"));
                ClientPlayNetworking.send(new ChartNetwork.Request(ChartNetwork.CLAIM, "start"));
            });
            ctx.waitTicks(20);
            other.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                if (!QuestProgress.lit(player).isEmpty()) throw new AssertionError("lit " + QuestProgress.lit(player));
                if (player.getInventory().countItem(Items.BONE_MEAL) != 0) throw new AssertionError("a reward was paid out");
            });
            ctx.takeScreenshot("chart_other_world");
        }
    }

    private static void hover(ClientGameTestContext ctx, String star) {
        int[] at = ctx.computeOnClient(client -> ((ChartScreen) client.gui.screen()).starInWindow(star));
        ctx.getInput().setCursorPos(at[0], at[1]);
    }

    private static void click(ClientGameTestContext ctx, String star) {
        hover(ctx, star);
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
    }
}
