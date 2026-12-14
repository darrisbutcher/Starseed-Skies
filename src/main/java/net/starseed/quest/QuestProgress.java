package net.starseed.quest;

import com.mojang.serialization.Codec;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.starseed.ModContent;
import net.starseed.StarseedSkies;
import net.starseed.island.SkyStart;

/** Which stars each player has lit and claimed. Saved on the player and kept through death. */
public final class QuestProgress {
    public enum Result { DONE, ALREADY, LOCKED, NOT_ENOUGH, NO_ROOM, UNKNOWN }

    private static final AttachmentType<List<String>> LIT = AttachmentRegistry.create(StarseedSkies.id("stars_lit"),
            builder -> builder.persistent(Codec.STRING.listOf()).copyOnDeath());
    private static final AttachmentType<List<String>> CLAIMED = AttachmentRegistry.create(StarseedSkies.id("stars_claimed"),
            builder -> builder.persistent(Codec.STRING.listOf()).copyOnDeath());

    /**
     * Called as the mod starts, so that the two lists above are known by then: Fabric throws away saved data whose kind it has not
     * heard of when it reads a player, and nothing else here runs before that.
     */
    public static void register() {}

    public static Set<String> lit(ServerPlayer player) {
        return new LinkedHashSet<>(player.getAttachedOrElse(LIT, List.of()));
    }

    public static Set<String> claimed(ServerPlayer player) {
        return new LinkedHashSet<>(player.getAttachedOrElse(CLAIMED, List.of()));
    }

    /**
     * Takes what the star asks for out of the player's inventory and lights it. Takes nothing unless there is enough, and nothing at all
     * for a star that only looks.
     */
    public static Result handIn(ServerPlayer player, String id) {
        Chart.Quest quest = Chart.find(id);
        if (quest == null) return Result.UNKNOWN;
        Set<String> lit = lit(player);
        if (lit.contains(id)) return Result.ALREADY;
        if (!Chart.open(quest, lit)) return Result.LOCKED;
        if (Chart.grows(quest)) return Result.NOT_ENOUGH; // it lights when its tree grows, not for a click
        if (quest.needs() != null) {
            Inventory inventory = player.getInventory();
            if (ChartItems.held(inventory, quest.needs()) < quest.count()) return Result.NOT_ENOUGH;
            int left = quest.keeps() ? 0 : quest.count();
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
        if (quest.keeps() && !Chart.paysForShowing(quest)) { // the player still has it, so there is nothing to claim
            Set<String> claimed = claimed(player);
            claimed.add(id);
            player.setAttached(CLAIMED, List.copyOf(claimed));
        }
        if (id.equals(Chart.LAST)) finish(player);
        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.0F);
        return Result.DONE;
    }

    /** Lights the trees' own stars for the trees that have grown in this world, once their columns are open. */
    public static void noticeTrees(ServerPlayer player) {
        Set<String> lit = lit(player), claimed = claimed(player);
        Set<String> orchard = TrophyProgress.world(player.level().getServer()).orchard();
        boolean changed = false;
        for (Chart.Quest quest : Chart.TREES.quests()) {
            if (!Chart.grows(quest) || !Chart.open(quest, lit) || !orchard.contains(quest.icon())) continue;
            lit.add(quest.id());
            claimed.add(quest.id()); // there is nothing to claim
            changed = true;
            player.sendSystemMessage(Component.translatable("message.starseed_skies.tree",
                    Component.translatable("quest.starseed_skies." + quest.id())));
        }
        if (!changed) return;
        player.setAttached(LIT, List.copyOf(lit));
        player.setAttached(CLAIMED, List.copyOf(claimed));
        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /** Counts the world as finished, the first time anyone in it lights the last star. */
    private static void finish(ServerPlayer player) {
        int dawn = SkyStart.finish(player.level().getServer());
        if (dawn == 0) return;
        player.sendSystemMessage(Component.translatable("message.starseed_skies.new_dawn", dawn));
        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.0F);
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
        ItemStack dust = first && quest.stardust() > 0 ? new ItemStack(ModContent.STARDUST, quest.stardust()) : ItemStack.EMPTY;
        if (!fits(inventory, reward, count, dust, quest.relic() != null)) return Result.NO_ROOM;
        for (int left = count; left > 0; left -= reward.getMaxStackSize()) {
            inventory.add(reward.copyWithCount(Math.min(left, reward.getMaxStackSize())));
        }
        if (!dust.isEmpty()) inventory.add(dust);
        if (quest.relic() != null) inventory.add(new ItemStack(ChartItems.of(quest.relic())));
        claimed.add(id);
        player.setAttached(CLAIMED, List.copyOf(claimed));
        return Result.DONE;
    }

    /**
     * Whether the main inventory can take {@code count} of {@code reward}, the stardust that comes with it and, with a relic, one more in
     * a slot of its own.
     */
    private static boolean fits(Inventory inventory, ItemStack reward, int count, ItemStack dust, boolean relic) {
        int room = 0, dustRoom = 0, empty = 0;
        for (ItemStack stack : inventory.getNonEquipmentItems()) {
            if (stack.isEmpty()) empty++;
            else if (ItemStack.isSameItemSameComponents(stack, reward)) room += stack.getMaxStackSize() - stack.getCount();
            else if (ItemStack.isSameItemSameComponents(stack, dust)) dustRoom += stack.getMaxStackSize() - stack.getCount();
        }
        if (relic && empty-- == 0) return false;
        if (dustRoom < dust.getCount() && empty-- == 0) return false;
        return room + empty * reward.getMaxStackSize() >= count;
    }

    private QuestProgress() {}
}
