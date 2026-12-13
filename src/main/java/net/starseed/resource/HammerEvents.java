package net.starseed.resource;

import java.util.Map;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.starseed.ModContent;

/** A hammer breaks a block into the next finer one: stone, cobblestone, gravel, sand, clay; and soul sand into soul soil. */
public final class HammerEvents {
    private static final Map<Block, Block> CRUSHES = Map.of(
            Blocks.STONE, Blocks.COBBLESTONE,
            Blocks.COBBLESTONE, Blocks.GRAVEL,
            Blocks.GRAVEL, Blocks.SAND,
            Blocks.SAND, Blocks.CLAY,
            Blocks.SOUL_SAND, Blocks.SOUL_SOIL);

    public static boolean isHammer(ItemStack stack) {
        return stack.is(ModContent.WOODEN_HAMMER) || stack.is(ModContent.STONE_HAMMER);
    }

    public static void register() {
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
            ItemStack tool = player.getMainHandItem();
            Block result = CRUSHES.get(state.getBlock());
            if (result == null || player.isCreative() || !isHammer(tool)) return true;
            level.destroyBlock(pos, false, player);
            Block.popResource(level, pos, new ItemStack(result));
            tool.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
            return false;
        });
    }

    private HammerEvents() {}
}
