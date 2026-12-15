package net.starseed.quest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.starseed.resource.SieveTable;

/**
 * The chapters of the star chart. Plain Java with ids as strings, so it is tested without the game.
 *
 * <p>Most stars take their items for good, so none of those may ask for something a player can run out of: the bread and bone meal in the
 * starting chest cannot be made again early on, which is why no star asks for them. A star that {@code keeps} only looks.
 */
public final class Chart {
    /**
     * One star. {@code x} and {@code y} are its place on the map in columns and rows. It opens once {@code parent} is lit (null: open from
     * the start; a star of the chapter before for the first star of a chapter). Lighting it takes {@code count} of {@code needs} (an item
     * id, or a tag with a leading #; null takes nothing), and then {@code rewardCount} of {@code reward} can be claimed, along with one
     * {@code relic} if it has one: the item the next chapter's first star takes. {@code icon} is the item drawn on the star.
     *
     * <p>A star that {@code keeps} takes nothing: the player only has to be holding what it asks for. Unless it
     * {@link #paysForShowing pays for that}, there is then nothing to claim.
     * {@code stardust} is how much stardust comes with the reward.
     */
    public record Quest(String id, double x, double y, boolean big, String parent, String icon, String needs, int count, String reward,
            int rewardCount, String relic, boolean keeps, int stardust) {}

    /** The last star of the story. Lighting it finishes the world. */
    public static final String LAST = "newdawn";

    /** One map of the chart. It opens once the star before its first star is lit. */
    public record Chapter(String id, List<Quest> quests) {}

    public static final List<Quest> DRIFTWOOD = List.of(
            milestone("start", 0, 0, null, "starseed_skies:star_sapling", null, 0, "minecraft:bone_meal", 4),
            star("chest", 1, 0, "start", "minecraft:bread", null, 0, "minecraft:apple", 4),
            star("plant", 2, 0, "chest", "starseed_skies:star_sapling", "starseed_skies:star_log", 1, "minecraft:bone_meal", 4),
            star("logs", 3, 0, "plant", "starseed_skies:star_log", "starseed_skies:star_log", 3, "starseed_skies:star_sapling", 2),
            star("planks", 4, 0, "logs", "starseed_skies:star_planks", "#minecraft:planks", 4, "minecraft:bread", 4),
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
            gate("embergate", 10, -2.2, "nexus", "minecraft:gold_ingot", 4, "minecraft:diamond", 1, "starseed_skies:current_relic"),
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

    /** The big machines are only looked at: they cost hundreds of blocks to build. */
    public static final List<Quest> CURRENT = List.of(
            milestone("spark", 0, 0, "embergate", "starseed_skies:current_relic", "starseed_skies:current_relic", 1, "minecraft:hopper", 4),
            back(false, "assembler", 1, 0, "spark", "nexium:farm_assembler", 1),
            back(true, "gravelfarm", 2, 0, "assembler", "nexium:generator_farm", 1),
            star("ontap", 3, 0, "gravelfarm", "minecraft:gravel", "minecraft:gravel", 128, "minecraft:coal", 16),
            back(true, "autosieve", 4, 0, "ontap", "starseed_skies:auto_sieve", 1),
            star("haul", 5, 0, "autosieve", "minecraft:iron_nugget", "minecraft:iron_nugget", 64, "minecraft:redstone", 8),
            star("red", 6, 0, "haul", "minecraft:redstone", "minecraft:redstone", 64, "minecraft:gold_ingot", 4),
            star("blue", 7, 0, "red", "minecraft:lapis_lazuli", "minecraft:lapis_lazuli", 16, "minecraft:iron_ingot", 8),
            star("blocks", 8, 0, "blue", "minecraft:iron_block", "minecraft:iron_block", 4, "minecraft:redstone", 16),
            gate("currentgate", 10, 0, "blocks", "minecraft:redstone_block", 8, "minecraft:diamond", 1, "starseed_skies:void_relic"),
            back(false, "conduit", 1, -1.6, "spark", "nexium:conduit", 8),
            back(false, "wrench", 2, -1.6, "conduit", "nexium:conduit_wrench", 1),
            star("cane", 3, -1.6, "wrench", "minecraft:sugar_cane", "minecraft:sugar_cane", 8, "minecraft:bone_meal", 16),
            back(false, "filter", 4, -1.6, "cane", "nexium:basic_filter", 1),
            star("intake", 5, -1.6, "filter", "nexium:fluid_intake", "nexium:fluid_intake", 1, "minecraft:bucket", 2),
            back(false, "tank", 6, -1.6, "intake", "nexium:iron_fluid_tank", 1),
            back(false, "canefarm", 7, -1.6, "tank", "nexium:sugar_cane_farm", 1),
            back(false, "pattern", 5, -3, "filter", "nexium:pattern_encoder", 1),
            back(true, "autocrafter", 6, -3, "pattern", "nexium:autocrafter", 1),
            back(false, "twice", 1, 1.6, "spark", "nexium:combustion_generator", 2),
            back(false, "treefarm", 2, 1.6, "twice", "nexium:tree_farm", 1),
            star("lumber", 3, 1.6, "treefarm", "minecraft:oak_log", "minecraft:oak_log", 128, "minecraft:bread", 16),
            star("stoke", 4, 1.6, "lumber", "minecraft:charcoal", "minecraft:charcoal", 32, "minecraft:torch", 16),
            back(true, "battery", 5, 1.6, "stoke", "nexium:iron_battery", 1),
            back(false, "cell", 6, 1.6, "battery", "nexium:iron_cell", 1),
            back(false, "charger", 7, 1.6, "cell", "nexium:charging_station", 1),
            back(false, "pull", 8, 1.6, "charger", "nexium:magnet", 1));

    /**
     * The void Nether, the Wither, the End, gems and Nexium's storage network. A star here may take diamonds, since the chapter's own
     * gem trees make them without end.
     */
    public static final List<Quest> VOID = List.of(
            milestone("voidrelic", 0, 0, "currentgate", "starseed_skies:void_relic", "starseed_skies:void_relic", 1,
                    "minecraft:emerald", 1),
            star("portal", 1, 0, "voidrelic", "minecraft:obsidian", "minecraft:obsidian", 10, "minecraft:flint_and_steel", 1),
            star("rocks", 2, 0, "portal", "minecraft:netherrack", "minecraft:netherrack", 64, "minecraft:bread", 8),
            star("quartz", 3, 0, "rocks", "minecraft:quartz", "minecraft:quartz", 32, "minecraft:iron_ingot", 8),
            star("blaze", 4, 0, "quartz", "minecraft:blaze_rod", "minecraft:blaze_rod", 8, "minecraft:gold_ingot", 8),
            star("soulsand", 5, 0, "blaze", "minecraft:soul_sand", "minecraft:soul_sand", 4, "minecraft:coal", 16),
            back(false, "skulls", 6, 0, "soulsand", "minecraft:wither_skeleton_skull", 3),
            back(true, "wither", 7.5, 0, "skulls", "minecraft:nether_star", 1),
            back(false, "eyes", 5, 1.6, "blaze", "minecraft:ender_eye", 12),
            back(false, "frames", 6, 1.6, "eyes", "minecraft:end_portal_frame", 12),
            star("endstone", 7, 1.6, "frames", "minecraft:end_stone", "minecraft:end_stone", 64, "minecraft:ender_pearl", 16),
            milestone("dragon", 8, 1.6, "endstone", "minecraft:dragon_breath", "minecraft:dragon_breath", 4,
                    "minecraft:ender_pearl", 16),
            gate("voidgate", 10, 1.6, "dragon", "nexium:nexium_ingot", 4, "minecraft:diamond", 1, "starseed_skies:nova_relic"),
            back(false, "terminal", 1, -1.6, "voidrelic", "nexium:crafting_terminal", 1),
            back(false, "diskdrive", 2, -1.6, "terminal", "nexium:disk_drive", 1),
            back(false, "disk", 3, -1.6, "diskdrive", "nexium:16k_storage_disk", 1),
            back(false, "controller", 4, -1.6, "disk", "nexium:drawer_controller", 1),
            back(false, "bigdisk", 5, -1.6, "controller", "nexium:64k_storage_disk", 1),
            back(false, "input", 6, -1.6, "bigdisk", "nexium:dimensional_input", 1),
            back(false, "output", 7, -1.6, "input", "nexium:dimensional_output", 1),
            back(false, "anchor", 8, -1.6, "output", "nexium:dimensional_anchor", 1),
            star("diamondbloom", 1, 3.2, "voidrelic", "starseed_skies:diamond_sapling", "starseed_skies:diamond_sapling", 1,
                    "minecraft:bone_meal", 8),
            star("diamonds", 2, 3.2, "diamondbloom", "nexium:diamond_nugget", "nexium:diamond_nugget", 36, "minecraft:lapis_lazuli", 8),
            star("emeraldbloom", 3, 3.2, "diamonds", "starseed_skies:emerald_sapling", "starseed_skies:emerald_sapling", 1,
                    "minecraft:bone_meal", 8),
            star("emeralds", 4, 3.2, "emeraldbloom", "minecraft:emerald", "minecraft:emerald", 8, "minecraft:redstone", 16),
            back(false, "barter", 5, 3.2, "emeralds", "nexium:piglin_barter", 1),
            star("netherite", 6, 3.2, "barter", "minecraft:netherite_ingot", "minecraft:netherite_ingot", 1, "minecraft:gold_ingot", 8),
            back(true, "nexium", 7, 3.2, "netherite", "nexium:nexium_ingot", 1),
            back(false, "temppad", 8, 3.2, "nexium", "nexium:temppad", 1));

    /**
     * The last age: something of every age, and the seed it all makes. The middle row is the way to New Dawn; the rows above and below
     * show off what was built, and take nothing.
     */
    public static final List<Quest> SUPERNOVA = List.of(
            milestone("novarelic", 0, 0, "voidgate", "starseed_skies:nova_relic", "starseed_skies:nova_relic", 1,
                    "minecraft:bone_meal", 16),
            star("light", 1, 0, "novarelic", "starseed_skies:stardust", "starseed_skies:stardust", 64, "minecraft:bone_meal", 16),
            star("weight", 2, 0, "light", "nexium:compressed_cobblestone", "nexium:compressed_cobblestone", 32,
                    "minecraft:iron_ingot", 16),
            star("novairon", 3, 0, "weight", "minecraft:iron_block", "minecraft:iron_block", 8, "minecraft:gold_ingot", 8),
            star("novacopper", 4, 0, "novairon", "minecraft:copper_block", "minecraft:copper_block", 8, "minecraft:redstone", 16),
            star("novagold", 5, 0, "novacopper", "minecraft:gold_block", "minecraft:gold_block", 8, "minecraft:emerald", 4),
            star("novadiamond", 6, 0, "novagold", "minecraft:diamond_block", "minecraft:diamond_block", 2, "minecraft:ender_pearl", 8),
            star("novaemerald", 7, 0, "novadiamond", "minecraft:emerald_block", "minecraft:emerald_block", 2,
                    "minecraft:gold_ingot", 8),
            // The seed, or the heart for someone who has already planted it
            new Quest("novaseed", 8.3, 0, true, "novaemerald", "starseed_skies:supernova_sapling", "#starseed_skies:supernova", 1,
                    "starseed_skies:supernova_sapling", 1, null, true, 0),
            back(false, "novaheart", 9.4, 0, "novaseed", "starseed_skies:supernova_heart", 1),
            gate(LAST, 10.5, 0, "novaheart", "starseed_skies:supernova_heart", 1, "starseed_skies:supernova_trophy", 1, null),
            back(false, "oldtool", 1, -1.7, "novarelic", "nexium:netherite_aiot", 1),
            back(false, "onetool", 2, -1.7, "oldtool", "nexium:nexium_aiot", 1),
            back(false, "liftoff", 3, -1.7, "onetool", "nexium:jetpack", 1),
            back(true, "flight", 4, -1.7, "liftoff", "nexium:nexium_jetpack", 1),
            back(false, "reactor", 5, -1.7, "flight", "nexium:redstone_reactor", 1),
            back(false, "sun", 6, -1.7, "reactor", "nexium:nexium_solar_panel", 1),
            back(false, "charge", 7, -1.7, "sun", "nexium:nexium_battery", 1),
            back(false, "vault", 8, -1.7, "charge", "nexium:nexium_storage_disk", 1),
            back(false, "nexiumblock", 1, 1.7, "novarelic", "nexium:nexium_block", 1),
            back(false, "bottomless", 2, 1.7, "nexiumblock", "nexium:nexium_barrel", 1),
            back(false, "armor", 3, 1.7, "bottomless", "nexium:nexium_chestplate", 1),
            back(false, "beacon", 4, 1.7, "armor", "minecraft:beacon", 1),
            back(false, "egg", 5, 1.7, "beacon", "minecraft:dragon_egg", 1),
            back(true, "wings", 6, 1.7, "egg", "minecraft:elytra", 1));

    public static final List<Chapter> CHAPTERS = List.of(new Chapter("driftwood", DRIFTWOOD), new Chapter("ember", EMBER),
            new Chapter("current", CURRENT), new Chapter("void", VOID), new Chapter("supernova", SUPERNOVA));

    /**
     * The Star Trees map: a column for each tree, its own star at the foot and above it what its harvest is handed in for. A column opens
     * with the chapter that brings in its tree.
     */
    public static final Chapter TREES = new Chapter("trees", trees());

    /** The middle of each of a Sieving map's three wheels, from the first, in units of the screen. It is set before the maps it makes. */
    public static final int[] WHEELS_AT = {0, 166, 332};

    /**
     * The two Sieving maps: a wheel of finds round each thing a sieve takes, three to a map, and on the first, along the foot, what they
     * are sifted with. They are not laid out in rows, so their places are worked out in units of the screen and given as the rows and
     * columns those come to.
     */
    public static final Chapter SIEVING = new Chapter("sieving", sieving());
    public static final Chapter DEEP_SIEVING = new Chapter("deepsieving", deepSieving());

    /** A Nexium map, and the name of each of its rows, from the top. */
    public record Tab(Chapter chapter, List<String> rows) {}

    /** The columns a row of a Nexium map has for its stars, and how far apart they are in units of the screen. */
    private static final int NEXIUM_COLUMNS = 10, NEXIUM_STEP = 40;
    /** What the stars that open with each chapter wait for, from the first: the gate of the chapter before. */
    private static final List<String> GATES = Arrays.asList(null, "gate", "embergate", "currentgate", "voidgate");
    /** The Nexium stars the rest of their row waits for. No line is drawn from them. */
    public static final Set<String> HUBS = Set.of("nx_backpack", "nx_nexium_ingot");

    /**
     * The four maps behind the chart's one Nexium entry, a row for each kind of thing. Every star shows something made, leaves it with the
     * player and pays stardust. A group of stars opens with a chapter; the stars of a ladder then light one after another.
     */
    public static final List<Tab> TABS = List.of(storage(), power(), farms(), gear());

    /** Every map of stars: the story's chapters, the Star Trees, Sieving and Nexium's. */
    public static final List<Chapter> MAPS = maps();

    /** What each of the mod's seeds is made from, in the order it goes into a crafting grid. A Starseed has no recipe. */
    public static final Map<String, List<String>> SEEDS = Map.of(
            "starseed_skies:stone_sapling", seed("starseed_skies:star_sapling", "starseed_skies:stardust"),
            "starseed_skies:iron_sapling", seed("starseed_skies:stone_sapling", "minecraft:iron_nugget"),
            "starseed_skies:copper_sapling", seed("starseed_skies:stone_sapling", "minecraft:copper_nugget"),
            "starseed_skies:gold_sapling", seed("starseed_skies:stone_sapling", "minecraft:gold_nugget"),
            "starseed_skies:diamond_sapling", seed("starseed_skies:stone_sapling", "nexium:diamond_nugget"),
            "starseed_skies:emerald_sapling", List.of("starseed_skies:stone_sapling", "minecraft:emerald"),
            "starseed_skies:supernova_sapling", List.of("minecraft:iron_block", "minecraft:nether_star", "minecraft:copper_block",
                    "nexium:compressed_cobblestone", "starseed_skies:star_sapling", "minecraft:gold_block", "minecraft:diamond_block",
                    "starseed_skies:stardust", "minecraft:emerald_block"));

    /** A seed and four of something. */
    private static List<String> seed(String from, String four) {
        return List.of(from, four, four, four, four);
    }

    private static List<Quest> trees() {
        List<Quest> stars = new ArrayList<>();
        tree(stars, 0, "starwood", "star_sapling", null, "starseed_skies:star_log", 16, 64, 256);
        tree(stars, 1, "stonebloom", "stone_sapling", null, "starseed_skies:pebble", 32, 128, 512);
        tree(stars, 2, "ironbloom", "iron_sapling", "gate", "minecraft:iron_nugget", 32, 128, 512);
        tree(stars, 3, "copperbloom", "copper_sapling", "gate", "minecraft:copper_nugget", 32, 128, 512);
        tree(stars, 4, "goldbloom", "gold_sapling", "gate", "minecraft:gold_nugget", 32, 128, 512);
        tree(stars, 5, "diamondbloom", "diamond_sapling", "currentgate", "nexium:diamond_nugget", 16, 64, 256);
        tree(stars, 6, "emeraldbloom", "emerald_sapling", "currentgate", "minecraft:emerald", 4, 16, 64);
        tree(stars, 7, "supernova", "supernova_sapling", "voidgate", null);
        return List.copyOf(stars);
    }

    private static void tree(List<Quest> stars, int column, String id, String sapling, String opens, String harvest, int... counts) {
        String seed = "starseed_skies:" + sapling, before = "grow_" + id;
        stars.add(new Quest(before, column, 0, true, opens, seed, null, 0, null, 0, null, false, 0));
        String[] rewards = {"minecraft:bone_meal", seed, "starseed_skies:stardust"};
        int[] amounts = {8, 4, 16};
        for (int step = 0; step < counts.length; step++) {
            String star = id + "_" + (step + 1);
            stars.add(star(star, column, -(step + 1), before, harvest, harvest, counts[step], rewards[step], amounts[step]));
            before = star;
        }
    }

    private static List<Chapter> maps() {
        List<Chapter> maps = new ArrayList<>(CHAPTERS);
        maps.add(TREES);
        maps.add(SIEVING);
        maps.add(DEEP_SIEVING);
        for (Tab tab : TABS) maps.add(tab.chapter());
        return List.copyOf(maps);
    }

    /** Stars that open with one chapter: a ladder, or a handful in any order. Each entry is a Nexium item and the stardust it pays. */
    private record Group(int chapter, boolean ladder, String entries) {}

    private static Group ladder(int chapter, String entries) {
        return new Group(chapter, true, entries);
    }

    private static Group loose(int chapter, String entries) {
        return new Group(chapter, false, entries);
    }

    /** A row of a Nexium map: its groups left to right, with what room there is between them. */
    private static void shelf(List<Quest> stars, int row, Group... groups) {
        int size = 0;
        for (Group group : groups) size += group.entries().split(" ").length;
        double gap = groups.length < 2 ? 0 : Math.min(1.0, (double) (NEXIUM_COLUMNS - size) / (groups.length - 1));
        double column = 0;
        String hub = null;
        for (Group group : groups) {
            String before = null;
            for (String entry : group.entries().split(" ")) {
                String[] parts = entry.split("\\*");
                String parent = group.ladder() && before != null ? before : hub != null ? hub : GATES.get(group.chapter() - 1);
                Quest quest = shown(parts[0], column((int) Math.round(column * NEXIUM_STEP)), row, parent, Integer.parseInt(parts[1]));
                stars.add(quest);
                if (quest.big()) hub = quest.id();
                before = quest.id();
                column++;
            }
            column += gap;
        }
    }

    /** A Nexium star. {@code item} is what it shows, or "drawer" for a drawer of any wood and size. */
    private static Quest shown(String item, double x, double y, String parent, int pays) {
        String id = "nx_" + item, icon = "nexium:" + (item.equals("drawer") ? "oak_drawer_1x1" : item);
        String needs = item.equals("drawer") ? "#nexium:drawers" : icon;
        boolean big = HUBS.contains(id) || item.equals("farm_assembler");
        return new Quest(id, x, y, big, parent, icon, needs, 1, "starseed_skies:stardust", pays, null, true, 0);
    }

    private static Tab storage() {
        List<Quest> stars = new ArrayList<>();
        shelf(stars, 0, ladder(1, "drawer*2 compacting_drawer*4 drawer_controller*8"), loose(2, "padlock*2 lock_upgrade*2 trash_can*2"),
                loose(4, "controller_slave*8"));
        shelf(stars, 1, ladder(2, "iron_capacity_upgrade*2 gold_capacity_upgrade*4 diamond_capacity_upgrade*8 emerald_capacity_upgrade*8 "
                + "netherite_capacity_upgrade*8 nexium_capacity_upgrade*16"), loose(4, "void_upgrade*8"));
        shelf(stars, 2, ladder(2, "iron_barrel*2 gold_barrel*4 diamond_barrel*8 emerald_barrel*8 netherite_barrel*8 nexium_barrel*16"));
        shelf(stars, 3, ladder(1, "storage_connector*2 crafting_terminal*4 disk_drive*4 16k_storage_disk*4 64k_storage_disk*4 "
                + "256k_storage_disk*8 1m_storage_disk*8 nexium_storage_disk*16"), loose(3, "filtered_connector*4"));
        shelf(stars, 4, ladder(3, "blank_pattern*4 pattern_encoder*4 autocrafter*4 autocraft_monitor*4"),
                loose(4, "crafting_storage_tablet*8 dimensional_input*8 dimensional_output*8"));
        shelf(stars, 5, ladder(2, "iron_fluid_tank*2 gold_fluid_tank*4 diamond_fluid_tank*8 nexium_fluid_tank*16"),
                loose(3, "fluid_drawer_1x1*4 fluid_intake*4"));
        return new Tab(new Chapter("storage", List.copyOf(stars)), List.of("drawers", "upgrades", "barrels", "network", "crafting", "tanks"));
    }

    private static Tab power() {
        List<Quest> stars = new ArrayList<>();
        shelf(stars, 0, ladder(2, "combustion_generator*2 nexium_combustion_generator*16"),
                loose(3, "nexus_furnace*4 power_meter*4 freezer*4 water_spring*8 lava_spring*8"));
        shelf(stars, 1, ladder(4, "thermal_generator*8 advanced_thermal_generator*8 nexium_thermal_generator*16"));
        shelf(stars, 2, ladder(4, "solar_panel*8 nexium_solar_panel*16"), ladder(5, "redstone_fuel_rod*16 redstone_reactor*16"));
        shelf(stars, 3, ladder(3, "iron_battery*4 gold_battery*4 diamond_battery*8 nexium_battery*16"), loose(3, "charging_station*4"));
        shelf(stars, 4, ladder(3, "iron_cell*4 gold_cell*4 diamond_cell*8 nexium_cell*16"));
        shelf(stars, 5, ladder(3, "conduit*4 advanced_conduit*8 nexium_conduit*16"),
                loose(3, "conduit_wrench*4 conduit_speed_upgrade*4 transfer_speed_upgrade*8 basic_filter*4 advanced_filter*4"));
        return new Tab(new Chapter("power", List.copyOf(stars)), List.of("machines", "thermal", "sun", "batteries", "cells", "conduits"));
    }

    /** The Farm Assembler builds every farm here, so it stands alone to their left. */
    private static Tab farms() {
        List<Quest> stars = new ArrayList<>();
        stars.add(shown("farm_assembler", column(-130), 2, GATES.get(2), 4));
        shelf(stars, 0, loose(3, "sugar_cane_farm*4 crop_farm*4 bamboo_farm*4 gourd_farm*4 moss_farm*4 tree_farm*4"));
        shelf(stars, 1, loose(3, "livestock_farm*4 bee_farm*4 froglight_farm*4 ocean_farm*4 villager_breeder*4"));
        shelf(stars, 2, loose(3, "captured_mob*2 monster_farm*4 iron_farm*4 slime_farm*4 witch_farm*4 xp_farm*4 hostile_mob_switch*4"));
        shelf(stars, 3, loose(4, "nether_wart_farm*8 nether_mob_farm*8 piglin_barter*8 zombified_piglin_farm*8 wither_skeleton_farm*8 "
                + "shulker_farm*8"));
        shelf(stars, 4, loose(3, "generator_farm*4"), loose(4, "gem_farm*8"));
        return new Tab(new Chapter("farms", List.copyOf(stars)), List.of("fields", "pens", "monsters", "nether", "works"));
    }

    private static Tab gear() {
        List<Quest> stars = new ArrayList<>();
        shelf(stars, 0, ladder(1, "stone_aiot*2 copper_aiot*2 iron_aiot*4 golden_aiot*4 diamond_aiot*8 netherite_aiot*8 nexium_aiot*16"));
        shelf(stars, 1, ladder(2, "iron_builder*4 diamond_builder*8 netherite_builder*8 nexium_builder*16"),
                ladder(3, "iron_jetpack*4 jetpack*8 nexium_jetpack*16"), loose(4, "bedrock_breaker_elixir*8"));
        shelf(stars, 2, loose(2, "backpack*2"), loose(2, "auto_torch_module*4 restocking_module*8 feeding_module*4 crafting_module*2 "
                + "compacting_module*4 sort_module*4 magnet_module*4 void_module*8 stacking_module*16"));
        shelf(stars, 3, loose(5, "nexium_ingot*16 nexium_block*16 nexium_helmet*16 nexium_chestplate*16 nexium_leggings*16 nexium_boots*16 "
                + "nexium_shield*16 nexium_shears*16"));
        shelf(stars, 4, loose(5, "nexium_sword*16 nexium_spear*16 nexium_mace*16 nexium_trident*16 nexium_bow*16 nexium_crossbow*16 "
                + "nexium_dog_armor*16 nexium_horse_armor*16 nexium_nautilus_armor*16"));
        shelf(stars, 5, loose(1, "magnet*2"), loose(3, "enchanted_grindstone*4 elevator*4 nexus_link_module*8"),
                loose(4, "reinforced_glass*4 dimensional_anchor*8 temppad*16"), ladder(3, "large_sponge*4 huge_sponge*8 giant_sponge*8"));
        return new Tab(new Chapter("gear", List.copyOf(stars)), List.of("multitools", "build", "backpack", "armour", "arms", "gadgets"));
    }

    /** How far out a Sieving wheel's finds are from its middle, in units of the screen. */
    public static final int WHEEL = 60;
    /** Where the row of tools begins, how far apart they are and how far below the wheels' middles. */
    private static final int TOOLS_AT = -51, TOOLS_APART = 62, TOOLS_DOWN = 103;

    private static List<Quest> sieving() {
        List<Quest> stars = new ArrayList<>();
        wheel(stars, 0, "sift_gravel", "minecraft:gravel", SieveTable.GRAVEL,
                new String[] {"flint", "coal", "iron", "copper", "gold", "redstone", "lapis", "amethyst", "deepslate", "heavycore"},
                new int[] {32, 32, 32, 32, 8, 16, 8, 4, 16, 1});
        wheel(stars, 1, "sift_sand", "minecraft:sand", SieveTable.SAND,
                new String[] {"cane", "cactus", "kelp", "bamboo", "pickle", "cocoa", "sponge", "nautilus"},
                new int[] {16, 8, 8, 4, 4, 4, 4, 1});
        wheel(stars, 2, "sift_dirt", "minecraft:dirt", SieveTable.DIRT,
                new String[] {"pebble", "wheat", "beetroot", "pumpkin", "melon", "stardust", "berries", "moss"},
                new int[] {64, 16, 8, 4, 4, 8, 4, 4});
        // The row of tools only looks. The Auto Sieve follows the sieve, not the best mesh; it comes before the meshes here so that
        // their lines are drawn over its long one
        tool(stars, 0, "sift_woodenhammer", null, "starseed_skies:wooden_hammer");
        tool(stars, 1, "sift_stonehammer", "sift_woodenhammer", "starseed_skies:stone_hammer");
        tool(stars, 2, "sift_sieve", "sift_stonehammer", "starseed_skies:sieve");
        tool(stars, 7, "sift_autosieve", "sift_sieve", "starseed_skies:auto_sieve");
        tool(stars, 3, "sift_stringmesh", "sift_sieve", "starseed_skies:string_mesh");
        tool(stars, 4, "sift_flintmesh", "sift_stringmesh", "starseed_skies:flint_mesh");
        tool(stars, 5, "sift_ironmesh", "sift_flintmesh", "starseed_skies:iron_mesh");
        tool(stars, 6, "sift_diamondmesh", "sift_ironmesh", "starseed_skies:diamond_mesh");
        return List.copyOf(stars);
    }

    /** The materials that take more getting: clay and the Nether's two. */
    private static List<Quest> deepSieving() {
        List<Quest> stars = new ArrayList<>();
        wheel(stars, 0, "sift_clay", "minecraft:clay", SieveTable.CLAY,
                new String[] {"oak", "spruce", "birch", "jungle", "acacia", "darkoak", "cherry", "mangrove"},
                new int[] {4, 4, 4, 4, 4, 4, 4, 4});
        wheel(stars, 1, "sift_soulsand", "minecraft:soul_sand", SieveTable.SOUL_SAND,
                new String[] {"quartz", "glowstone", "bone", "wart", "crimson", "warped", "breeze"}, new int[] {32, 16, 16, 16, 4, 4, 1});
        wheel(stars, 2, "sift_soulsoil", "minecraft:soul_soil", SieveTable.SOUL_SOIL,
                new String[] {"gunpowder", "blaze", "weeping", "twisting", "tear", "crimsonnylium", "warpednylium", "echo"},
                new int[] {16, 8, 4, 4, 4, 4, 4, 1});
        return List.copyOf(stars);
    }

    /** What is sifted in the middle, and round it a star for each thing it can hold, in the order of the table. */
    private static void wheel(List<Quest> stars, int place, String hub, String material, List<SieveTable.Drop> table, String[] ids,
            int[] counts) {
        int at = WHEELS_AT[place];
        stars.add(back(true, hub, column(at), 0, null, material, 1));
        for (int i = 0; i < table.size(); i++) {
            double angle = Math.toRadians(-90 + i * 360.0 / table.size());
            SieveTable.Drop drop = table.get(i);
            // The rarer the find, the more it pays
            int pays = drop.chance() <= 0.03 ? 32 : drop.chance() < 0.15 ? 24 : 16;
            stars.add(new Quest("sift_" + ids[i], column(at + (int) Math.round(WHEEL * Math.cos(angle))),
                    row((int) Math.round(WHEEL * Math.sin(angle))), false, hub, drop.item(), drop.item(), counts[i], material, pays,
                    null, false, drop.chance() <= 0.03 ? 2 : 0));
        }
    }

    private static void tool(List<Quest> stars, int place, String id, String parent, String item) {
        stars.add(back(false, id, column(TOOLS_AT + place * TOOLS_APART), row(TOOLS_DOWN), parent, item, 1));
    }

    /** A distance across the Sieving map in units of the screen, as columns. */
    private static double column(int units) {
        return units / 44.0;
    }

    private static double row(int units) {
        return units / 36.0;
    }

    /**
     * A tree's own star: it takes and gives nothing, and lights by itself once the tree its icon names has grown in the world.
     */
    public static boolean grows(Quest quest) {
        return quest.reward() == null;
    }

    /** The chapter that lighting this star opens, or null. */
    public static Chapter openedBy(String star) {
        for (Chapter chapter : CHAPTERS) {
            if (star.equals(chapter.quests().getFirst().parent())) return chapter;
        }
        return null;
    }

    private static Quest star(String id, double x, double y, String parent, String icon, String needs, int count, String reward,
            int rewardCount) {
        return new Quest(id, x, y, false, parent, icon, needs, count, reward, rewardCount, null, false, 0);
    }

    private static Quest milestone(String id, double x, double y, String parent, String icon, String needs, int count, String reward,
            int rewardCount) {
        return new Quest(id, x, y, true, parent, icon, needs, count, reward, rewardCount, null, false, 0);
    }

    /** A star that shows you made something: it looks, and leaves it with you, with whatever it holds or is enchanted with. */
    private static Quest back(boolean big, String id, double x, double y, String parent, String item, int count) {
        return new Quest(id, x, y, big, parent, item, item, count, item, count, null, true, 0);
    }

    /** A chapter's last big star, which also hands out the next chapter's relic, if there is a next chapter. */
    private static Quest gate(String id, double x, double y, String parent, String needs, int count, String reward, int rewardCount,
            String relic) {
        return new Quest(id, x, y, true, parent, "minecraft:nether_star", needs, count, reward, rewardCount, relic, false, 0);
    }

    /** The star with this id, or null. */
    public static Quest find(String id) {
        for (Chapter chapter : MAPS) {
            for (Quest quest : chapter.quests()) {
                if (quest.id().equals(id)) return quest;
            }
        }
        return null;
    }

    /**
     * Whether a chapter's map can be looked at yet: one of the stars that wait for nothing on it, or for nothing at all, can open. A
     * chapter of the story has one such star, its first; a Nexium map has one for each group, and any of them shows it.
     */
    public static boolean unlocked(Chapter chapter, Set<String> lit) {
        return chapter.quests().stream().map(Quest::parent)
                .filter(parent -> parent == null || chapter.quests().stream().noneMatch(quest -> quest.id().equals(parent)))
                .anyMatch(parent -> parent == null || lit.contains(parent));
    }

    /** A star that only looks, yet pays for it: the Nexium maps' stars, whose stardust is claimed like any other reward. */
    public static boolean paysForShowing(Quest quest) {
        return quest.keeps() && "starseed_skies:stardust".equals(quest.reward());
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
