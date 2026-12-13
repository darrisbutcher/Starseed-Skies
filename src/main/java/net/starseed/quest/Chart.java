package net.starseed.quest;

import java.util.List;
import java.util.Set;

/**
 * The chapters of the star chart. Plain Java with ids as strings, so it is tested without the game.
 *
 * <p>A star takes its items for good, so none may ask for something a player can run out of: the bread and bone meal in the starting chest
 * cannot be made again early on, which is why no star asks for them.
 */
public final class Chart {
    /**
     * One star. {@code x} and {@code y} are its place on the map in columns and rows. It opens once {@code parent} is lit (null: open from
     * the start; a star of the chapter before for the first star of a chapter). Lighting it takes {@code count} of {@code needs} (an item
     * id, or a tag with a leading #; null takes nothing), and then {@code rewardCount} of {@code reward} can be claimed, along with one
     * {@code relic} if it has one: the item the next chapter's first star takes. {@code icon} is the item drawn on the star.
     */
    public record Quest(String id, double x, double y, boolean big, String parent, String icon, String needs, int count, String reward,
            int rewardCount, String relic) {}

    /** One map of the chart. It opens once the star before its first star is lit. */
    public record Chapter(String id, List<Quest> quests) {}

    public static final List<Quest> DRIFTWOOD = List.of(
            milestone("start", 0, 0, null, "starseed_skies:star_sapling", null, 0, "minecraft:bone_meal", 4),
            star("chest", 1, 0, "start", "minecraft:bread", null, 0, "minecraft:apple", 4),
            star("plant", 2, 0, "chest", "starseed_skies:star_sapling", "starseed_skies:star_log", 1, "minecraft:bone_meal", 4),
            star("logs", 3, 0, "plant", "starseed_skies:star_log", "starseed_skies:star_log", 3, "starseed_skies:star_sapling", 2),
            star("planks", 4, 0, "logs", "minecraft:oak_planks", "#minecraft:planks", 4, "minecraft:bread", 4),
            milestone("crook", 5, 0, "planks", "starseed_skies:wooden_crook", "starseed_skies:wooden_crook", 1,
                    "starseed_skies:star_sapling", 2),
            star("seeds", 5, -1.6, "crook", "starseed_skies:star_leaves", "starseed_skies:star_sapling", 4, "minecraft:bone_meal", 8),
            star("string", 6, -1.6, "crook", "minecraft:string", "minecraft:string", 2, "minecraft:stick", 8),
            star("stardust", 6, 0, "crook", "starseed_skies:stardust", "starseed_skies:stardust", 4, "minecraft:bone_meal", 4),
            star("stonebloom", 7, 0, "stardust", "starseed_skies:stone_sapling", "starseed_skies:stone_sapling", 1,
                    "minecraft:bone_meal", 8),
            star("pebbles", 8, 0, "stonebloom", "starseed_skies:pebble", "starseed_skies:pebble", 8, "minecraft:cobblestone", 8),
            milestone("cobble", 9, 0, "pebbles", "minecraft:cobblestone", "minecraft:cobblestone", 8, "minecraft:coal", 4),
            star("furnace", 9, -1.6, "cobble", "minecraft:furnace", "minecraft:furnace", 1, "minecraft:bread", 8),
            star("stonecrook", 10, -1.6, "cobble", "starseed_skies:stone_crook", "starseed_skies:stone_crook", 1,
                    "starseed_skies:star_sapling", 4),
            star("hammer", 9, 1.5, "cobble", "starseed_skies:wooden_hammer", "starseed_skies:wooden_hammer", 1,
                    "minecraft:cobblestone", 16),
            star("stonehammer", 10, 1.5, "cobble", "starseed_skies:stone_hammer", "starseed_skies:stone_hammer", 1, "minecraft:gravel", 8),
            star("gravel", 8, 1.5, "hammer", "minecraft:gravel", "minecraft:gravel", 4, "minecraft:dirt", 4),
            milestone("sieve", 7, 1.5, "gravel", "starseed_skies:sieve", "starseed_skies:sieve", 1, "minecraft:gravel", 16),
            star("mesh", 7, 3, "sieve", "starseed_skies:string_mesh", "starseed_skies:string_mesh", 1, "minecraft:string", 6),
            star("flint", 6, 1.5, "sieve", "minecraft:flint", "minecraft:flint", 4, "minecraft:dirt", 4),
            star("iron", 6, 3, "sieve", "minecraft:iron_nugget", "minecraft:iron_nugget", 6, "minecraft:iron_ingot", 2),
            star("copper", 5, 1.5, "sieve", "minecraft:copper_nugget", "minecraft:copper_nugget", 6, "minecraft:copper_ingot", 2),
            star("magnet", 5, 3, "iron", "nexium:magnet", "nexium:magnet", 1, "minecraft:redstone", 4),
            star("connector", 4, 3, "copper", "nexium:storage_connector", "nexium:storage_connector", 1, "minecraft:iron_ingot",
                    4),
            star("bench", 3, 1.5, "planks", "minecraft:crafting_table", "minecraft:crafting_table", 1, "minecraft:stick", 16),
            star("drawer", 3, 3, "bench", "nexium:oak_drawer_1x1", "#nexium:drawers", 1, "minecraft:dirt", 8),
            gate("gate", 1.4, 3, "drawer", "minecraft:cobblestone", 32, "minecraft:diamond", 1, "starseed_skies:ember_relic"));

    public static final List<Quest> EMBER = List.of(
            milestone("relic", 0, 0, "gate", "starseed_skies:ember_relic", "starseed_skies:ember_relic", 1, "minecraft:bone_meal", 8),
            star("bucket", 1, 0, "relic", "minecraft:bucket", "minecraft:bucket", 1, "minecraft:bread", 8),
            star("barrel", 2, 0, "bucket", "starseed_skies:dew_barrel", "starseed_skies:dew_barrel", 1, "minecraft:bone_meal", 8),
            star("water", 3, 0, "barrel", "minecraft:water_bucket", "minecraft:water_bucket", 1, "minecraft:bucket", 1),
            star("crucible", 4, 0, "water", "starseed_skies:crucible", "starseed_skies:crucible", 1, "minecraft:torch", 8),
            milestone("lava", 5, 0, "crucible", "minecraft:lava_bucket", "minecraft:lava_bucket", 1, "minecraft:bucket", 1),
            star("quarry", 6, 0, "lava", "minecraft:cobblestone", "minecraft:cobblestone", 64, "minecraft:coal", 8),
            star("stone", 7, 0, "quarry", "minecraft:stone", "minecraft:stone", 16, "minecraft:coal", 8),
            star("blast", 8, 0, "stone", "minecraft:blast_furnace", "minecraft:blast_furnace", 1, "minecraft:iron_ingot", 2),
            milestone("generator", 9, 0, "blast", "nexium:combustion_generator", "nexium:combustion_generator", 1, "minecraft:coal", 16),
            milestone("nexus", 10, 0, "generator", "nexium:nexus_furnace", "nexium:nexus_furnace", 1, "minecraft:redstone", 8),
            milestone("embergate", 10, -2.2, "nexus", "minecraft:nether_star", "minecraft:gold_ingot", 4, "minecraft:diamond", 1),
            star("ironbloom", 1, -1.6, "relic", "starseed_skies:iron_sapling", "starseed_skies:iron_sapling", 1, "minecraft:bone_meal", 8),
            star("ironharvest", 2, -1.6, "ironbloom", "minecraft:iron_nugget", "minecraft:iron_nugget", 32, "minecraft:iron_ingot", 2),
            star("copperbloom", 3, -1.6, "ironharvest", "starseed_skies:copper_sapling", "starseed_skies:copper_sapling", 1,
                    "minecraft:bone_meal", 8),
            star("copperblock", 4, -1.6, "copperbloom", "minecraft:copper_block", "minecraft:copper_block", 1, "minecraft:copper_ingot", 4),
            star("goldbloom", 5, -1.6, "copperblock", "starseed_skies:gold_sapling", "starseed_skies:gold_sapling", 1,
                    "minecraft:bone_meal", 8),
            star("goldharvest", 6, -1.6, "goldbloom", "minecraft:gold_nugget", "minecraft:gold_nugget", 16, "minecraft:redstone", 8),
            star("hopper", 3, -3, "ironharvest", "minecraft:hopper", "minecraft:hopper", 1, "minecraft:chest", 2),
            milestone("aiot", 4, -3, "hopper", "nexium:iron_aiot", "nexium:iron_aiot", 1, "minecraft:iron_ingot", 4),
            star("compacting", 5, -3, "aiot", "nexium:compacting_drawer", "nexium:compacting_drawer", 1, "minecraft:iron_nugget", 8),
            star("charcoal", 7, 1.6, "stone", "minecraft:charcoal", "minecraft:charcoal", 8, "minecraft:torch", 4),
            star("smoker", 8, 1.6, "charcoal", "minecraft:smoker", "minecraft:smoker", 1, "minecraft:bread", 8),
            star("redstone", 9, 1.6, "smoker", "minecraft:redstone", "minecraft:redstone", 4, "minecraft:iron_ingot", 4),
            star("pressed", 10, 1.6, "redstone", "nexium:compressed_cobblestone", "nexium:compressed_cobblestone", 4,
                    "minecraft:redstone", 4));

    public static final List<Chapter> CHAPTERS = List.of(new Chapter("driftwood", DRIFTWOOD), new Chapter("ember", EMBER));

    private static Quest star(String id, double x, double y, String parent, String icon, String needs, int count, String reward,
            int rewardCount) {
        return new Quest(id, x, y, false, parent, icon, needs, count, reward, rewardCount, null);
    }

    private static Quest milestone(String id, double x, double y, String parent, String icon, String needs, int count, String reward,
            int rewardCount) {
        return new Quest(id, x, y, true, parent, icon, needs, count, reward, rewardCount, null);
    }

    /** A chapter's last big star, which also hands out the next chapter's relic. */
    private static Quest gate(String id, double x, double y, String parent, String needs, int count, String reward, int rewardCount,
            String relic) {
        return new Quest(id, x, y, true, parent, "minecraft:nether_star", needs, count, reward, rewardCount, relic);
    }

    /** The star with this id, or null. */
    public static Quest find(String id) {
        for (Chapter chapter : CHAPTERS) {
            for (Quest quest : chapter.quests()) {
                if (quest.id().equals(id)) return quest;
            }
        }
        return null;
    }

    /** Whether a chapter's map can be looked at yet. */
    public static boolean unlocked(Chapter chapter, Set<String> lit) {
        String before = chapter.quests().getFirst().parent();
        return before == null || lit.contains(before);
    }

    /**
     * Whether a star that hands out a relic may still have to hand out another: its reward was claimed, and the star that takes the
     * relic is not lit. Whoever asks also has to see that the player does not hold one.
     */
    public static boolean owesRelic(Quest quest, Set<String> lit, Set<String> claimed) {
        if (quest.relic() == null || !claimed.contains(quest.id())) return false;
        for (Chapter chapter : CHAPTERS) {
            for (Quest taker : chapter.quests()) {
                if (quest.relic().equals(taker.needs())) return !lit.contains(taker.id());
            }
        }
        return false;
    }

    /** Whether a star can be lit now: not lit yet, and the one before it is. */
    public static boolean open(Quest quest, Set<String> lit) {
        return !lit.contains(quest.id()) && (quest.parent() == null || lit.contains(quest.parent()));
    }

    private Chart() {}
}
