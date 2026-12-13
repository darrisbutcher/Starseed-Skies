package net.starseed.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.AgeableWaterCreature;
import net.minecraft.world.entity.animal.fish.WaterAnimal;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.starseed.island.SkyStart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Minecraft lets fish and squid appear only just under the sea, and a flat world's sea is at the very bottom of it. In the
 * Star Sea they appear in any water three deep, at whatever height a player built it. Fish and squid each have their own
 * copy of the rule.
 */
@Mixin({WaterAnimal.class, AgeableWaterCreature.class})
public class SurfaceWaterSpawnMixin {
    @Inject(method = {"checkSurfaceWaterAnimalSpawnRules", "checkSurfaceAgeableWaterCreatureSpawnRules"}, at = @At("HEAD"),
            cancellable = true)
    private static void starseed_skies$anyHeight(EntityType<?> type, LevelAccessor level, EntitySpawnReason reason, BlockPos pos,
            RandomSource random, CallbackInfoReturnable<Boolean> info) {
        if (!level.getBiome(pos).is(SkyStart.STARSEA)) return;
        info.setReturnValue(level.getFluidState(pos.below()).is(FluidTags.WATER) && level.getBlockState(pos.above()).is(Blocks.WATER));
    }
}
