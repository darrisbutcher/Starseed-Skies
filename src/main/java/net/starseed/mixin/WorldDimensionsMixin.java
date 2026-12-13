package net.starseed.mixin;

import com.mojang.serialization.Lifecycle;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.starseed.world.VoidNetherGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Minecraft calls a world "experimental" if its Nether has any generator but its own, and warns before every load. The void Nether is
 * how a Starseed world is meant to be, so it counts as settled.
 */
@Mixin(WorldDimensions.class)
public class WorldDimensionsMixin {
    @Inject(method = "checkStability", at = @At("HEAD"), cancellable = true)
    private static void starseed$voidNether(ResourceKey<LevelStem> key, LevelStem stem, CallbackInfoReturnable<Lifecycle> info) {
        if (stem.generator() instanceof VoidNetherGenerator) info.setReturnValue(Lifecycle.stable());
    }
}
