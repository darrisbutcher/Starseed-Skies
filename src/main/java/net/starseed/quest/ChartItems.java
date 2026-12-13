package net.starseed.quest;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Turns the ids in {@link Chart} into items, and counts them in an inventory. Used by the server and the screen. */
public final class ChartItems {
    public static Item of(String id) {
        return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
    }

    /** {@code needs} is an item id, or a tag with a leading #. */
    public static boolean matches(ItemStack stack, String needs) {
        if (stack.isEmpty()) return false;
        if (needs.startsWith("#")) return stack.is(TagKey.create(Registries.ITEM, Identifier.parse(needs.substring(1))));
        return stack.is(of(needs));
    }

    public static int held(Inventory inventory, String needs) {
        int count = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (matches(stack, needs)) count += stack.getCount();
        }
        return count;
    }

    private ChartItems() {}
}
