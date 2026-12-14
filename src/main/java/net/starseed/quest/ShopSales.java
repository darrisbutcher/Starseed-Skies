package net.starseed.quest;

import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Sells the {@link Shop}'s wares: the server takes the stardust and gives the thing, or does neither. */
public final class ShopSales {
    public static QuestProgress.Result buy(ServerPlayer player, String item) {
        Shop.Ware ware = Shop.find(item);
        if (ware == null) return QuestProgress.Result.UNKNOWN;
        Inventory inventory = player.getInventory();
        if (ChartItems.held(inventory, Shop.STARDUST) < ware.price()) return QuestProgress.Result.NOT_ENOUGH;
        ItemStack goods = new ItemStack(ChartItems.of(ware.item()));
        if (!fits(inventory, goods, ware)) return QuestProgress.Result.NO_ROOM;
        int left = ware.price();
        for (int slot = 0; slot < inventory.getContainerSize() && left > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!ChartItems.matches(stack, Shop.STARDUST)) continue;
            int taken = Math.min(left, stack.getCount());
            stack.shrink(taken);
            left -= taken;
        }
        for (int given = ware.count(); given > 0; given -= goods.getMaxStackSize()) {
            inventory.add(goods.copyWithCount(Math.min(given, goods.getMaxStackSize())));
        }
        inventory.setChanged();
        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.0F);
        return QuestProgress.Result.DONE;
    }

    /** Whether the main inventory can take the goods once the stardust for them is gone, which may free slots. */
    private static boolean fits(Inventory inventory, ItemStack goods, Shop.Ware ware) {
        List<ItemStack> main = inventory.getNonEquipmentItems();
        int left = ware.price(), room = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            boolean empty = stack.isEmpty();
            if (left > 0 && ChartItems.matches(stack, Shop.STARDUST)) {
                int taken = Math.min(left, stack.getCount());
                left -= taken;
                empty = taken == stack.getCount();
            }
            if (slot >= main.size()) continue;
            if (empty) room += goods.getMaxStackSize();
            else if (ItemStack.isSameItemSameComponents(stack, goods)) room += goods.getMaxStackSize() - stack.getCount();
        }
        return room >= ware.count();
    }

    private ShopSales() {}
}
