package net.starseed.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.starseed.StarseedSkies;
import net.starseed.quest.FortressFinder;
import net.starseed.quest.FortressWay;

/**
 * The way to the nearest fortress: asked of the server as the player moves, shown on the two stars that need one and, while one of them is
 * pinned, in the corner of the screen.
 */
public final class FortressHint {
    /** Asked again once the player has gone this far, and never more than once a second. */
    private static final int AGAIN_AFTER = 32, WAIT = 20;
    private static final int PANEL = 0xE1100A26, EDGE = 0xFF6B5AA8, PEACH = 0xFFFFB38A, WHITE = 0xFFF4EFFF;
    private static final Identifier ARROW = StarseedSkies.id("textures/gui/fortress_arrow.png");

    private static FortressFinder.Answer answer;
    private static boolean asked;
    private static double askedX, askedZ;
    private static int ticks, askedAt;

    /** How the nearest fortress lies from the player: whether there is one at all, how far, and how far to turn to face it. */
    public record Way(boolean found, int blocks, float turn) {}

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> ticks++);
        ClientPlayNetworking.registerGlobalReceiver(FortressFinder.Answer.TYPE, (received, context) -> answer = received);
        // What was learned in one world says nothing about the next, and a pin should not follow the player there
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            answer = null;
            asked = false;
            ChartScreen.unpin();
        });
        HudElementRegistry.addLast(StarseedSkies.id("fortress_hint"), FortressHint::corner);
    }

    /** The way from where the player is, or null outside the Nether and until the server has answered. */
    public static Way way(float partialTick) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.level == null || client.level.dimension() != Level.NETHER) return null;
        ask(client.player);
        if (answer == null) return null;
        Vec3 at = client.player.getPosition(partialTick);
        double dx = answer.x() + 0.5 - at.x, dz = answer.z() + 0.5 - at.z;
        return new Way(answer.found(), FortressWay.blocks(dx, dz), FortressWay.turn(dx, dz, client.player.getViewYRot(partialTick)));
    }

    private static void ask(LocalPlayer player) {
        boolean near = answer != null && Math.hypot(player.getX() - askedX, player.getZ() - askedZ) < AGAIN_AFTER;
        if (asked && (near || ticks - askedAt < WAIT)) return;
        asked = true;
        askedAt = ticks;
        askedX = player.getX();
        askedZ = player.getZ();
        ClientPlayNetworking.send(new FortressFinder.Ask());
    }

    /** The arrow, pointing up when nothing has to be turned. */
    static void arrow(GuiGraphicsExtractor g, int x, int y, int size, float turn) {
        g.pose().pushMatrix();
        g.pose().translate(x + size / 2f, y + size / 2f);
        g.pose().rotate((float) Math.toRadians(turn));
        g.pose().translate(-size / 2f, -size / 2f);
        g.blit(RenderPipelines.GUI_TEXTURED, ARROW, 0, 0, 0, 0, size, size, 16, 16, 16, 16);
        g.pose().popMatrix();
    }

    /** The top left corner of the screen, while a star that needs a fortress is pinned. */
    private static void corner(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft client = Minecraft.getInstance();
        if (!ChartScreen.fortressPinned() || client.gui.hud.isHidden() || client.getDebugOverlay().showDebugScreen()) return;
        Way way = way(delta.getGameTimeDeltaPartialTick(false));
        if (way == null || !way.found()) return;
        Component title = Component.translatable("hud.starseed_skies.fortress");
        Component distance = Component.translatable("hud.starseed_skies.fortress_blocks", way.blocks());
        int width = Math.max(92, 35 + Math.max(client.font.width(title), client.font.width(distance)));
        g.fill(4, 4, 4 + width, 34, EDGE);
        g.fill(5, 5, 3 + width, 33, PANEL);
        arrow(g, 11, 11, 16, way.turn());
        g.text(client.font, title, 33, 10, PEACH, true);
        g.text(client.font, distance, 33, 21, WHITE, true);
    }

    private FortressHint() {}
}
