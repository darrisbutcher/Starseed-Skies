package net.starseed.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.starseed.StarseedSkies;

/** The drifting star sky behind the title screen, and behind every other screen that would show Minecraft's turning panorama. */
public final class StarSky {
    private static final Identifier TEXTURE = StarseedSkies.id("textures/gui/title/sky.png");
    private static final int WIDTH = 1280, HEIGHT = 720;

    /** Seconds of drifting so far, kept between screens so the picture carries on where it was. */
    private static double drifted;
    private static long lastFrame;
    private static int drawn;

    private StarSky() {
    }

    /** How many times the sky has been drawn. For tests. */
    public static int timesDrawn() {
        return drawn;
    }

    /**
     * Covers a window of this size, given in GUI units. It goes in the same layer that Menu Background Blur starts at, so the blur does not
     * reach it and the stars stay sharp.
     */
    public static void draw(GuiGraphicsExtractor g, int width, int height) {
        drawn++;
        int gui = (int) Minecraft.getInstance().getWindow().getGuiScale();
        int right = width * gui, bottom = height * gui; // the window in screen pixels
        // The size the title screen's art is drawn at, or bigger if it takes that to cover the window with room to drift
        int scale = Math.max(1, Math.min(right / 640, bottom / 360));
        scale = Math.max(scale, Math.max(Math.ceilDiv(right, WIDTH - 32), Math.ceilDiv(bottom, HEIGHT - 32)));
        double t = drift();
        int x = (right - WIDTH * scale) / 2 + sway(t, 96, 12, scale);
        int y = (bottom - HEIGHT * scale) / 2 + sway(t, 72, 6, scale);
        g.pose().pushMatrix();
        g.pose().scale(1.0F / gui, 1.0F / gui); // from here on, screen pixels
        g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x, y, 0, 0, WIDTH * scale, HEIGHT * scale, WIDTH, HEIGHT, WIDTH, HEIGHT);
        g.pose().popMatrix();
    }

    /** How far a layer has swung: {@code amplitude} art pixels either way, once every {@code period} seconds. */
    static int sway(double seconds, double period, double amplitude, int scale) {
        return (int) Math.round(Math.sin(seconds * 2 * Math.PI / period) * amplitude * scale);
    }

    /** Seconds of drifting so far, at the pace of the panorama speed in Accessibility Settings. */
    static double drift() {
        long now = Util.getMillis();
        // A long gap means nothing was drifting, so it is not counted
        if (lastFrame != 0) drifted += Math.min(now - lastFrame, 100) / 1000.0 * Minecraft.getInstance().options.panoramaSpeed().get();
        lastFrame = now;
        return drifted;
    }
}
