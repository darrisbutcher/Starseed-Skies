package net.starseed.resource;

import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.starseed.ModContent;

/**
 * A hammer breaks a block into the next finer one: stone, cobblestone, gravel, sand, clay; and soul sand into soul soil. Nexium's
 * compressed blocks go the same way, each into the next one as tightly pressed, and wear the hammer no more than one block does.
 */
public final class HammerEvents {
    private static final Map<Block, Block> CRUSHES = Map.of(
            Blocks.STONE, Blocks.COBBLESTONE,
            Blocks.COBBLESTONE, Blocks.GRAVEL,
            Blocks.GRAVEL, Blocks.SAND,
            Blocks.SAND, Blocks.CLAY,
            Blocks.SOUL_SAND, Blocks.SOUL_SOIL);
    /** How Nexium's names for a block say how tightly it is pressed: nine, 81 and 729 of it. */
    private static final String[] PRESSED = {"compressed_", "double_compressed_", "triple_compressed_"};
    /** By name, because Nexium may not have registered its blocks when this class loads. */
    private static final Map<Identifier, Identifier> CRUSHES_PRESSED = pressed();

    public static boolean isHammer(ItemStack stack) {
        return stack.is(ModContent.WOODEN_HAMMER) || stack.is(ModContent.STONE_HAMMER);
    }

    /** What a hammer makes of a block, or null if it only breaks it. */
    public static Block crushed(Block block) {
        Block plain = CRUSHES.get(block);
        if (plain != null) return plain;
        Identifier finer = CRUSHES_PRESSED.get(BuiltInRegistries.BLOCK.getKey(block));
        return finer == null ? null : BuiltInRegistries.BLOCK.getValue(finer);
    }

    private static Map<Identifier, Identifier> pressed() {
        Map<Identifier, Identifier> all = new HashMap<>();
        CRUSHES.forEach((from, to) -> {
            for (String press : PRESSED) all.put(nexium(press, from), nexium(press, to));
        });
        return all;
    }

    private static Identifier nexium(String press, Block block) {
        return Identifier.fromNamespaceAndPath("nexium", press + BuiltInRegistries.BLOCK.getKey(block).getPath());
    }

    public static void register() {
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
            ItemStack tool = player.getMainHandItem();
            if (player.isCreative() || !isHammer(tool)) return true;
            Block result = crushed(state.getBlock());
            if (result == null) return true;
            level.destroyBlock(pos, false, player);
            Block.popResource(level, pos, new ItemStack(result));
            tool.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
            return false;
        });
    }

    private HammerEvents() {}
}
