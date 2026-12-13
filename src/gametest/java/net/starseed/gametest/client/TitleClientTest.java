package net.starseed.gametest.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.CreditsAndAttributionScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.starseed.StarseedSkies;
import net.starseed.client.StarSky;
import net.starseed.client.StarseedTitleScreen;

/** The title screen and the menus behind it: what is shown, where the buttons go, the sky behind them and that it moves. */
public class TitleClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        ctx.getInput().resizeWindow(1280, 720);
        ctx.waitTicks(20);
        ctx.runOnClient(client -> expectOurs(client.gui.screen()));
        ctx.takeScreenshot("title");

        // The island bobs, at the pace of the panorama speed setting
        double speed = ctx.computeOnClient(client -> client.options.panoramaSpeed().get());
        ctx.runOnClient(client -> client.options.panoramaSpeed().set(1.0));
        Set<Integer> moving = heights(ctx);
        ctx.runOnClient(client -> client.options.panoramaSpeed().set(0.0));
        ctx.waitTicks(5);
        Set<Integer> stopped = heights(ctx);
        ctx.runOnClient(client -> client.options.panoramaSpeed().set(speed));
        if (moving.size() < 2) throw new AssertionError("the island did not move: " + moving);
        if (stopped.size() != 1) throw new AssertionError("the island moved with the speed at zero: " + stopped);

        ctx.clickScreenButton("screen.starseed_skies.title.new_world");
        ctx.waitForScreen(CreateWorldScreen.class);
        ctx.waitTicks(10);
        ctx.runOnClient(client -> {
            CreateWorldScreen create = (CreateWorldScreen) client.gui.screen();
            boolean picked = create.getUiState().getWorldType().preset().unwrapKey()
                    .map(key -> key.identifier().equals(StarseedSkies.id("starseed"))).orElse(false);
            if (!picked) throw new AssertionError("the world type is not Starseed Skies");
        });
        expectSky(ctx, "world setup");
        ctx.takeScreenshot("title_new_world");
        ctx.runOnClient(client -> client.gui.screen().onClose());
        ctx.waitTicks(5);
        ctx.runOnClient(client -> expectOurs(client.gui.screen()));

        // With the real mouse: the buttons have units of their own, so a click has to land where a button is drawn
        clickAndReturn(ctx, "menu.options", OptionsScreen.class);
        // With no worlds yet, Minecraft's world list moves straight on to world setup
        clickAndReturn(ctx, "menu.singleplayer", SelectWorldScreen.class, CreateWorldScreen.class);
        clickAndReturn(ctx, "menu.multiplayer", SafetyScreen.class);
        ctx.runOnClient(client -> client.options.skipMultiplayerWarning = true);
        clickAndReturn(ctx, "menu.multiplayer", JoinMultiplayerScreen.class);
        ctx.runOnClient(client -> client.options.skipMultiplayerWarning = false);
        clickAndReturn(ctx, "title.credits", CreditsAndAttributionScreen.class);
        expectSharpStars(ctx);

        // Both ways the game itself brings up a title screen
        ctx.runOnClient(client -> {
            expectOurs(client.gui.screen());
            client.gui.setScreen(new TitleScreen());
            expectOurs(client.gui.screen());
            client.gui.setScreen(null);
            expectOurs(client.gui.screen());
        });

        // The game's usual window, which is smaller than the art's layout
        ctx.getInput().resizeWindow(854, 480);
        ctx.waitTicks(20);
        ctx.takeScreenshot("title_small_window");
        ctx.getInput().resizeWindow(1280, 720);
        ctx.waitTicks(10);
    }

    /** Clicks a button where it is drawn, checks what opened, closes that and expects to be back. */
    private static void clickAndReturn(ClientGameTestContext ctx, String key, Class<?>... opens) {
        int[] at = ctx.computeOnClient(client -> ((StarseedTitleScreen) client.gui.screen()).inWindow(key));
        ctx.getInput().setCursorPos(at[0], at[1]);
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        ctx.waitTicks(20);
        ctx.runOnClient(client -> {
            Object screen = client.gui.screen();
            if (Stream.of(opens).noneMatch(type -> type.isInstance(screen))) throw new AssertionError(key + " opened " + screen);
        });
        expectSky(ctx, key);
        ctx.getInput().setCursorPos(1, 1);
        ctx.waitTicks(2);
        ctx.takeScreenshot("menu_" + ctx.computeOnClient(client -> client.gui.screen().getClass().getSimpleName()));
        ctx.runOnClient(client -> client.gui.screen().onClose());
        ctx.waitTicks(5);
        ctx.runOnClient(client -> expectOurs(client.gui.screen()));
    }

    /** The sky is being drawn behind whatever is showing now. */
    private static void expectSky(ClientGameTestContext ctx, String where) {
        int before = ctx.computeOnClient(client -> StarSky.timesDrawn());
        ctx.waitTicks(5);
        if (ctx.computeOnClient(client -> StarSky.timesDrawn()) == before) throw new AssertionError("no sky behind " + where);
    }

    /** The stars stay sharp whatever Menu Background Blur says: with the sky held still, a menu looks the same at both ends of it. */
    private static void expectSharpStars(ClientGameTestContext ctx) {
        double speed = ctx.computeOnClient(client -> client.options.panoramaSpeed().get());
        int blur = ctx.computeOnClient(client -> client.options.menuBackgroundBlurriness().get());
        ctx.runOnClient(client -> client.options.panoramaSpeed().set(0.0));
        ctx.clickScreenButton("menu.options");
        ctx.waitForScreen(OptionsScreen.class);
        ctx.getInput().setCursorPos(1, 1);
        Path without = atBlur(ctx, 0, "menu_blur_off");
        Path full = atBlur(ctx, 10, "menu_blur_full");
        ctx.runOnClient(client -> {
            client.options.menuBackgroundBlurriness().set(blur);
            client.options.panoramaSpeed().set(speed);
            client.gui.screen().onClose();
        });
        ctx.waitTicks(5);
        try {
            if (Files.mismatch(without, full) != -1) throw new AssertionError("Menu Background Blur changed " + without + " into " + full);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Path atBlur(ClientGameTestContext ctx, int blur, String name) {
        ctx.runOnClient(client -> client.options.menuBackgroundBlurriness().set(blur));
        ctx.waitTicks(10);
        return ctx.takeScreenshot(name);
    }

    private static void expectOurs(Object screen) {
        if (!(screen instanceof StarseedTitleScreen)) throw new AssertionError("not the Starseed Skies title screen: " + screen);
    }

    /** Where the island is drawn, looked at over a few seconds. */
    private static Set<Integer> heights(ClientGameTestContext ctx) {
        Set<Integer> heights = new HashSet<>();
        for (int i = 0; i < 12; i++) {
            ctx.waitTicks(5);
            heights.add(ctx.computeOnClient(client -> ((StarseedTitleScreen) client.gui.screen()).islandTop()));
        }
        return heights;
    }
}
