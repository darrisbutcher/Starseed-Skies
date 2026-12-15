package net.starseed.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.starseed.ModContent;
import net.starseed.StarseedSkies;
import net.starseed.resource.SieveBlock;

/** Eight notches under the crosshair while a loaded sieve is looked at, one lit for each eighth of the way through its block. */
public final class SieveBar {
    private static final int EDGE = 0xFF6E5FA8, HOLLOW = 0xFF120E24, TEAL = 0xFF2FD6CF;
    private static final int NOTCH = 5, TALL = 3, BELOW = 18;

    static void register() {
        HudElementRegistry.addLast(StarseedSkies.id("sieve_bar"), SieveBar::draw);
    }

    /** How many notches to light for what is under the crosshair, or -1 for no bar. */
    public static int lit(Minecraft client) {
        if (client.level == null || !(client.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return -1;
        BlockState state = client.level.getBlockState(hit.getBlockPos());
        if (!state.is(ModContent.SIEVE) || state.getValue(SieveBlock.LOAD) == SieveBlock.Load.EMPTY) return -1;
        return state.getValue(SieveBlock.PROGRESS);
    }

    private static void draw(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft client = Minecraft.getInstance();
        if (client.gui.hud.isHidden() || client.getDebugOverlay().showDebugScreen()) return;
        int lit = lit(client);
        if (lit < 0) return;
        int width = SieveBlock.CLICKS * (NOTCH + 1) + 1;
        int x = (g.guiWidth() - width) / 2, y = g.guiHeight() / 2 + BELOW;
        g.fill(x, y, x + width, y + TALL + 2, EDGE);
        for (int i = 0; i < SieveBlock.CLICKS; i++) {
            int left = x + 1 + i * (NOTCH + 1);
            g.fill(left, y + 1, left + NOTCH, y + 1 + TALL, i < lit ? TEAL : HOLLOW);
        }
    }

    private SieveBar() {}
}
