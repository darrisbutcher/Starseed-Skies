package net.starseed.resource;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;

/**
 * What a mesh finds in each thing a sieve takes: the chances are a string mesh's. Plain Java with ids as strings, so it is tested
 * without the game. The last finds of gravel, sand, soul sand and soul soil are what no structure of a sky world can give, and what
 * some of Nexium's things are made of.
 */
public final class SieveTable {
    public record Drop(String item, double chance) {}

    /** Stone and metals. */
    public static final List<Drop> GRAVEL = List.of(
            new Drop("minecraft:flint", 0.25),
            new Drop("minecraft:coal", 0.12),
            new Drop("minecraft:iron_nugget", 0.20),
            new Drop("minecraft:copper_nugget", 0.20),
            new Drop("minecraft:gold_nugget", 0.05),
            new Drop("minecraft:redstone", 0.08),
            new Drop("minecraft:lapis_lazuli", 0.05),
            new Drop("minecraft:amethyst_shard", 0.02),
            // Deepslate is not rare, for the Gem Farm takes 576
            new Drop("minecraft:deepslate", 0.10),
            new Drop("minecraft:heavy_core", 0.01));

    /** Warm shores. */
    public static final List<Drop> SAND = List.of(
            new Drop("minecraft:sugar_cane", 0.08),
            new Drop("minecraft:cactus", 0.05),
            new Drop("minecraft:kelp", 0.05),
            new Drop("minecraft:bamboo", 0.03),
            new Drop("minecraft:sea_pickle", 0.03),
            new Drop("minecraft:cocoa_beans", 0.03),
            new Drop("minecraft:sponge", 0.03),
            new Drop("minecraft:diamond_nautilus_armor", 0.01));

    /** Crops. */
    public static final List<Drop> DIRT = List.of(
            new Drop("starseed_skies:pebble", 0.50),
            new Drop("minecraft:wheat_seeds", 0.20),
            new Drop("minecraft:beetroot_seeds", 0.08),
            new Drop("minecraft:pumpkin_seeds", 0.05),
            new Drop("minecraft:melon_seeds", 0.05),
            new Drop("starseed_skies:stardust", 0.05),
            new Drop("minecraft:sweet_berries", 0.03),
            new Drop("minecraft:moss_block", 0.02));

    /** The saplings of the game's own woods. */
    public static final List<Drop> CLAY = List.of(
            new Drop("minecraft:oak_sapling", 0.05),
            new Drop("minecraft:spruce_sapling", 0.05),
            new Drop("minecraft:birch_sapling", 0.05),
            new Drop("minecraft:jungle_sapling", 0.05),
            new Drop("minecraft:acacia_sapling", 0.05),
            new Drop("minecraft:dark_oak_sapling", 0.05),
            new Drop("minecraft:cherry_sapling", 0.05),
            new Drop("minecraft:mangrove_propagule", 0.05));

    /** What grows in the Nether. */
    public static final List<Drop> SOUL_SAND = List.of(
            new Drop("minecraft:quartz", 0.20),
            new Drop("minecraft:glowstone_dust", 0.12),
            new Drop("minecraft:bone", 0.12),
            new Drop("minecraft:nether_wart", 0.08),
            new Drop("minecraft:crimson_fungus", 0.03),
            new Drop("minecraft:warped_fungus", 0.03),
            new Drop("minecraft:breeze_rod", 0.01));

    /** The Nether's rarer things. A fungus only grows into a tree on its own nylium. */
    public static final List<Drop> SOUL_SOIL = List.of(
            new Drop("minecraft:gunpowder", 0.10),
            new Drop("minecraft:blaze_powder", 0.05),
            new Drop("minecraft:weeping_vines", 0.03),
            new Drop("minecraft:twisting_vines", 0.03),
            new Drop("minecraft:ghast_tear", 0.02),
            new Drop("minecraft:crimson_nylium", 0.02),
            new Drop("minecraft:warped_nylium", 0.02),
            new Drop("minecraft:echo_shard", 0.01));

    /** Every table, in the order the sieve's materials come. */
    public static final List<List<Drop>> ALL = List.of(GRAVEL, SAND, DIRT, CLAY, SOUL_SAND, SOUL_SOIL);

    /**
     * How far through its block the sieve shows after one more click, in steps out of {@code steps}, from how far it showed before; the
     * block is done at {@code steps}. It takes {@code total} clicks, no more than there are steps, so each click shows.
     */
    public static int shownAfterClick(int shown, int total, int steps) {
        int made = (shown * total + steps - 1) / steps + 1;
        return made < total ? made * steps / total : steps;
    }

    /** Every drop rolls on its own; {@code random} gives numbers from 0 (included) to 1. */
    public static List<String> roll(List<Drop> drops, DoubleSupplier random) {
        return roll(drops, 1.0, random);
    }

    /** As {@link #roll(List, DoubleSupplier)}, with every chance that many times a string mesh's. */
    public static List<String> roll(List<Drop> drops, double strength, DoubleSupplier random) {
        List<String> found = new ArrayList<>();
        for (Drop drop : drops) {
            if (random.getAsDouble() < drop.chance() * strength) found.add(drop.item());
        }
        return found;
    }

    private SieveTable() {}
}
