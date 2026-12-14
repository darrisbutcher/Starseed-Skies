package net.starseed.boss;

import com.mojang.serialization.Codec;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.starseed.StarseedSkies;
import net.starseed.quest.ChartItems;
import net.starseed.quest.QuestProgress;

/**
 * The five stars the altar asks for. A player is given a chapter's star once every star of that chapter is lit, and the altar gives it
 * back to them if it has been lost.
 */
public final class ChapterStars {
    private static final AttachmentType<List<String>> GIVEN = AttachmentRegistry.create(StarseedSkies.id("chapter_stars"),
            builder -> builder.persistent(Codec.STRING.listOf()).copyOnDeath());

    /** Called as the mod starts, so that the list above is known before a player is read. */
    public static void register() {}

    public static Set<String> given(ServerPlayer player) {
        return new LinkedHashSet<>(player.getAttachedOrElse(GIVEN, List.of()));
    }

    /** Gives whichever stars have been earned since the last look. One waits while the inventory is full. */
    public static void update(ServerPlayer player) {
        Set<String> given = given(player), lit = QuestProgress.lit(player);
        Inventory inventory = player.getInventory();
        for (int chapter = 0; chapter < Offerings.STARS.size(); chapter++) {
            String id = Offerings.STARS.get(chapter);
            if (given.contains(id) || !Offerings.complete(lit, chapter) || inventory.getFreeSlot() < 0) continue;
            Item star = ChartItems.of(id);
            inventory.add(new ItemStack(star));
            given.add(id);
            player.setAttached(GIVEN, List.copyOf(given));
            player.sendSystemMessage(Component.translatable("message.starseed_skies.chapter_star",
                    new ItemStack(star).getHoverName()));
            player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F,
                    1.0F);
        }
    }

    /** Gives back the stars a player has earned that are neither carried nor on a pedestal of this altar. */
    static void giveBack(ServerPlayer player, ServerLevel level, BlockPos altar) {
        for (String id : given(player)) {
            Item star = ChartItems.of(id);
            boolean set = Offerings.PLACES.stream().anyMatch(place -> level.getBlockEntity(altar.offset(place[0], 0, place[1]))
                    instanceof OfferingBlockEntity offering && offering.item().is(star));
            if (set || player.getInventory().contains(stack -> stack.is(star))) continue;
            player.getInventory().placeItemBackInInventory(new ItemStack(star), Prediction.SERVER_ONLY);
        }
    }

    private ChapterStars() {}
}
