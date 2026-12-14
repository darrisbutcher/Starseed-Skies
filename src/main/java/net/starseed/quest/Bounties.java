package net.starseed.quest;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.function.IntUnaryOperator;

/**
 * The jobs of the bounty board: hand in so many of a thing for so much stardust. Plain Java with ids as strings, so it is tested
 * without the game.
 *
 * <p>A job comes up once its chapter is reached, so it may only ask for what that chapter can supply again and again. Where the
 * shop sells the thing, or what it is made from, the job pays less than it cost there.
 */
public final class Bounties {
    /** A job. {@code chapter} counts from 1, the first. */
    public record Job(String item, int count, int pay, int chapter) {
        /** What the job goes by on a player's board and between the screen and the server. */
        public String key() {
            return item + "*" + count;
        }
    }

    /** How many jobs stand on the board, and what it costs in stardust to change one. */
    public static final int SIZE = 6, SWAP_COST = 2;

    public static final List<Job> JOBS = List.of(
            job(1, "minecraft:cobblestone", 128, 4),
            job(1, "minecraft:gravel", 64, 4),
            job(1, "minecraft:sand", 64, 6),
            job(1, "minecraft:dirt", 64, 6),
            job(1, "minecraft:stone", 64, 6),
            job(1, "minecraft:glass", 32, 6),
            job(1, "starseed_skies:star_log", 32, 6),
            job(1, "starseed_skies:pebble", 64, 4),
            job(1, "minecraft:charcoal", 32, 6),
            job(1, "minecraft:flint", 32, 6),
            job(1, "minecraft:coal", 16, 6),
            job(1, "minecraft:string", 16, 6),
            job(1, "minecraft:iron_nugget", 32, 6),
            job(1, "minecraft:copper_nugget", 32, 6),
            job(2, "minecraft:glass", 64, 12),
            job(2, "minecraft:smooth_stone", 64, 10),
            job(2, "minecraft:iron_ingot", 32, 12),
            job(2, "minecraft:copper_ingot", 32, 12),
            job(2, "minecraft:gold_ingot", 8, 10),
            job(2, "minecraft:redstone", 32, 10),
            job(2, "minecraft:torch", 64, 8),
            job(2, "nexium:compressed_cobblestone", 16, 12),
            job(3, "minecraft:redstone", 64, 16),
            job(3, "minecraft:lapis_lazuli", 32, 14),
            job(3, "minecraft:sugar_cane", 32, 8),
            job(3, "minecraft:paper", 64, 14),
            job(3, "minecraft:oak_log", 128, 12),
            job(3, "minecraft:gravel", 256, 12),
            job(3, "minecraft:iron_block", 8, 20),
            job(3, "minecraft:copper_block", 8, 16),
            job(3, "minecraft:redstone_block", 8, 18),
            job(4, "minecraft:obsidian", 16, 16),
            job(4, "minecraft:quartz", 64, 18),
            job(4, "minecraft:glowstone_dust", 64, 18),
            job(4, "minecraft:netherrack", 128, 10),
            job(4, "minecraft:blaze_rod", 8, 20),
            job(4, "minecraft:gunpowder", 32, 14),
            job(4, "minecraft:ender_pearl", 8, 18),
            job(4, "minecraft:end_stone", 64, 16),
            job(4, "minecraft:diamond", 4, 24),
            job(4, "minecraft:emerald", 8, 22),
            job(5, "minecraft:iron_block", 32, 40),
            job(5, "minecraft:gold_block", 8, 32),
            job(5, "minecraft:diamond_block", 2, 40),
            job(5, "minecraft:emerald_block", 4, 32),
            job(5, "nexium:compressed_cobblestone", 64, 24),
            job(5, "nexium:nexium_ingot", 4, 40));

    private static Job job(int chapter, String item, int count, int pay) {
        return new Job(item, count, pay, chapter);
    }

    /** The job with this key, or null. */
    public static Job find(String key) {
        for (Job job : JOBS) {
            if (job.key().equals(key)) return job;
        }
        return null;
    }

    /** The latest chapter of the story these lit stars have opened, counting from 1. */
    public static int chapter(Set<String> lit) {
        int reached = 1;
        for (int i = 1; i < Chart.CHAPTERS.size(); i++) {
            if (Chart.unlocked(Chart.CHAPTERS.get(i), lit)) reached = i + 1;
        }
        return reached;
    }

    /**
     * A job to put on the board of a player who has reached {@code chapter}, none of whose things is one that {@code taken} jobs ask
     * for. Jobs of the latest chapter come up three times as often as old ones, and those of the chapter before it twice as often.
     * {@code random} gives a number from 0 (included) to its argument.
     */
    public static Job pick(IntUnaryOperator random, int chapter, Collection<Job> taken) {
        List<Job> free = JOBS.stream()
                .filter(job -> job.chapter() <= chapter && taken.stream().noneMatch(other -> other.item().equals(job.item())))
                .toList();
        int at = random.applyAsInt(free.stream().mapToInt(job -> weight(job, chapter)).sum());
        for (Job job : free) {
            at -= weight(job, chapter);
            if (at < 0) return job;
        }
        throw new IllegalStateException("no job for chapter " + chapter);
    }

    private static int weight(Job job, int chapter) {
        return Math.max(1, 3 - (chapter - job.chapter()));
    }

    private Bounties() {}
}
