package net.starseed.quest;

import com.mojang.serialization.Codec;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.starseed.StarseedSkies;

/** Which stars each player has lit and claimed. Saved on the player and kept through death. */
public final class QuestProgress {
    public enum Result { DONE, ALREADY, LOCKED, NOT_ENOUGH, NO_ROOM, UNKNOWN }

    private static final AttachmentType<List<String>> LIT = AttachmentRegistry.create(StarseedSkies.id("stars_lit"),
            builder -> builder.persistent(Codec.STRING.listOf()).copyOnDeath());
    private static final AttachmentType<List<String>> CLAIMED = AttachmentRegistry.create(StarseedSkies.id("stars_claimed"),
            builder -> builder.persistent(Codec.STRING.listOf()).copyOnDeath());

    public static Set<String> lit(ServerPlayer player) {
        return new LinkedHashSet<>(player.getAttachedOrElse(LIT, List.of()));
    }

    public static Set<String> claimed(ServerPlayer player) {
        return new LinkedHashSet<>(player.getAttachedOrElse(CLAIMED, List.of()));
    }

    /** Takes what the star asks for out of the player's inventory and lights it. Takes nothing unless there is enough. */
    public static Result handIn(ServerPlayer player, String id) {
        Chart.Quest quest = Chart.find(id);
        if (quest == null) return Result.UNKNOWN;
        Set<String> lit = lit(player);
        if (lit.contains(id)) return Result.ALREADY;
        if (!Chart.open(quest, lit)) return Result.LOCKED;
        if (quest.needs() != null) {
            Inventory inventory = player.getInventory();
            if (ChartItems.held(inventory, quest.needs()) < quest.count()) return Result.NOT_ENOUGH;
            int left = quest.count();
            for (int slot = 0; slot < inventory.getContainerSize() && left > 0; slot++) {
                ItemStack stack = inventory.getItem(slot);
                if (!ChartItems.matches(stack, quest.needs())) continue;
                int taken = Math.min(left, stack.getCount());
                stack.shrink(taken);
                left -= taken;
            }
            inventory.setChanged();
        }
        lit.add(id);
        player.setAttached(LIT, List.copyOf(lit));
        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.0F);
        return Result.DONE;
    }

    /**
     * Gives a lit star's reward, once, along with its relic if it has one. It all stays waiting if the inventory cannot hold it. A relic
     * that is gone before it was used can be had again, as can one for a star claimed before relics existed.
     */
    public static Result claim(ServerPlayer player, String id) {
        Chart.Quest quest = Chart.find(id);
        if (quest == null) return Result.UNKNOWN;
        Set<String> lit = lit(player);
        if (!lit.contains(id)) return Result.LOCKED;
        Set<String> claimed = claimed(player);
        boolean first = !claimed.contains(id);
        Inventory inventory = player.getInventory();
        if (!first && !(Chart.owesRelic(quest, lit, claimed) && ChartItems.held(inventory, quest.relic()) == 0)) return Result.ALREADY;
        ItemStack reward = new ItemStack(ChartItems.of(quest.reward()));
        int count = first ? quest.rewardCount() : 0;
        if (!fits(inventory, reward, count, quest.relic() != null)) return Result.NO_ROOM;
        for (int left = count; left > 0; left -= reward.getMaxStackSize()) {
            inventory.add(reward.copyWithCount(Math.min(left, reward.getMaxStackSize())));
        }
        if (quest.relic() != null) inventory.add(new ItemStack(ChartItems.of(quest.relic())));
        claimed.add(id);
        player.setAttached(CLAIMED, List.copyOf(claimed));
        return Result.DONE;
    }

    /** Whether the main inventory can take {@code count} of {@code reward} and, with a relic, one more in a slot of its own. */
    private static boolean fits(Inventory inventory, ItemStack reward, int count, boolean relic) {
        int room = 0, empty = 0;
        for (ItemStack stack : inventory.getNonEquipmentItems()) {
            if (stack.isEmpty()) empty++;
            else if (ItemStack.isSameItemSameComponents(stack, reward)) room += stack.getMaxStackSize() - stack.getCount();
        }
        if (relic && empty-- == 0) return false;
        return room + empty * reward.getMaxStackSize() >= count;
    }
    private QuestProgress() {}
}
