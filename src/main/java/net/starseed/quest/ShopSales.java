package net.starseed.quest;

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
        if (!ChartItems.roomAfter(inventory, Shop.STARDUST, ware.price(), goods, ware.count())) return QuestProgress.Result.NO_ROOM;
        ChartItems.take(inventory, Shop.STARDUST, ware.price());
        for (int given = ware.count(); given > 0; given -= goods.getMaxStackSize()) {
            inventory.add(goods.copyWithCount(Math.min(given, goods.getMaxStackSize())));
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.0F);
        return QuestProgress.Result.DONE;
    }

    private ShopSales() {}
}
