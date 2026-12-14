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

    /** Takes up to {@code count} of {@code needs} out of the inventory. */
    public static void take(Inventory inventory, String needs, int count) {
        int left = count;
        for (int slot = 0; slot < inventory.getContainerSize() && left > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!matches(stack, needs)) continue;
            int taken = Math.min(left, stack.getCount());
            stack.shrink(taken);
            left -= taken;
        }
        inventory.setChanged();
    }

    /**
     * Whether the main inventory can take {@code count} of {@code goods} once {@code price} of {@code paid} are gone, which may free
     * slots.
     */
    public static boolean roomAfter(Inventory inventory, String paid, int price, ItemStack goods, int count) {
        int main = inventory.getNonEquipmentItems().size(), left = price, room = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            boolean empty = stack.isEmpty();
            if (left > 0 && matches(stack, paid)) {
                int taken = Math.min(left, stack.getCount());
                left -= taken;
                empty = taken == stack.getCount();
            }
            if (slot >= main) continue;
            if (empty) room += goods.getMaxStackSize();
            else if (ItemStack.isSameItemSameComponents(stack, goods)) room += goods.getMaxStackSize() - stack.getCount();
        }
        return room >= count;
    }

    private ChartItems() {}
}
