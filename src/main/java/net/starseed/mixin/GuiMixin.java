package net.starseed.mixin;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.starseed.client.StarseedTitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Puts the Starseed Skies title screen wherever Minecraft's would appear. */
@Mixin(Gui.class)
public class GuiMixin {
    /** A title screen someone made and asked to show. Screens that extend it, ours included, are left alone. */
    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen starseed$titleGiven(Screen screen) {
        return screen != null && screen.getClass() == TitleScreen.class ? StarseedTitleScreen.insteadOf((TitleScreen) screen) : screen;
    }

    /** The one the game makes itself when a screen closes and there is no world to go back to. */
    @Redirect(method = "setScreen", at = @At(value = "NEW", target = "()Lnet/minecraft/client/gui/screens/TitleScreen;"))
    private TitleScreen starseed$titleMade() {
        return StarseedTitleScreen.insteadOf(new TitleScreen());
    }
}
