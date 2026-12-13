import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Writes the mod's JSON (models, block states, loot tables, recipes, tags, world type, words) into src/main/resources.
 * The output is committed; run this again after changing it: {@code java tools/GenData.java}.
 * Textures are Minecraft's own except where approved art is in textures/; new art goes in only once approved.
 */
public class GenData {
    static final String NS = "starseed_skies";
    static final Path RES = Path.of("src/main/resources");

    public static void main(String[] args) throws IOException {
        blockModels();
        itemModels();
        loot();
        recipes();
        tags();
        world();
        lang();
    }

    // ---- models

    static void blockModels() throws IOException {
        state("star_log", """
                {"variants": {
                  "axis=y": {"model": "starseed_skies:block/star_log"},
                  "axis=z": {"model": "starseed_skies:block/star_log", "x": 90},
                  "axis=x": {"model": "starseed_skies:block/star_log", "x": 90, "y": 90}}}""");
        model("block/star_log", """
                {"parent": "minecraft:block/cube_column",
                 "textures": {"end": "starseed_skies:block/star_log_top", "side": "starseed_skies:block/star_log"}}""");
        simple("star_leaves", "minecraft:block/leaves", "all", "starseed_skies:block/star_leaves");
        simple("stone_leaves", "minecraft:block/leaves", "all", "starseed_skies:block/stone_leaves");
        simple("star_sapling", "minecraft:block/cross", "cross", "starseed_skies:block/star_sapling");
        simple("stone_sapling", "minecraft:block/cross", "cross", "starseed_skies:block/stone_sapling");

        StringBuilder variants = new StringBuilder();
        for (boolean mesh : new boolean[] {false, true}) {
            for (String load : new String[] {"empty", "gravel", "dirt"}) {
                String name = "sieve" + (mesh ? "_mesh" : "") + (load.equals("empty") ? "" : "_" + load);
                for (int progress = 0; progress < 8; progress++) {
                    if (!variants.isEmpty()) variants.append(",\n");
                    variants.append("\"mesh=").append(mesh).append(",load=").append(load).append(",progress=").append(progress)
                            .append("\": {\"model\": \"starseed_skies:block/").append(name).append("\"}");
                }
                sieveModel(name, mesh, load);
            }
        }
        state("sieve", "{\"variants\": {\n" + variants + "}}");
    }

    static void sieveModel(String name, boolean mesh, String load) throws IOException {
        List<String> elements = new ArrayList<>();
        for (int[] leg : new int[][] {{0, 0}, {14, 0}, {0, 14}, {14, 14}}) {
            // The underside of a leg shows its stone shoe
            elements.add(box(leg[0], 0, leg[1], leg[0] + 2, 10, leg[1] + 2, "#side")
                    .replace("\"down\": {\"texture\": \"#side\"", "\"down\": {\"uv\": [0, 14, 2, 16], \"texture\": \"#side\""));
        }
        for (int[] rail : new int[][] {{0, 0, 16, 2}, {0, 14, 16, 16}, {0, 2, 2, 14}, {14, 2, 16, 14}}) {
            elements.add(box(rail[0], 10, rail[1], rail[2], 12, rail[3], "#side")
                    .replace("\"down\": {\"texture\": \"#side\"", "\"down\": {\"texture\": \"#top\"")
                    .replace("\"up\": {\"texture\": \"#side\"", "\"up\": {\"texture\": \"#top\""));
        }
        if (mesh) elements.add(box(2, 10, 2, 14, 10, 14, "#mesh"));
        if (!load.equals("empty")) elements.add(box(2, 10, 2, 14, 14, 14, "#load"));
        String loadTexture = load.equals("dirt") ? "minecraft:block/dirt" : "minecraft:block/gravel";
        model("block/" + name, "{\"parent\": \"minecraft:block/block\", \"textures\": {"
                + "\"particle\": \"starseed_skies:block/sieve_frame_top\", "
                + "\"top\": \"starseed_skies:block/sieve_frame_top\", \"side\": \"starseed_skies:block/sieve_frame_side\", "
                + "\"mesh\": \"starseed_skies:block/sieve_mesh\", \"load\": \"" + loadTexture + "\"},\n"
                + "\"elements\": [\n" + String.join(",\n", elements) + "]}");
    }

    static String box(int x1, int y1, int z1, int x2, int y2, int z2, String texture) {
        StringBuilder faces = new StringBuilder();
        for (String face : new String[] {"down", "up", "north", "south", "west", "east"}) {
            if (!faces.isEmpty()) faces.append(", ");
            faces.append('"').append(face).append("\": {\"texture\": \"").append(texture).append("\"}");
        }
        return "{\"from\": [" + x1 + ", " + y1 + ", " + z1 + "], \"to\": [" + x2 + ", " + y2 + ", " + z2 + "], \"faces\": {" + faces + "}}";
    }

    static void simple(String name, String parent, String key, String texture) throws IOException {
        state(name, "{\"variants\": {\"\": {\"model\": \"starseed_skies:block/" + name + "\"}}}");
        model("block/" + name, "{\"parent\": \"" + parent + "\", \"textures\": {\"" + key + "\": \"" + texture + "\"}}");
    }

    static void itemModels() throws IOException {
        for (String block : new String[] {"star_log", "sieve"}) itemDefinition(block, NS + ":block/" + block);
        for (String leaves : new String[] {"star_leaves", "stone_leaves"}) itemDefinition(leaves, NS + ":block/" + leaves);
        flatItem("star_sapling", NS + ":block/star_sapling");
        flatItem("stone_sapling", NS + ":block/stone_sapling");
        flatItem("stardust", NS + ":item/stardust");
        flatItem("pebble", NS + ":item/pebble");
        flatItem("string_mesh", NS + ":item/string_mesh");
        flatItem("star_chart", NS + ":item/star_chart");
        flatItem("wooden_crook", NS + ":item/wooden_crook");
        flatItem("stone_crook", NS + ":item/stone_crook");
        flatItem("wooden_hammer", NS + ":item/wooden_hammer");
        flatItem("stone_hammer", NS + ":item/stone_hammer");
    }

    static void flatItem(String name, String texture) throws IOException {
        String parent = name.contains("crook") || name.contains("hammer") ? "minecraft:item/handheld" : "minecraft:item/generated";
        model("item/" + name, "{\"parent\": \"" + parent + "\", \"textures\": {\"layer0\": \"" + texture + "\"}}");
        itemDefinition(name, NS + ":item/" + name);
    }

    static void itemDefinition(String name, String model) throws IOException {
        write("assets/" + NS + "/items/" + name + ".json", "{\"model\": {\"type\": \"minecraft:model\", \"model\": \"" + model + "\"}}");
    }

    // ---- loot

    static final String SHEARS_OR_SILK = "{\"type\": \"minecraft:any_of\", \"terms\": [\"minecraft:tool/can_shear\", \"minecraft:tool/can_silk_touch\"]}";
    static final String CROOK = "{\"type\": \"minecraft:match_tool\", \"predicate\": {\"items\": \"#starseed_skies:crooks\"}}";
    static final String NOT_CUT = "{\"type\": \"minecraft:inverted\", \"term\": " + SHEARS_OR_SILK + "}";

    static void loot() throws IOException {
        for (String name : new String[] {"star_log", "star_sapling", "stone_sapling"}) {
            table(name, pool("minecraft:survives_explosion", item(NS + ":" + name)));
        }
        table("star_leaves",
                leafBlock("star_leaves"),
                pool(notCutAnd(CROOK), item(NS + ":star_sapling", 0.25)),
                pool(notCutAnd(not(CROOK)), item(NS + ":star_sapling", 0.06)),
                pool(notCutAnd(CROOK), item(NS + ":stardust", 0.25)),
                pool(notCutAnd(CROOK), item("minecraft:string", 0.15)),
                pool(NOT_CUT, item("minecraft:stick", 0.04)),
                pool(NOT_CUT, item("minecraft:apple", 0.02)));
        table("stone_leaves",
                leafBlock("stone_leaves"),
                pool(notCutAnd(CROOK), item(NS + ":pebble", 0.75)),
                pool(notCutAnd(not(CROOK)), item(NS + ":pebble", 0.30)),
                pool(notCutAnd(CROOK), item(NS + ":stone_sapling", 0.15)),
                pool(notCutAnd(not(CROOK)), item(NS + ":stone_sapling", 0.05)));

        String meshed = "{\"type\": \"minecraft:match_block\", \"blocks\": \"starseed_skies:sieve\", \"state\": {\"mesh\": \"true\"}}";
        table("sieve",
                pool("minecraft:survives_explosion", item(NS + ":sieve")),
                pool(meshed, item(NS + ":string_mesh")),
                pool(loaded("gravel"), item("minecraft:gravel")),
                pool(loaded("dirt"), item("minecraft:dirt")));
    }

    static String loaded(String load) {
        return "{\"type\": \"minecraft:match_block\", \"blocks\": \"starseed_skies:sieve\", \"state\": {\"load\": \"" + load + "\"}}";
    }

    static String leafBlock(String name) {
        return "{\"rolls\": 1, \"condition\": " + SHEARS_OR_SILK + ", \"entries\": [" + item(NS + ":" + name) + "]}";
    }

    static String not(String term) {
        return "{\"type\": \"minecraft:inverted\", \"term\": " + term + "}";
    }

    static String notCutAnd(String term) {
        return "{\"type\": \"minecraft:all_of\", \"terms\": [" + NOT_CUT + ", " + term + "]}";
    }

    static String item(String id) {
        return "{\"type\": \"minecraft:item\", \"name\": \"" + id + "\"}";
    }

    static String item(String id, double chance) {
        return "{\"type\": \"minecraft:item\", \"name\": \"" + id + "\", \"condition\": {\"type\": \"minecraft:random_chance\", \"chance\": " + chance + "}}";
    }

    static String pool(String condition, String entry) {
        String value = condition.startsWith("{") ? condition : "{\"type\": \"" + condition + "\"}";
        return "{\"rolls\": 1, \"condition\": " + value + ", \"entries\": [" + entry + "]}";
    }

    static void table(String block, String... pools) throws IOException {
        write("data/" + NS + "/loot_table/blocks/" + block + ".json",
                "{\"type\": \"minecraft:block\", \"pools\": [\n" + String.join(",\n", pools) + "]}");
    }

    // ---- recipes

    static void recipes() throws IOException {
        shaped("wooden_crook", NS + ":wooden_crook", Map.of("S", "minecraft:stick"), "SS", " S", " S");
        shaped("stone_crook", NS + ":stone_crook", Map.of("C", "minecraft:cobblestone", "S", "minecraft:stick"), "CC", " S", " S");
        shaped("wooden_hammer", NS + ":wooden_hammer", Map.of("P", "#minecraft:planks", "S", "minecraft:stick"), " P ", " SP", "S  ");
        shaped("stone_hammer", NS + ":stone_hammer", Map.of("C", "minecraft:cobblestone", "S", "minecraft:stick"), " C ", " SC", "S  ");
        shaped("sieve", NS + ":sieve", Map.of("P", "#minecraft:planks", "S", "minecraft:stick"), "P P", "PPP", "S S");
        shaped("string_mesh", NS + ":string_mesh", Map.of("T", "minecraft:string", "S", "minecraft:stick"), "STS", "STS", "STS");
        shaped("cobblestone_from_pebbles", "minecraft:cobblestone", Map.of("P", NS + ":pebble"), "PP", "PP");
        write("data/" + NS + "/recipe/stone_sapling.json", """
                {"type": "minecraft:crafting_shapeless", "category": "misc",
                 "ingredients": ["starseed_skies:star_sapling", "starseed_skies:stardust", "starseed_skies:stardust",
                   "starseed_skies:stardust", "starseed_skies:stardust"],
                 "result": {"id": "starseed_skies:stone_sapling"}}""");
    }

    static void shaped(String name, String result, Map<String, String> key, String... pattern) throws IOException {
        StringBuilder keys = new StringBuilder();
        for (var entry : new java.util.TreeMap<>(key).entrySet()) {
            if (!keys.isEmpty()) keys.append(", ");
            keys.append('"').append(entry.getKey()).append("\": \"").append(entry.getValue()).append('"');
        }
        write("data/" + NS + "/recipe/" + name + ".json",
                "{\"type\": \"minecraft:crafting_shaped\", \"category\": \"misc\", \"pattern\": [\"" + String.join("\", \"", pattern)
                        + "\"], \"key\": {" + keys + "}, \"result\": {\"id\": \"" + result + "\"}}");
    }

    // ---- tags

    static void tags() throws IOException {
        // Star logs are oak logs, so they make oak planks and everything that follows from them
        for (String kind : new String[] {"block", "item"}) {
            tag("minecraft/tags/" + kind + "/oak_logs", NS + ":star_log");
            tag("minecraft/tags/" + kind + "/leaves", NS + ":star_leaves", NS + ":stone_leaves");
            tag("minecraft/tags/" + kind + "/saplings", NS + ":star_sapling", NS + ":stone_sapling");
        }
        tag("minecraft/tags/block/mineable/hoe", NS + ":star_leaves", NS + ":stone_leaves");
        tag("minecraft/tags/block/mineable/axe", NS + ":sieve");
        tag(NS + "/tags/item/crooks", NS + ":wooden_crook", NS + ":stone_crook");
        tag("minecraft/tags/worldgen/world_preset/normal", NS + ":starseed");
    }

    static void tag(String path, String... values) throws IOException {
        int slash = path.indexOf('/');
        write("data/" + path.substring(0, slash) + path.substring(slash) + ".json",
                "{\"values\": [\"" + String.join("\", \"", values) + "\"]}");
    }

    // ---- world

    static void world() throws IOException {
        tree("starwood", "star_leaves", 4);
        tree("stonebloom", "stone_leaves", 3);
        write("data/" + NS + "/worldgen/biome/starsea.json", """
                {"attributes": {"minecraft:visual/sky_color": "#7ba4ff"},
                 "carvers": [], "features": [], "has_precipitation": false, "temperature": 0.8, "downfall": 0.4,
                 "effects": {"water_color": "#3f76e4"}}""");
        write("data/" + NS + "/worldgen/world_preset/starseed.json", """
                {"dimensions": {
                  "minecraft:overworld": {"type": "minecraft:overworld", "generator": {"type": "minecraft:flat", "settings": {
                    "biome": "starseed_skies:starsea", "features": false, "lakes": false, "layers": [],
                    "structure_overrides": ["minecraft:strongholds"]}}},
                  "minecraft:the_nether": {"type": "minecraft:the_nether", "generator": {"type": "minecraft:noise",
                    "biome_source": {"type": "minecraft:multi_noise", "preset": "minecraft:nether"}, "settings": "minecraft:nether"}},
                  "minecraft:the_end": {"type": "minecraft:the_end", "generator": {"type": "minecraft:noise",
                    "biome_source": {"type": "minecraft:the_end"}, "settings": "minecraft:end"}}}}""");
    }

    static void tree(String name, String leaves, int height) throws IOException {
        write("data/" + NS + "/worldgen/feature/" + name + ".json", """
                {"type": "minecraft:tree", "below_trunk_provider": "minecraft:soil_beneath_tree", "decorators": [],
                 "ignore_vines": true, "minimum_size": {"type": "minecraft:two_layers_feature_size"},
                 "foliage_placer": {"type": "minecraft:blob_foliage_placer", "height": 3, "offset": 0, "radius": 2},
                 "foliage_provider": {"id": "starseed_skies:%s", "properties": {"distance": "7", "persistent": "false", "waterlogged": "false"}},
                 "trunk_placer": {"type": "minecraft:straight_trunk_placer", "base_height": %d, "height_rand_a": 1, "height_rand_b": 0},
                 "trunk_provider": {"id": "starseed_skies:star_log", "properties": {"axis": "y"}}}""".formatted(leaves, height));
    }

    // ---- words

    static void lang() throws IOException {
        Map<String, String> words = new LinkedHashMap<>();
        words.put("itemGroup.starseed_skies", "Starseed Skies");
        words.put("generator.starseed_skies.starseed", "Starseed Skies");
        words.put("biome.starseed_skies.starsea", "Star Sea");
        words.put("block.starseed_skies.star_log", "Starwood Log");
        words.put("block.starseed_skies.star_leaves", "Starwood Leaves");
        words.put("block.starseed_skies.star_sapling", "Starseed");
        words.put("block.starseed_skies.stone_leaves", "Stonebloom Leaves");
        words.put("block.starseed_skies.stone_sapling", "Stonebloom Seed");
        words.put("block.starseed_skies.sieve", "Sieve");
        words.put("item.starseed_skies.stardust", "Stardust");
        words.put("item.starseed_skies.pebble", "Pebble");
        words.put("item.starseed_skies.string_mesh", "String Mesh");
        words.put("item.starseed_skies.wooden_crook", "Wooden Crook");
        words.put("item.starseed_skies.stone_crook", "Stone Crook");
        words.put("item.starseed_skies.wooden_hammer", "Wooden Hammer");
        words.put("item.starseed_skies.stone_hammer", "Stone Hammer");
        words.put("item.starseed_skies.star_chart", "Star Chart");
        chartWords(words);
        words.put("screen.starseed_skies.title.new_world", "New Starseed World");
        words.put("screen.starseed_skies.title.tagline", "everything grows from one seed");
        StringBuilder out = new StringBuilder("{\n");
        for (var entry : words.entrySet()) {
            out.append("  \"").append(entry.getKey()).append("\": \"").append(entry.getValue()).append("\",\n");
        }
        out.setLength(out.length() - 2);
        write("assets/" + NS + "/lang/en_us.json", out.append("\n}").toString());
    }

    /** The star chart's words. The stars themselves are in src/main/java/net/starseed/quest/Chart.java. */
    static void chartWords(Map<String, String> words) {
        words.put("key.category.starseed_skies.main", "Starseed Skies");
        words.put("key.starseed_skies.star_chart", "Open Star Chart");
        String screen = "screen.starseed_skies.chart";
        words.put(screen, "Star Chart");
        for (String[] line : new String[][] {{"title", "STAR CHART"}, {"group.story", "Story"}, {"chapter.driftwood", "I. Driftwood"},
                {"chapter.ember", "II. Ember"}, {"chapter.current", "III. Current"}, {"chapter.void", "IV. Void"},
                {"chapter.supernova", "V. Supernova"}, {"group.growth", "Growth"}, {"chapter.trees", "Star Trees"},
                {"group.production", "Production"}, {"chapter.sieving", "Sieving"}, {"group.storage", "Storage & Power"},
                {"chapter.nexium", "Nexium"}, {"group.challenges", "Challenges"}, {"chapter.trophies", "Trophies"},
                {"lit", "%s of %s stars lit"}, {"needs", "Needs"}, {"needs_nothing", "Needs nothing"}, {"reward", "Reward"},
                {"pin", "Right-click a star to pin it"}, {"locked", "Light the star before this one first"},
                {"light", "Click the star to light it"}, {"hand_in", "Click the star to hand these in"}, {"short", "You have %s of %s"},
                {"claim", "Click the star to claim your reward"}, {"claimed", "Claimed"}, {"no_room", "Make room in your inventory first"},
                {"other_world", "The star chart only works in Starseed Skies worlds"}}) {
            words.put(screen + "." + line[0], line[1]);
        }
        for (String[] star : new String[][] {
                {"start", "A Single Star-Seed", "One rock, one chest, and the dark all around."},
                {"chest", "Supplies", "The chest holds two Starseeds, bone meal and bread. It is all you get, so spend it well."},
                {"plant", "Put Down Roots", "Plant a Starseed on the soil and feed it bone meal. Bring back a Starwood Log."},
                {"logs", "Timber", "Starwood counts as oak in every recipe. Bring three logs."},
                {"planks", "Boards", "Turn logs into planks. Four will do."},
                {"crook", "The Crook", "Four sticks make a crook. Break leaves with it for seeds, stardust and string. The star keeps it, so make two."},
                {"seeds", "Scatter", "Use the crook on Starwood leaves. Bring four Starseeds."},
                {"string", "Threads", "The leaves hide string. Bring two."},
                {"stardust", "Stardust", "Sometimes a leaf leaves a little light behind. Bring four."},
                {"stonebloom", "A Stone That Grows", "Press four stardust into a Starseed. What comes up blooms with pebbles, and four pebbles make cobblestone."},
                {"pebbles", "Stone Harvest", "Break Stonebloom leaves with your crook. Bring eight pebbles."},
                {"cobble", "First Stone", "Four pebbles make cobblestone. Bring eight."},
                {"furnace", "Warmth", "Eight cobblestone make a furnace. Bring one."},
                {"stonecrook", "A Sturdier Crook", "A stone crook lasts far longer. Bring one."},
                {"hammer", "The Hammer", "A hammer breaks a block into a finer one. Bring a wooden one, and keep a spare."},
                {"stonehammer", "A Heavier Swing", "Bring a stone hammer."},
                {"gravel", "Crushed", "Break cobblestone with a hammer. Bring four gravel."},
                {"sieve", "The Sieve", "Planks and sticks. Bring one, and build a second to keep."},
                {"mesh", "A Fine Net", "Three string and six sticks weave a mesh. Bring one."},
                {"flint", "Sharp Finds", "Put gravel on a meshed sieve and click eight times. Bring four flint."},
                {"iron", "A Little Iron", "Gravel holds specks of iron. Bring six nuggets."},
                {"copper", "A Little Copper", "And specks of copper. Bring six nuggets."},
                {"magnet", "Pull", "A Magnet draws dropped items to you, so less is lost to the void. Bring one."},
                {"connector", "Wired Together", "Four copper nuggets, two redstone, two chests and a hopper make a storage connector. Bring one."},
                {"bench", "Workbench", "Bring a crafting table."},
                {"drawer", "Somewhere to Put It", "Planks and slabs make a Nexium drawer. Bring one."},
                {"gate", "The Gate", "Thirty-two cobblestone close the first age. The Ember Age comes later."}}) {
            words.put("quest.starseed_skies." + star[0], star[1]);
            words.put("quest.starseed_skies." + star[0] + ".desc", star[2]);
        }
    }

    // ---- files

    static void state(String name, String json) throws IOException {
        write("assets/" + NS + "/blockstates/" + name + ".json", json);
    }

    static void model(String name, String json) throws IOException {
        write("assets/" + NS + "/models/" + name + ".json", json);
    }

    static void write(String path, String json) throws IOException {
        Path file = RES.resolve(path);
        Files.createDirectories(file.getParent());
        Files.writeString(file, json.strip() + "\n", StandardCharsets.UTF_8);
    }
}
