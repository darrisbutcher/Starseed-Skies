package net.starseed.quest;

import java.util.List;

/**
 * The Trophies map of the star chart: a wall of slots that light by themselves. A row for the five gates, a row of feats and a row of
 * long hauls. Plain Java with ids as strings, so it is tested without the game.
 */
public final class Trophies {
    /** What a slot counts. */
    public enum Goal { GATE, WITHER, DRAGON, ORCHARD, FARMS, BEACON, SIFTED, MINED, TREES, TRAVELLED, PLACED }

    /**
     * One slot. {@code column} and {@code row} are its place on the wall. It lights once its {@code goal} counts up to {@code target};
     * a gate's slot lights with the star {@code gate}. A lit slot with a {@code reward} can be clicked for it, once.
     */
    public record Slot(String id, int column, int row, String icon, Goal goal, int target, String gate, String reward) {}

    public static final List<String> ROWS = List.of("gates", "feats", "totals");

    /** The seven star trees, by their seeds. The Supernova is not one of them. */
    public static final List<String> ORCHARD = List.of("starseed_skies:star_sapling", "starseed_skies:stone_sapling",
            "starseed_skies:iron_sapling", "starseed_skies:copper_sapling", "starseed_skies:gold_sapling",
            "starseed_skies:diamond_sapling", "starseed_skies:emerald_sapling");

    /** Every farm Nexium makes. */
    public static final List<String> FARMS = List.of("nexium:iron_farm", "nexium:xp_farm", "nexium:villager_breeder",
            "nexium:piglin_barter", "nexium:zombified_piglin_farm", "nexium:wither_skeleton_farm", "nexium:shulker_farm",
            "nexium:witch_farm", "nexium:sugar_cane_farm", "nexium:bamboo_farm", "nexium:nether_wart_farm", "nexium:monster_farm",
            "nexium:nether_mob_farm", "nexium:ocean_farm", "nexium:slime_farm", "nexium:livestock_farm", "nexium:crop_farm",
            "nexium:gourd_farm", "nexium:generator_farm", "nexium:bee_farm", "nexium:moss_farm", "nexium:froglight_farm",
            "nexium:tree_farm", "nexium:gem_farm", "nexium:custom_farm");

    /** How many centimetres are a kilometre, which is what the game counts travel in. */
    public static final int KILOMETRE = 100_000;

    public static final List<Slot> SLOTS = List.of(
            gate("trophy_driftwood", 0, "gate", "starseed_skies:driftwood_trophy", "starseed_skies:driftwood_trophy"),
            gate("trophy_ember", 1, "embergate", "starseed_skies:ember_trophy", "starseed_skies:ember_trophy"),
            gate("trophy_current", 2, "currentgate", "starseed_skies:current_trophy", "starseed_skies:current_trophy"),
            gate("trophy_void", 3, "voidgate", "starseed_skies:void_trophy", "starseed_skies:void_trophy"),
            // New Dawn itself hands out the Supernova Trophy
            gate("trophy_supernova", 4, Chart.LAST, "starseed_skies:supernova_trophy", null),

            feat("wither_down", 0, "minecraft:nether_star", Goal.WITHER, 1),
            feat("dragon_down", 1, "minecraft:dragon_egg", Goal.DRAGON, 1),
            feat("full_orchard", 2, "starseed_skies:star_sapling", Goal.ORCHARD, ORCHARD.size()),
            feat("farmhand", 3, "nexium:generator_farm", Goal.FARMS, 8),
            feat("full_beacon", 4, "minecraft:beacon", Goal.BEACON, 1),

            haul("sifter", 0, "minecraft:gravel", Goal.SIFTED, 10_000),
            haul("miner", 1, "minecraft:diamond_pickaxe", Goal.MINED, 10_000),
            haul("forester", 2, "starseed_skies:star_log", Goal.TREES, 100),
            haul("traveller", 3, "minecraft:diamond_boots", Goal.TRAVELLED, 100 * KILOMETRE),
            haul("builder", 4, "minecraft:bricks", Goal.PLACED, 5_000));

    private static Slot gate(String id, int column, String star, String icon, String reward) {
        return new Slot(id, column, 0, icon, Goal.GATE, 1, star, reward);
    }

    private static Slot feat(String id, int column, String icon, Goal goal, int target) {
        return new Slot(id, column, 1, icon, goal, target, null, null);
    }

    private static Slot haul(String id, int column, String icon, Goal goal, int target) {
        return new Slot(id, column, 2, icon, goal, target, null, null);
    }

    /** The slot with this id, or null. */
    public static Slot find(String id) {
        return SLOTS.stream().filter(slot -> slot.id().equals(id)).findFirst().orElse(null);
    }

    private Trophies() {}
}
