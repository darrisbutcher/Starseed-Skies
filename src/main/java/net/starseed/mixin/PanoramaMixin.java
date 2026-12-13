package net.starseed.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.Panorama;
import net.starseed.client.StarSky;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the star sky wherever Minecraft would draw its turning panorama: menus and loading screens with no world behind them. */
@Mixin(Panorama.class)
public class PanoramaMixin {
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void starseed$sky(GuiGraphicsExtractor g, int width, int height, CallbackInfo ci) {
        if (Minecraft.getInstance().isDemo()) return; // the demo keeps Minecraft's own look, as on the title screen
        StarSky.draw(g, width, height);
        ci.cancel();
    }
}
