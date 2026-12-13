package net.starseed.client;

import static net.starseed.client.StarSky.sway;

import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlainTextButton;
import net.minecraft.client.gui.screens.CreditsAndAttributionScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.starseed.StarseedSkies;

/**
 * The Starseed Skies main menu, shown wherever Minecraft would show its own. The sky, planet and island drift slowly, at the pace set by
 * the panorama speed in Accessibility Settings.
 *
 * <p>It is a {@link TitleScreen} so that the game and other mods still treat it as one, but none of that screen's drawing or buttons is used.
 */
public class StarseedTitleScreen extends TitleScreen {
    private static final int TEAL = 0xFF2FD6CF, PEACH = 0xFFFFB38A, WHITE = 0xFFF4EFFF, GREY = 0xFF8A84A8, EDGE = 0xFF6B5AA8;
    // Where things are in the art, which tools/GenTitlePreviews.java draws on a 640 by 360 layout and prints the bounds of
    private static final int ART_W = 640, ART_H = 360, LOGO_TOP = 25, LOGO_BOTTOM = 163, ISLAND_RIGHT = 180,
            PLANET_LEFT = 462, PLANET_RIGHT = 634;
    private static final int WIDTH = 200;
    private static final Identifier PLANET = texture("planet"), ISLAND = texture("island"), LOGO = texture("logo");

    /**
     * Screen pixels to an art pixel, and to a unit of the buttons and text. Both are whole numbers, so the pixels stay even. The buttons
     * follow the GUI Scale setting up to the size they were drawn at, as the star chart does, so that they do not crowd the art.
     */
    private int art, unit;
    /** GUI units to one of those units, and the window measured in them. */
    private float zoom;
    private int w, h;
    private int logoTop, taglineTop, islandTop;
    private Button multiplayer;
    private Component multiplayerOff;

    /** What to show instead of Minecraft's title screen. The demo keeps its own. */
    public static TitleScreen insteadOf(TitleScreen vanilla) {
        return Minecraft.getInstance().isDemo() ? vanilla : new StarseedTitleScreen();
    }

    /** Where the island was last drawn, down the window in screen pixels. For tests. */
    public int islandTop() {
        return islandTop;
    }

    /** The middle of the button with this translation key, in window pixels. For tests. */
    public int[] inWindow(String key) {
        String label = Component.translatable(key).getString();
        AbstractWidget widget = Screens.getWidgets(this).stream().filter(found -> found.getMessage().getString().equals(label))
                .findFirst().orElseThrow();
        return new int[] {(widget.getX() + widget.getWidth() / 2) * unit, (widget.getY() + widget.getHeight() / 2) * unit};
    }

    private static Identifier texture(String name) {
        return StarseedSkies.id("textures/gui/title/" + name + ".png");
    }

    private static Component words(String key) {
        return Component.translatable("screen.starseed_skies.title." + key);
    }

    // ---- layout, in units of its own

    @Override
    protected void init() {
        // Not TitleScreen's init: these buttons replace all of its own
        int gui = (int) minecraft.getWindow().getGuiScale();
        art = Math.max(1, Math.min(width * gui / ART_W, height * gui / ART_H));
        while (art > 1 && contentHeight(Math.min(gui, Math.max(art, 2))) + 14 > height * gui / Math.min(gui, Math.max(art, 2))) art--;
        unit = Math.min(gui, Math.max(art, 2));
        zoom = (float) unit / gui;
        w = width * gui / unit;
        h = height * gui / unit;
        logoTop = Math.max(2, Math.min(h - contentHeight(unit) - 12, h * LOGO_TOP / ART_H));
        taglineTop = logoTop + logoHeight(unit) + 5;

        int x = w / 2 - WIDTH / 2, y = taglineTop + 20;
        addRenderableWidget(new MenuButton(x, y, WIDTH, words("new_world"), PEACH, this::newStarseedWorld));
        addRenderableWidget(new MenuButton(x, y + 24, WIDTH, Component.translatable("menu.singleplayer"), EDGE,
                () -> open(new SelectWorldScreen(this))));
        multiplayer = addRenderableWidget(new MenuButton(x, y + 48, WIDTH, Component.translatable("menu.multiplayer"), EDGE,
                () -> open(minecraft.options.skipMultiplayerWarning ? new JoinMultiplayerScreen(this) : new SafetyScreen(this))));
        multiplayerOff = multiplayerOff();
        multiplayer.active = multiplayerOff == null;
        addRenderableWidget(new MenuButton(x, y + 78, 97, Component.translatable("menu.options"), EDGE,
                () -> open(new OptionsScreen(this, minecraft.options))));
        addRenderableWidget(new MenuButton(x + 103, y + 78, 97, Component.translatable("menu.quit"), EDGE, minecraft::stop));

        Component credits = Component.translatable("title.credits").withColor(GREY & 0xFFFFFF);
        int length = font.width(credits);
        addRenderableWidget(new PlainTextButton(w - length - 4, h - 12, length, 10, credits,
                button -> open(new CreditsAndAttributionScreen(this)), font));
    }

    private int logoHeight(int unit) {
        return (LOGO_BOTTOM - LOGO_TOP) * art / unit;
    }

    /** The logo, the line under it and the buttons. */
    private int contentHeight(int unit) {
        return logoHeight(unit) + 123;
    }

    /** A click as the buttons see it, in this screen's units. */
    private MouseButtonEvent inUnits(MouseButtonEvent event) {
        return new MouseButtonEvent(event.x() / zoom, event.y() / zoom, event.buttonInfo());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return super.mouseClicked(inUnits(event), doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return super.mouseReleased(inUnits(event));
    }

    private void open(Screen screen) {
        minecraft.gui.setScreen(screen);
    }

    /** Why this account may not play online, or null if it may. The same reasons Minecraft's menu gives. */
    private Component multiplayerOff() {
        if (minecraft.allowsMultiplayer()) return null;
        if (minecraft.isNameBanned()) return Component.translatable("title.multiplayer.disabled.banned.name");
        var ban = minecraft.multiplayerBan();
        if (ban == null) return Component.translatable("title.multiplayer.disabled");
        return Component.translatable("title.multiplayer.disabled.banned." + (ban.expires() != null ? "temporary" : "permanent"));
    }

    /** Minecraft's world setup, with the Starseed Skies world type already picked. */
    private void newStarseedWorld() {
        CreateWorldScreen.openFresh(minecraft, () -> open(this));
        if (minecraft.gui.screen() instanceof CreateWorldScreen create) {
            WorldCreationUiState state = create.getUiState();
            state.getNormalPresetList().stream()
                    .filter(entry -> entry.preset() != null && entry.preset().unwrapKey()
                            .map(key -> key.identifier().equals(StarseedSkies.id("starseed"))).orElse(false))
                    .findFirst()
                    .ifPresent(state::setWorldType);
        }
    }

    // ---- drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        int gui = (int) minecraft.getWindow().getGuiScale();
        int right = width * gui, bottom = height * gui; // the window in screen pixels
        StarSky.draw(g, width, height);
        double t = StarSky.drift();
        g.pose().pushMatrix();
        g.pose().scale(1.0F / gui, 1.0F / gui); // from here on, screen pixels

        // The planet keeps to the right and the island to the bottom left, both moved outwards if the buttons would cover them
        int planetX = right - ART_W * art;
        int buttonsRight = (w / 2 + WIDTH / 2 + 4) * unit;
        planetX += Math.clamp(buttonsRight - (planetX + PLANET_LEFT * art), 0, (ART_W - PLANET_RIGHT) * art);
        draw(g, PLANET, planetX + sway(t, 53, 4, art), (bottom - ART_H * art) / 2 + sway(t, 41, 3, art), ART_W, ART_H, art);

        int buttonsLeft = (w / 2 - WIDTH / 2 - 4) * unit;
        int islandX = Math.clamp(buttonsLeft - ISLAND_RIGHT * art, -40 * art, 0);
        // Where the text is drawn bigger than the art, the island moves up out of the way of the version line
        islandTop = bottom - ART_H * art - 14 * (unit - art) + sway(t, 9, 3, art);
        draw(g, ISLAND, islandX + sway(t, 23, 1.5, art), islandTop, ART_W, ART_H, art);

        draw(g, LOGO, right / 2 - ART_W / 2 * art, logoTop * unit - LOGO_TOP * art, ART_W, ART_H, art);
        g.pose().popMatrix();
    }

    private static void draw(GuiGraphicsExtractor g, Identifier texture, int x, int y, int width, int height, int scale) {
        g.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0, 0, width * scale, height * scale, width, height, width, height);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        // Not TitleScreen's drawing: the two lines of text, then the buttons, and any that another mod has added
        int x = (int) (mouseX / zoom), y = (int) (mouseY / zoom);
        g.pose().pushMatrix();
        g.pose().scale(zoom, zoom);
        g.centeredText(font, words("tagline"), w / 2, taglineTop, PEACH);
        String version = FabricLoader.getInstance().getModContainer(StarseedSkies.MOD_ID)
                .map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse("");
        g.text(font, "Starseed Skies " + version, 4, h - 12, GREY, true);
        for (AbstractWidget widget : Screens.getWidgets(this)) widget.extractRenderState(g, x, y, partialTick);
        g.pose().popMatrix();
        if (multiplayerOff != null && multiplayer.isHovered()) g.setTooltipForNextFrame(font, multiplayerOff, mouseX, mouseY);
    }

    /** A dark panel with a coloured edge, as in the star chart. */
    private static class MenuButton extends Button {
        private final int edge;

        MenuButton(int x, int y, int width, Component label, int edge, Runnable action) {
            super(x, y, width, 20, label, button -> action.run(), DEFAULT_NARRATION);
            this.edge = edge;
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
            boolean picked = active && isHoveredOrFocused();
            g.fill(getX(), getY(), getRight(), getBottom(), picked ? TEAL : edge);
            g.fill(getX() + 1, getY() + 1, getRight() - 1, getBottom() - 1, picked ? 0xF0231A4A : 0xE1100A26);
            g.fill(getX() + 2, getY() + 1, getRight() - 2, getY() + 2, 0x782FD6CF);
            g.centeredText(Minecraft.getInstance().font, getMessage(), getX() + getWidth() / 2, getY() + 6, active ? WHITE : GREY);
        }
    }
}
