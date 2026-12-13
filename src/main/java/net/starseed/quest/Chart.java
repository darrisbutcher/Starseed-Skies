package net.starseed.quest;

import java.util.List;
import java.util.Set;

/**
 * The first chapter of the star chart. Plain Java with ids as strings, so it is tested without the game.
 *
 * <p>A star takes its items for good, so none may ask for something a player can run out of: the bread and bone meal in the starting chest
 * cannot be made again early on, which is why no star asks for them.
 */
public final class Chart {
    /**
     * One star. {@code x} and {@code y} are its place on the map in columns and rows. It opens once {@code parent} is lit (null: open from
     * the start). Lighting it takes {@code count} of {@code needs} (an item id, or a tag with a leading #; null takes nothing), and then
     * {@code rewardCount} of {@code reward} can be claimed. {@code icon} is the item drawn on the star.
     */
    public record Quest(String id, double x, double y, boolean big, String parent, String icon, String needs, int count, String reward,
            int rewardCount) {}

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
            milestone("gate", 1.4, 3, "drawer", "minecraft:nether_star", "minecraft:cobblestone", 32, "minecraft:diamond", 1));

    private static Quest star(String id, double x, double y, String parent, String icon, String needs, int count, String reward,
            int rewardCount) {
        return new Quest(id, x, y, false, parent, icon, needs, count, reward, rewardCount);
    }

    private static Quest milestone(String id, double x, double y, String parent, String icon, String needs, int count, String reward,
            int rewardCount) {
        return new Quest(id, x, y, true, parent, icon, needs, count, reward, rewardCount);
    }

    /** The star with this id, or null. */
    public static Quest find(String id) {
        for (Quest quest : DRIFTWOOD) {
            if (quest.id().equals(id)) return quest;
        }
        return null;
    }

    /** Whether a star can be lit now: not lit yet, and the one before it is. */
    public static boolean open(Quest quest, Set<String> lit) {
        return !lit.contains(quest.id()) && (quest.parent() == null || lit.contains(quest.parent()));
    }

    private Chart() {}
}
