package net.starseed.quest;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.starseed.ModContent;
import net.starseed.StarseedSkies;

/**
 * Each player's bounty board: the {@link Bounties} standing on it and how many have been filled. Saved on the player and kept
 * through death. A job that is filled or swapped is replaced at once, in the same place.
 */
public final class BountyBoard {
    private static final AttachmentType<List<String>> BOARD = AttachmentRegistry.create(StarseedSkies.id("bounty_board"),
            builder -> builder.persistent(Codec.STRING.listOf()).copyOnDeath());
    private static final AttachmentType<Integer> FILLED = AttachmentRegistry.create(StarseedSkies.id("bounties_filled"),
            builder -> builder.persistent(Codec.INT).copyOnDeath());

    /** Called as the mod starts, as {@link QuestProgress#register} is and for the same reason. */
    public static void register() {}

    /** The jobs on the player's board, after putting one on every empty place. */
    public static List<Bounties.Job> jobs(ServerPlayer player) {
        List<String> saved = player.getAttachedOrElse(BOARD, List.of());
        // A job this version of the mod no longer has is replaced
        List<Bounties.Job> jobs = new ArrayList<>(saved.stream().map(Bounties::find).filter(Objects::nonNull).toList());
        while (jobs.size() < Bounties.SIZE) jobs.add(another(player, jobs));
        if (!jobs.stream().map(Bounties.Job::key).toList().equals(saved)) save(player, jobs);
        return jobs;
    }

    public static int filled(ServerPlayer player) {
        return player.getAttachedOrElse(FILLED, 0);
    }

    /** Takes what a job on the board asks for, pays its stardust and puts another in its place, or does none of it. */
    public static QuestProgress.Result handIn(ServerPlayer player, String key) {
        List<Bounties.Job> jobs = jobs(player);
        int at = place(jobs, key);
        if (at < 0) return QuestProgress.Result.UNKNOWN;
        Bounties.Job job = jobs.get(at);
        Inventory inventory = player.getInventory();
        if (ChartItems.held(inventory, job.item()) < job.count()) return QuestProgress.Result.NOT_ENOUGH;
        ItemStack pay = new ItemStack(ModContent.STARDUST, job.pay());
        if (!ChartItems.roomAfter(inventory, job.item(), job.count(), pay, job.pay())) return QuestProgress.Result.NO_ROOM;
        ChartItems.take(inventory, job.item(), job.count());
        inventory.add(pay);
        jobs.set(at, another(player, jobs));
        save(player, jobs);
        player.setAttached(FILLED, filled(player) + 1);
        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.0F);
        return QuestProgress.Result.DONE;
    }

    /** Changes a job the player does not want, for {@link Bounties#SWAP_COST} stardust. */
    public static QuestProgress.Result swap(ServerPlayer player, String key) {
        List<Bounties.Job> jobs = jobs(player);
        int at = place(jobs, key);
        if (at < 0) return QuestProgress.Result.UNKNOWN;
        Inventory inventory = player.getInventory();
        if (ChartItems.held(inventory, Shop.STARDUST) < Bounties.SWAP_COST) return QuestProgress.Result.NOT_ENOUGH;
        ChartItems.take(inventory, Shop.STARDUST, Bounties.SWAP_COST);
        jobs.set(at, another(player, jobs));
        save(player, jobs);
        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.6F, 1.4F);
        return QuestProgress.Result.DONE;
    }

    /** A job for the chapter the player has reached, asking for something no job on the board does. */
    private static Bounties.Job another(ServerPlayer player, List<Bounties.Job> board) {
        return Bounties.pick(player.getRandom()::nextInt, Bounties.chapter(QuestProgress.lit(player)), board);
    }

    private static int place(List<Bounties.Job> jobs, String key) {
        for (int i = 0; i < jobs.size(); i++) {
            if (jobs.get(i).key().equals(key)) return i;
        }
        return -1;
    }

    private static void save(ServerPlayer player, List<Bounties.Job> jobs) {
        player.setAttached(BOARD, jobs.stream().map(Bounties.Job::key).toList());
    }

    private BountyBoard() {}
}
