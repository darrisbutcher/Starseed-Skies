package net.starseed.resource;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;

/** What a mesh finds: the chances are a string mesh's. Plain Java with ids as strings, so it is tested without the game. */
public final class SieveTable {
    public record Drop(String item, double chance) {}

    public static final List<Drop> GRAVEL = List.of(
            new Drop("minecraft:flint", 0.25),
            new Drop("minecraft:coal", 0.12),
            new Drop("minecraft:iron_nugget", 0.20),
            new Drop("minecraft:copper_nugget", 0.20),
            new Drop("minecraft:gold_nugget", 0.05),
            new Drop("minecraft:redstone", 0.08),
            new Drop("minecraft:lapis_lazuli", 0.05),
            new Drop("minecraft:clay_ball", 0.15), // common for a rare find: a Moss Farm is built from over a thousand
            new Drop("minecraft:amethyst_shard", 0.02),
            new Drop("minecraft:kelp", 0.02));

    public static final List<Drop> DIRT = List.of(
            new Drop("starseed_skies:pebble", 0.50),
            new Drop("minecraft:wheat_seeds", 0.20),
            new Drop("minecraft:beetroot_seeds", 0.08),
            new Drop("minecraft:pumpkin_seeds", 0.05),
            new Drop("minecraft:melon_seeds", 0.05),
            new Drop("starseed_skies:stardust", 0.05),
            new Drop("minecraft:sugar_cane", 0.03),
            new Drop("minecraft:cactus", 0.02),
            new Drop("minecraft:bamboo", 0.02),
            new Drop("minecraft:moss_block", 0.02));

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
