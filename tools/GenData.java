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
    /** The meshes, weakest first. */
    static final String[] TIERS = {"string", "flint", "iron", "diamond"};
    /** What a sieve takes, each named as its block is. */
    static final String[] LOADS = {"gravel", "sand", "dirt", "clay", "soul_sand", "soul_soil"};
    static final Path RES = Path.of("src/main/resources");
    static final int SIEVE_STEPS = 8;

    public static void main(String[] args) throws IOException {
        blockModels();
        itemModels();
        loot();
        recipes();
        woodSet();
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

        // The frame and mesh make one part and the heap another, which stands lower the further the sifting is
        List<String> parts = new ArrayList<>();
        sieveModel("sieve", null);
        parts.add("{\"when\": {\"mesh\": \"false\"}, \"apply\": {\"model\": \"starseed_skies:block/sieve\"}}");
        for (String tier : TIERS) {
            String name = "sieve_mesh" + suffix(tier);
            sieveModel(name, tier);
            parts.add("{\"when\": {\"mesh\": \"true\", \"tier\": \"" + tier + "\"}, \"apply\": {\"model\": "
                    + "\"starseed_skies:block/" + name + "\"}}");
        }
        for (String load : LOADS) {
            for (int progress = 0; progress < SIEVE_STEPS; progress++) {
                String name = "sieve_heap_" + load + "_" + progress;
                heapModel(name, load, progress);
                parts.add("{\"when\": {\"load\": \"" + load + "\", \"progress\": \"" + progress + "\"}, \"apply\": "
                        + "{\"model\": \"starseed_skies:block/" + name + "\"}}");
            }
        }
        state("sieve", "{\"multipart\": [\n" + String.join(",\n", parts) + "]}");
        autoSieve();

        for (String grown : BLOOMS) {
            simple(grown + "_leaves", "minecraft:block/leaves", "all", "starseed_skies:block/" + grown + "_leaves");
            simple(grown + "_sapling", "minecraft:block/cross", "cross", "starseed_skies:block/" + grown + "_sapling");
        }
        dewBarrel();
        crucible();
        supernova();
        trophies();
        boss();
    }

    /**
     * The star titan's altar, pedestals, arena blocks and trophy, as drawn in docs/previews/titan. The textures are drawn by
     * tools/GenTitanArt.java.
     */
    static void boss() throws IOException {
        String t = "\"starseed_skies:block/";
        // The altar: a foot, a waist and a table with a star set into it and a gold knob at each corner
        List<String> altar = new ArrayList<>(List.of(box("1 0 1 15 3.5 15 dark"), box("3.5 3.5 3.5 12.5 10.5 12.5 dark"),
                box("1.5 10.5 1.5 14.5 14 14.5 stone"), lit(box("7 14 3 9 14.3 13 rune")), lit(box("3 14 7 13 14.3 9 rune")),
                lit(box("7.4 5 12.5 8.6 9.5 12.8 rune")), lit(box("7.4 5 3.2 8.6 9.5 3.5 rune")),
                lit(box("12.5 5 7.4 12.8 9.5 8.6 rune")), lit(box("3.2 5 7.4 3.5 9.5 8.6 rune"))));
        for (String knob : new String[] {"1.5 14 1.5 3.5 16 3.5", "12.5 14 1.5 14.5 16 3.5", "1.5 14 12.5 3.5 16 14.5",
                "12.5 14 12.5 14.5 16 14.5"}) {
            altar.add(box(knob + " gold"));
        }
        String shrine = "{\"parent\": \"minecraft:block/block\", \"textures\": {\"particle\": " + t + "altar_stone\", \"dark\": " + t
                + "altar_stone\", \"stone\": " + t + "altar_top\", \"rune\": " + t + "altar_rune\", \"gold\": " + t
                + "trophy_gold\"},\n\"elements\": [\n";
        model("block/altar", shrine + String.join(",\n", altar) + "]}");
        model("block/pedestal", shrine + String.join(",\n", box("3 0 3 13 3 13 dark"), box("5.5 3 5.5 10.5 11 10.5 stone"),
                box("4 11 4 12 14 12 dark"), lit(box("6 14 6 10 14.2 10 rune"))) + "]}");
        for (String name : new String[] {"altar", "pedestal"}) {
            state(name, "{\"variants\": {\"\": {\"model\": \"starseed_skies:block/" + name + "\"}}}");
        }

        simple("arena_rock", "minecraft:block/cube_all", "all", "starseed_skies:block/arena_rock");
        // The veins and the rings shine: a second skin, at full brightness, that holds only what shines
        model("block/arena_wall", "{\"parent\": \"minecraft:block/block\", \"textures\": {\"particle\": " + t + "arena_wall\", \"all\": "
                + t + "arena_wall\", \"glow\": " + t + "arena_wall_glow\"},\n\"elements\": [\n" + cube("#all", 0, ALL_FACES) + ",\n"
                + cube("#glow", 15, ALL_FACES) + "]}");
        model("block/arena_ring", "{\"parent\": \"minecraft:block/block\", \"textures\": {\"particle\": " + t + "arena_rock\", \"side\": "
                + t + "arena_rock\", \"top\": " + t + "arena_ring\", \"glow\": " + t + "arena_ring_glow\"},\n\"elements\": [\n"
                + cube("#side", 0, ALL_FACES).replace("\"up\": {\"texture\": \"#side\"", "\"up\": {\"texture\": \"#top\"") + ",\n"
                + cube("#glow", 15, "up") + "]}");
        model("block/arena_crystal", "{\"parent\": \"minecraft:block/block\", \"textures\": {\"particle\": " + t + "arena_crystal\", "
                + "\"all\": " + t + "arena_crystal\"},\n\"elements\": [\n" + cube("#all", 15, ALL_FACES) + "]}");
        for (String name : new String[] {"arena_wall", "arena_ring", "arena_crystal"}) {
            state(name, "{\"variants\": {\"\": {\"model\": \"starseed_skies:block/" + name + "\"}}}");
        }
        titanTrophy();
    }

    static final String ALL_FACES = "down up north south west east";

    /** A whole block's worth of one texture on the faces named, shining at the given level. */
    static String cube(String texture, int light, String faces) {
        List<String> sides = new ArrayList<>();
        for (String face : faces.split(" ")) {
            sides.add("\"" + face + "\": {\"texture\": \"" + texture + "\", \"cullface\": \"" + face + "\"}");
        }
        return "{\"from\": [0, 0, 0], \"to\": [16, 16, 16], " + (light > 0 ? "\"light_emission\": " + light + ", " : "")
                + "\"faces\": {" + String.join(", ", sides) + "}}";
    }

    static String lit(String element) {
        return element.replace("\"faces\"", "\"light_emission\": 15, \"faces\"");
    }

    /** The titan in little on a plinth. It faces the way it was set down; in the inventory it is looked at from the front. */
    static void titanTrophy() throws IOException {
        List<String> elements = new ArrayList<>(List.of(box("2 0 2 14 3 14 dark"), box("4.5 0.7 14 11.5 2.3 14.4 gold"),
                box("6 5.5 6.5 10 7 9.5 dark"), box("4.5 7 6 11.5 11 10 rock"), lit(box("7 8 10 9 10 10.5 shine")),
                lit(box("7.6 7.1 10 8.4 10.9 10.3 shine")), box("6.25 11 7.5 9.75 14 11 rock"), lit(box("7.3 11 5 8.4 15.5 6.2 crystal"))));
        // The two sides, each as the other's mirror: from x, to x (from the middle), and the rest of the box
        String[][] sides = {
                {"1", "3", "3 6.5", "6 9.5", "rock"}, {"4.6", "6", "3 12.6", "3.8 14", "gold"}, {"3.5", "6", "8.5 6", "11.5 10", "rock"},
                {"4", "5.5", "6.5 7", "8.5 9", "dark"}, {"3.5", "6", "3 6.5", "6.5 10", "rock"}, {"0.4", "1.3", "12.2 10.9", "12.8 11.1",
                "eye"}, {"4.2", "5.2", "11.5 7", "14 8", "crystal"}};
        for (String[] side : sides) {
            double near = Double.parseDouble(side[0]), far = Double.parseDouble(side[1]);
            String[] low = side[2].split(" "), high = side[3].split(" ");
            for (double[] x : new double[][] {{8 + near, 8 + far}, {8 - far, 8 - near}}) {
                String part = box(round(x[0]) + " " + low[0] + " " + low[1] + " " + round(x[1]) + " " + high[0] + " " + high[1] + " "
                        + side[4]);
                elements.add(side[4].equals("eye") || side[4].equals("crystal") ? lit(part) : part);
            }
        }
        String t = "\"starseed_skies:block/";
        model("block/titan_trophy", "{\"parent\": \"minecraft:block/block\", \"textures\": {\"particle\": " + t + "altar_stone\", "
                + "\"dark\": " + t + "altar_stone\", \"rock\": " + t + "altar_top\", \"gold\": " + t + "trophy_gold\", \"eye\": " + t
                + "altar_rune\", \"crystal\": " + t + "arena_crystal\", \"shine\": " + t + "titan_shine\"},\n\"elements\": [\n"
                + String.join(",\n", elements) + "]}");
        List<String> turns = new ArrayList<>();
        for (String[] turn : new String[][] {{"south", "0"}, {"west", "90"}, {"north", "180"}, {"east", "270"}}) {
            turns.add("\"facing=" + turn[0] + "\": {\"model\": \"starseed_skies:block/titan_trophy\", \"y\": " + turn[1] + "}");
        }
        state("titan_trophy", "{\"variants\": {" + String.join(", ", turns) + "}}");
        model("item/titan_trophy", """
                {"parent": "starseed_skies:block/titan_trophy",
                 "display": {"gui": {"rotation": [30, 45, 0], "translation": [0, 0, 0], "scale": [0.625, 0.625, 0.625]}}}""");
    }

    static String round(double value) {
        return String.valueOf(Math.round(value * 100) / 100.0);
    }

    /** Chapter V: the last tree's wood, leaves, seed and heart, and the trophy, as drawn in docs/previews/supernova. */
    static void supernova() throws IOException {
        state("supernova_log", """
                {"variants": {
                  "axis=y": {"model": "starseed_skies:block/supernova_log"},
                  "axis=z": {"model": "starseed_skies:block/supernova_log", "x": 90},
                  "axis=x": {"model": "starseed_skies:block/supernova_log", "x": 90, "y": 90}}}""");
        model("block/supernova_log", """
                {"parent": "minecraft:block/cube_column",
                 "textures": {"end": "starseed_skies:block/supernova_log_top", "side": "starseed_skies:block/supernova_log"}}""");
        simple("supernova_leaves", "minecraft:block/leaves", "all", "starseed_skies:block/supernova_leaves");
        simple("supernova_sapling", "minecraft:block/cross", "cross", "starseed_skies:block/supernova_sapling");
        simple("supernova_heart", "minecraft:block/cube_all", "all", "starseed_skies:block/supernova_heart");

        // The trophy: a base, a stem, and a star with a point out of every side. From, to and texture of each part
        List<String> elements = new ArrayList<>();
        for (String part : new String[] {"2 0 2 14 2 14 base", "4 2 4 12 3 12 gold", "7 3 7 9 7 9 gold",
                "5.5 7 5.5 10.5 12 10.5 heart", "3.5 8.5 7 5.5 10.5 9 gold", "1.5 9 7.5 3.5 10 8.5 gold",
                "10.5 8.5 7 12.5 10.5 9 gold", "12.5 9 7.5 14.5 10 8.5 gold", "7 8.5 3.5 9 10.5 5.5 gold",
                "7.5 9 1.5 8.5 10 3.5 gold", "7 8.5 10.5 9 10.5 12.5 gold", "7.5 9 12.5 8.5 10 14.5 gold", "7 12 7 9 14 9 gold",
                "7.5 14 7.5 8.5 16 8.5 gold"}) {
            elements.add(box(part));
        }
        model("block/supernova_trophy", "{\"parent\": \"minecraft:block/block\", \"textures\": {"
                + "\"particle\": \"starseed_skies:block/trophy_gold\", \"gold\": \"starseed_skies:block/trophy_gold\", "
                + "\"base\": \"starseed_skies:block/trophy_base\", \"heart\": \"starseed_skies:block/supernova_heart\"},\n"
                + "\"elements\": [\n" + String.join(",\n", elements) + "]}");
        state("supernova_trophy", "{\"variants\": {\"\": {\"model\": \"starseed_skies:block/supernova_trophy\"}}}");
    }

    /** The trophies of chapters I to IV, as drawn in docs/previews/trophies: the Supernova Trophy's foot, and on it one thing each. */
    static void trophies() throws IOException {
        // A young star tree
        trophy("driftwood", box("7 3 7 9 8 9 body"), box("4 8 4 12 10 12 glow"), box("5.5 10 5.5 10.5 12 10.5 glow"),
                box("6.5 12 6.5 9.5 14 9.5 glow"), box("7.5 14 7.5 8.5 16 8.5 body"));
        // A brazier with its flame. The inventory looks from the north-east corner, so the side tongues stand on the other two corners
        trophy("ember", box("7 3 7 9 6 9 body"), box("5 6 5 11 7 11 body"), box("4 7 4 12 8 12 body"), box("5.5 8 5.5 10.5 9.5 10.5 glow"),
                box("6 9.5 6 10 11 10 glow"), box("6.5 11 6.5 9 12.5 9 glow"), box("7 12.5 7 8.5 14 8.5 glow"), box("7 14 7 8 15.5 8 glow"),
                box("10 8 9.5 11.5 11.5 11 glow"), box("10.5 11.5 9.5 11.5 13 10.5 glow"), box("4.5 8 5 6 12.5 6.5 glow"),
                box("4.5 12.5 5 5.5 14.5 6 glow"));
        // A bolt standing on its point: a thin plate a sixteenth at a time. Set down, it faces whoever set it there; in the inventory it
        // is turned to face the corner the inventory looks from
        List<String> bolt = new ArrayList<>(), turned = new ArrayList<>();
        for (int row = 3; row < 16; row++) {
            double y = row + 0.5;
            double left = y >= 8.5 ? -3.5 + (y - 8.5) * 3.5 / 7.5 : -2.5 + (y - 3) * 2 / 5.5;
            double right = y >= 11 ? 1.5 + (y - 11) * 3 / 5 : -2.5 + (y - 3) * 7 / 8;
            left = Math.round(left * 2) / 2.0;
            right = Math.max(left + 1, Math.round(right * 2) / 2.0);
            bolt.add(box((8 + left) + " " + row + " 7 " + (8 + right) + " " + (row + 1) + " 9 glow"));
            // Turned this way the plate runs right to left to whoever looks at its front, so the bolt is mirrored here
            turned.add(box((8 - right) + " " + row + " 7 " + (8 - left) + " " + (row + 1) + " 9 glow")
                    .replace("\"faces\"", "\"rotation\": {\"origin\": [8, 8, 8], \"axis\": \"y\", \"angle\": -45}, \"faces\""));
        }
        trophy("current", bolt.toArray(String[]::new));
        trophyModel("current_trophy_item", "current_trophy", turned.toArray(String[]::new));
        // A gate with an eye hanging in it
        trophy("void", box("7 3 7 9 5 9 body"), box("4.5 5 7 11.5 6.5 9 body"), box("3 6.5 7 4.5 13.5 9 body"),
                box("11.5 6.5 7 13 13.5 9 body"), box("4.5 13.5 7 11.5 15 9 body"), box("3 13.5 7 4.5 15.5 9 body"),
                box("11.5 13.5 7 13 15.5 9 body"), box("6.5 8.5 6.5 9.5 11.5 9.5 glow"));
    }

    static void trophy(String chapter, String... parts) throws IOException {
        String name = chapter + "_trophy";
        trophyModel(name, name, parts);
        List<String> turns = new ArrayList<>();
        for (String[] turn : new String[][] {{"south", "0"}, {"west", "90"}, {"north", "180"}, {"east", "270"}}) {
            turns.add("\"facing=" + turn[0] + "\": {\"model\": \"starseed_skies:block/" + name + "\", \"y\": " + turn[1] + "}");
        }
        state(name, "{\"variants\": {" + String.join(", ", turns) + "}}");
    }

    static void trophyModel(String model, String name, String... parts) throws IOException {
        List<String> elements = new ArrayList<>(List.of(box("2 0 2 14 2 14 base"), box("4 2 4 12 3 12 body")));
        elements.addAll(List.of(parts));
        model("block/" + model, "{\"parent\": \"minecraft:block/block\", \"textures\": {\"particle\": \"starseed_skies:block/" + name
                + "\", \"body\": \"starseed_skies:block/" + name + "\", \"glow\": \"starseed_skies:block/" + name + "_glow\", "
                + "\"base\": \"starseed_skies:block/trophy_base\"},\n\"elements\": [\n" + String.join(",\n", elements) + "]}");
    }

    /** One part of a model: from, to and texture. */
    static String box(String part) {
        String[] p = part.split(" ");
        List<String> faces = new ArrayList<>();
        for (String face : new String[] {"down", "up", "north", "south", "west", "east"}) {
            faces.add("\"" + face + "\": {\"texture\": \"#" + p[6] + "\"}");
        }
        return "{\"from\": [" + p[0] + ", " + p[1] + ", " + p[2] + "], \"to\": [" + p[3] + ", " + p[4] + ", " + p[5] + "], \"faces\": {"
                + String.join(", ", faces) + "}}";
    }

    /** A lit casing with four posts and a rim, holding the sieve's own mesh, with what it is sifting on top. */
    static void autoSieve() throws IOException {
        autoSieveModel("auto_sieve", null, null);
        List<String> variants = new ArrayList<>();
        variants.add("\"mesh=false,work=none\": {\"model\": \"starseed_skies:block/auto_sieve\"}");
        for (String tier : TIERS) {
            List<String> works = new ArrayList<>(List.of("none"));
            works.addAll(List.of(LOADS));
            for (String work : works) {
                boolean waiting = work.equals("none");
                String name = "auto_sieve_" + (waiting ? "mesh" : work) + suffix(tier);
                autoSieveModel(name, tier, waiting ? null : work);
                // At work it shows its mesh for the moment after the mesh has been taken out, so only waiting asks about that
                String when = waiting ? "mesh=true,work=none,tier=" + tier : "work=" + work + ",tier=" + tier;
                variants.add("\"" + when + "\": {\"model\": \"starseed_skies:block/" + name + "\"}");
            }
        }
        state("auto_sieve", "{\"variants\": {\n" + String.join(",\n", variants) + "}}");
    }

    /** What a tier adds to the names of its models and textures; the string mesh's are the plain ones. */
    static String suffix(String tier) {
        return tier.equals("string") ? "" : "_" + tier;
    }

    /** {@code tier} is the mesh's, or null without one. */
    static void autoSieveModel(String name, String tier, String load) throws IOException {
        List<String> elements = new ArrayList<>();
        elements.add(box(0, 0, 0, 16, 8, 16, "#side")
                .replace("\"down\": {\"texture\": \"#side\"", "\"down\": {\"texture\": \"#top\"")
                .replace("\"up\": {\"texture\": \"#side\"", "\"up\": {\"texture\": \"#top\""));
        for (int[] post : new int[][] {{0, 0}, {14, 0}, {0, 14}, {14, 14}}) {
            elements.add(box(post[0], 8, post[1], post[0] + 2, 13, post[1] + 2, "#side"));
        }
        for (int[] rail : new int[][] {{0, 0, 16, 2}, {0, 14, 16, 16}, {0, 2, 2, 14}, {14, 2, 16, 14}}) {
            elements.add(box(rail[0], 13, rail[1], rail[2], 15, rail[3], "#side")
                    .replace("\"down\": {\"texture\": \"#side\"", "\"down\": {\"texture\": \"#top\"")
                    .replace("\"up\": {\"texture\": \"#side\"", "\"up\": {\"texture\": \"#top\""));
        }
        if (tier != null) elements.add(box(2, 11, 2, 14, 11, 14, "#mesh"));
        if (load != null) elements.add(box(3, 11, 3, 13, 13, 13, "#load"));
        String side = load == null ? "auto_sieve_side" : "auto_sieve_side_on";
        model("block/" + name, "{\"parent\": \"minecraft:block/block\", \"textures\": {"
                + "\"particle\": \"starseed_skies:block/" + side + "\", "
                + "\"top\": \"starseed_skies:block/auto_sieve_top\", \"side\": \"starseed_skies:block/" + side + "\", "
                + "\"mesh\": \"starseed_skies:block/sieve_mesh" + suffix(tier == null ? "string" : tier)
                + "\", \"load\": \"minecraft:block/" + (load == null ? "gravel" : load) + "\"},\n"
                + "\"elements\": [\n" + String.join(",\n", elements) + "]}");
    }

    /** The metal trees of chapter II, and with the gem trees of chapter IV every tree that is made from a Stonebloom Seed. */
    static final String[] METALS = {"iron", "copper", "gold"};
    static final String[] BLOOMS = {"iron", "copper", "gold", "diamond", "emerald"};

    static void dewBarrel() throws IOException {
        state("dew_barrel", """
                {"variants": {
                  "full=false": {"model": "starseed_skies:block/dew_barrel"},
                  "full=true": {"model": "starseed_skies:block/dew_barrel_full"}}}""");
        List<String> empty = walls(0);
        empty.add(flat(3, 0, 3, 13, 2, 13, "#side", "down", "up"));
        hollow("dew_barrel", "dew_barrel", empty);
        List<String> full = new ArrayList<>(empty);
        full.add(flat(3, 14, 3, 13, 14, 13, "#top", "up"));
        hollow("dew_barrel_full", "dew_barrel", full);
    }

    static void crucible() throws IOException {
        List<String> bowl = walls(3);
        bowl.add(flat(3, 3, 3, 13, 4, 13, "#side", "down", "up"));
        for (int[] leg : new int[][] {{0, 0}, {12, 0}, {0, 12}, {12, 12}}) {
            // Every face of a leg wears the left-hand leg of the side art
            String faces = "";
            for (String face : new String[] {"north", "south", "west", "east"}) {
                faces += "\"" + face + "\": {\"uv\": [0, 13, 4, 16], \"texture\": \"#side\"}, ";
            }
            bowl.add("{\"from\": [" + leg[0] + ", 0, " + leg[1] + "], \"to\": [" + (leg[0] + 4) + ", 3, " + (leg[1] + 4) + "], \"faces\": {"
                    + faces + "\"down\": {\"uv\": [0, 12, 4, 13], \"texture\": \"#side\"}}}");
        }
        hollow("crucible", "crucible", bowl);
        int[] tops = {6, 9, 11, 14}; // four heights of cobblestone, a quarter of sixteen each
        for (int i = 0; i < tops.length; i++) {
            List<String> filled = new ArrayList<>(bowl);
            filled.add(flat(3, tops[i], 3, 13, tops[i], 13, "#cobble", "up"));
            hollow("crucible_cobble_" + (i + 1), "crucible", filled);
        }
        List<String> lava = new ArrayList<>(bowl);
        lava.add(flat(3, 14, 3, 13, 14, 13, "#top", "up"));
        hollow("crucible_lava", "crucible", lava);

        List<String> variants = new ArrayList<>();
        for (int cobble = 0; cobble <= 16; cobble++) {
            String model = cobble == 0 ? "crucible" : "crucible_cobble_" + (cobble + 3) / 4;
            variants.add("\"cobble=" + cobble + ",lava=false\": {\"model\": \"starseed_skies:block/" + model + "\"}");
            variants.add("\"cobble=" + cobble + ",lava=true\": {\"model\": \"starseed_skies:block/crucible_lava\"}");
        }
        state("crucible", "{\"variants\": {\n" + String.join(",\n", variants) + "}}");
    }

    /** Four walls three pixels thick, from {@code bottom} up. Their tops show the rim of the top texture. */
    static List<String> walls(int bottom) {
        List<String> walls = new ArrayList<>();
        for (int[] wall : new int[][] {{0, 0, 16, 3}, {0, 13, 16, 16}, {0, 3, 3, 13}, {13, 3, 16, 13}}) {
            walls.add(box(wall[0], bottom, wall[1], wall[2], 16, wall[3], "#side")
                    .replace("\"up\": {\"texture\": \"#side\"", "\"up\": {\"texture\": \"#top\""));
        }
        return walls;
    }

    /** A box with only the named faces: a floor, or the surface of what a bowl holds. */
    static String flat(int x1, int y1, int z1, int x2, int y2, int z2, String texture, String... shown) {
        List<String> faces = new ArrayList<>();
        for (String face : shown) faces.add("\"" + face + "\": {\"texture\": \"" + texture + "\"}");
        return "{\"from\": [" + x1 + ", " + y1 + ", " + z1 + "], \"to\": [" + x2 + ", " + y2 + ", " + z2 + "], \"faces\": {"
                + String.join(", ", faces) + "}}";
    }

    static void hollow(String name, String art, List<String> elements) throws IOException {
        model("block/" + name, "{\"parent\": \"minecraft:block/block\", \"textures\": {"
                + "\"particle\": \"starseed_skies:block/" + art + "_side\", "
                + "\"top\": \"starseed_skies:block/" + art + "_top\", \"side\": \"starseed_skies:block/" + art + "_side\", "
                + "\"cobble\": \"minecraft:block/cobblestone\"},\n"
                + "\"elements\": [\n" + String.join(",\n", elements) + "]}");
    }

    static void sieveModel(String name, String tier) throws IOException {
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
        if (tier != null) elements.add(box(2, 10, 2, 14, 10, 14, "#mesh"));
        model("block/" + name, "{\"parent\": \"minecraft:block/block\", \"textures\": {"
                + "\"particle\": \"starseed_skies:block/sieve_frame_top\", "
                + "\"top\": \"starseed_skies:block/sieve_frame_top\", \"side\": \"starseed_skies:block/sieve_frame_side\", "
                + "\"mesh\": \"starseed_skies:block/sieve_mesh" + suffix(tier == null ? "string" : tier)
                + "\"},\n"
                + "\"elements\": [\n" + String.join(",\n", elements) + "]}");
    }

    /** The heap on a sieve's mesh: four pixels deep when it is loaded, and half a pixel less for each eighth sifted. */
    static void heapModel(String name, String load, int progress) throws IOException {
        String top = progress % 2 == 0 ? Integer.toString(14 - progress / 2) : (13 - progress / 2) + ".5";
        String heap = box(2, 10, 2, 14, 14, 14, "#load").replace("\"to\": [14, 14, 14]", "\"to\": [14, " + top + ", 14]");
        model("block/" + name, "{\"textures\": {\"particle\": \"minecraft:block/" + load + "\", "
                + "\"load\": \"minecraft:block/" + load + "\"}, \"elements\": [" + heap + "]}");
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
        for (String tier : TIERS) flatItem(tier + "_mesh", NS + ":item/" + tier + "_mesh");
        flatItem("star_chart", NS + ":item/star_chart");
        flatItem("wooden_crook", NS + ":item/wooden_crook");
        flatItem("stone_crook", NS + ":item/stone_crook");
        flatItem("wooden_hammer", NS + ":item/wooden_hammer");
        flatItem("stone_hammer", NS + ":item/stone_hammer");
        for (String grown : BLOOMS) {
            itemDefinition(grown + "_leaves", NS + ":block/" + grown + "_leaves");
            flatItem(grown + "_sapling", NS + ":block/" + grown + "_sapling");
        }
        flatItem("ember_relic", NS + ":item/ember_relic");
        flatItem("current_relic", NS + ":item/current_relic");
        flatItem("void_relic", NS + ":item/void_relic");
        flatItem("nova_relic", NS + ":item/nova_relic");
        itemDefinition("auto_sieve", NS + ":block/auto_sieve_gravel");
        for (String block : new String[] {"supernova_log", "supernova_leaves", "supernova_heart", "supernova_trophy", "driftwood_trophy",
                "ember_trophy", "current_trophy", "void_trophy"}) {
            itemDefinition(block, NS + ":block/" + block + (block.equals("current_trophy") ? "_item" : ""));
        }
        flatItem("supernova_sapling", NS + ":block/supernova_sapling");
        for (String block : new String[] {"altar", "pedestal", "arena_rock", "arena_wall", "arena_ring", "arena_crystal"}) {
            itemDefinition(block, NS + ":block/" + block);
        }
        itemDefinition("titan_trophy", NS + ":item/titan_trophy");
        for (String chapter : new String[] {"driftwood", "ember", "current", "void", "supernova"}) {
            flatItem(chapter + "_star", NS + ":item/" + chapter + "_star");
        }
        // In the inventory both show what they are for
        itemDefinition("dew_barrel", NS + ":block/dew_barrel_full");
        itemDefinition("crucible", NS + ":block/crucible_lava");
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
        for (String name : new String[] {"star_log", "star_sapling", "stone_sapling", "supernova_log", "supernova_sapling",
                "supernova_heart", "supernova_trophy", "driftwood_trophy", "ember_trophy", "current_trophy", "void_trophy", "altar",
                "pedestal", "titan_trophy"}) {
            table(name, pool("minecraft:survives_explosion", item(NS + ":" + name)));
        }
        table("supernova_leaves",
                leafBlock("supernova_leaves"),
                pool(notCutAnd(CROOK), item(NS + ":stardust", 0.25)),
                pool(notCutAnd(not(CROOK)), item(NS + ":stardust", 0.05)));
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

        for (String metal : METALS) bloom(metal, "minecraft:" + metal + "_nugget", 0.75, 0.30);
        bloom("diamond", "nexium:diamond_nugget", 0.25, 0.10); // nine make a diamond
        bloom("emerald", "minecraft:emerald", 0.03, 0.01);
        table("dew_barrel", pool("minecraft:survives_explosion", item(NS + ":dew_barrel")));
        table("auto_sieve", pool("minecraft:survives_explosion", item(NS + ":auto_sieve"))); // its block entity spills the rest
        List<String> crucible = new ArrayList<>();
        crucible.add(pool("minecraft:survives_explosion", item(NS + ":crucible")));
        for (int cobble = 1; cobble <= 16; cobble++) { // what it held comes back out
            crucible.add(pool("{\"type\": \"minecraft:match_block\", \"blocks\": \"starseed_skies:crucible\", \"state\": {\"cobble\": \""
                    + cobble + "\"}}", "{\"type\": \"minecraft:item\", \"name\": \"minecraft:cobblestone\", "
                    + "\"modifier\": {\"type\": \"minecraft:set_count\", \"count\": " + cobble + "}}"));
        }
        table("crucible", crucible.toArray(String[]::new));

        List<String> sieve = new ArrayList<>();
        sieve.add(pool("minecraft:survives_explosion", item(NS + ":sieve")));
        for (String tier : TIERS) {
            sieve.add(pool("{\"type\": \"minecraft:match_block\", \"blocks\": \"starseed_skies:sieve\", "
                    + "\"state\": {\"mesh\": \"true\", \"tier\": \"" + tier + "\"}}", item(NS + ":" + tier + "_mesh")));
        }
        for (String load : LOADS) sieve.add(pool(loaded(load), item("minecraft:" + load)));
        table("sieve", sieve.toArray(String[]::new));
    }

    /** A tree from a Stonebloom Seed: what its leaves drop to a crook and to anything else, and its own seed. */
    static void bloom(String name, String drop, double crook, double hand) throws IOException {
        String leaves = name + "_leaves", sapling = NS + ":" + name + "_sapling";
        table(name + "_sapling", pool("minecraft:survives_explosion", item(sapling)));
        table(leaves,
                leafBlock(leaves),
                pool(notCutAnd(CROOK), item(drop, crook)),
                pool(notCutAnd(not(CROOK)), item(drop, hand)),
                pool(notCutAnd(CROOK), item(sapling, 0.15)),
                pool(notCutAnd(not(CROOK)), item(sapling, 0.05)));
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
        // Each better mesh is the one before with four of its own material round it
        String[] studs = {"minecraft:flint", "minecraft:iron_ingot", "minecraft:diamond"};
        for (int i = 0; i < studs.length; i++) {
            shaped(TIERS[i + 1] + "_mesh", NS + ":" + TIERS[i + 1] + "_mesh",
                    Map.of("M", NS + ":" + TIERS[i] + "_mesh", "X", studs[i]), " X ", "XMX", " X ");
        }
        shaped("cobblestone_from_pebbles", "minecraft:cobblestone", Map.of("P", NS + ":pebble"), "PP", "PP");
        write("data/" + NS + "/recipe/stone_sapling.json", """
                {"type": "minecraft:crafting_shapeless", "category": "misc",
                 "ingredients": ["starseed_skies:star_sapling", "starseed_skies:stardust", "starseed_skies:stardust",
                   "starseed_skies:stardust", "starseed_skies:stardust"],
                 "result": {"id": "starseed_skies:stone_sapling"}}""");
        for (String metal : METALS) {
            String nugget = "\"minecraft:" + metal + "_nugget\"";
            write("data/" + NS + "/recipe/" + metal + "_sapling.json", "{\"type\": \"minecraft:crafting_shapeless\", \"category\": \"misc\",\n"
                    + " \"ingredients\": [\"starseed_skies:stone_sapling\", " + String.join(", ", nugget, nugget, nugget, nugget) + "],\n"
                    + " \"result\": {\"id\": \"starseed_skies:" + metal + "_sapling\"}}");
        }
        shaped("dew_barrel", NS + ":dew_barrel", Map.of("P", "#minecraft:planks", "C", "minecraft:copper_ingot"), "P P", "P P", "PCP");
        shaped("crucible", NS + ":crucible", Map.of("C", "minecraft:cobblestone"), "C C", "C C", "CCC");
        shaped("auto_sieve", NS + ":auto_sieve", Map.of("I", "minecraft:iron_ingot", "H", "minecraft:hopper", "R", "minecraft:redstone",
                "S", NS + ":sieve", "C", "minecraft:copper_ingot"), "IHI", "RSR", "ICI");

        String nugget = "\"nexium:diamond_nugget\"";
        write("data/" + NS + "/recipe/diamond_sapling.json", "{\"type\": \"minecraft:crafting_shapeless\", \"category\": \"misc\",\n"
                + " \"ingredients\": [\"starseed_skies:stone_sapling\", " + String.join(", ", nugget, nugget, nugget, nugget) + "],\n"
                + " \"result\": {\"id\": \"starseed_skies:diamond_sapling\"}}");
        write("data/" + NS + "/recipe/emerald_sapling.json", """
                {"type": "minecraft:crafting_shapeless", "category": "misc",
                 "ingredients": ["starseed_skies:stone_sapling", "minecraft:emerald"],
                 "result": {"id": "starseed_skies:emerald_sapling"}}""");
        // Something from every age, and from all seven star trees
        shaped("supernova_sapling", NS + ":supernova_sapling", Map.of("I", "minecraft:iron_block", "N", "minecraft:nether_star", "C",
                "minecraft:copper_block", "P", "nexium:compressed_cobblestone", "S", NS + ":star_sapling", "G", "minecraft:gold_block",
                "D", "minecraft:diamond_block", "T", NS + ":stardust", "E", "minecraft:emerald_block"), "INC", "PSG", "DTE");
        // The titan's altar and the thirteen posts about it
        shaped("altar", NS + ":altar", Map.of("N", "nexium:nexium_ingot", "S", NS + ":stardust", "O", "minecraft:obsidian"), " N ", "SOS",
                "OOO");
        shaped("pedestal", NS + ":pedestal", Map.of("S", NS + ":stardust", "B", "minecraft:stone_bricks"), " S ", " B ", "BBB");
        // No stronghold can generate in a Starseed world, so the End's door is built
        shaped("end_portal_frame", "minecraft:end_portal_frame", Map.of("B", "minecraft:blaze_rod", "D", "minecraft:diamond",
                "O", "minecraft:obsidian"), "BDB", "OOO", "OOO");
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

    // ---- Starwood's own wood set

    /** The pieces of the set that are one block with one name, and the names players read. */
    static final String[][] WOOD = {{"stripped_star_log", "Stripped Starwood Log"}, {"star_wood", "Starwood Wood"},
            {"stripped_star_wood", "Stripped Starwood Wood"}, {"star_planks", "Starwood Planks"}, {"star_stairs", "Starwood Stairs"},
            {"star_slab", "Starwood Slab"}, {"star_fence", "Starwood Fence"}, {"star_fence_gate", "Starwood Fence Gate"},
            {"star_door", "Starwood Door"}, {"star_trapdoor", "Starwood Trapdoor"},
            {"star_pressure_plate", "Starwood Pressure Plate"}, {"star_button", "Starwood Button"}, {"star_sign", "Starwood Sign"},
            {"star_hanging_sign", "Starwood Hanging Sign"}, {"star_shelf", "Starwood Shelf"}};

    /** Drops and recipes, as oak's are. */
    static void woodSet() throws IOException {
        for (String[] piece : WOOD) {
            String name = piece[0], id = NS + ":" + name;
            switch (name) {
                case "star_slab" -> write("data/" + NS + "/loot_table/blocks/" + name + ".json", "{\"type\": \"minecraft:block\", "
                        + "\"pools\": [{\"rolls\": 1, \"entries\": [{\"type\": \"minecraft:item\", \"name\": \"" + id + "\", "
                        + "\"modifier\": [{\"type\": \"minecraft:set_count\", \"count\": 2, \"condition\": {\"type\": "
                        + "\"minecraft:match_block\", \"blocks\": \"" + id + "\", \"state\": {\"type\": \"double\"}}}, "
                        + "{\"type\": \"minecraft:explosion_decay\"}]}]}]}");
                case "star_door" -> table(name, pool("minecraft:survives_explosion", "{\"type\": \"minecraft:item\", \"name\": \"" + id
                        + "\", \"condition\": {\"type\": \"minecraft:match_block\", \"blocks\": \"" + id
                        + "\", \"state\": {\"half\": \"lower\"}}}"));
                default -> table(name, pool("minecraft:survives_explosion", item(id)));
            }
        }

        String planks = NS + ":star_planks", log = NS + ":star_log", stripped = NS + ":stripped_star_log";
        Map<String, String> boards = Map.of("P", planks);
        shapeless("star_planks", planks, 4, "#" + NS + ":starwood_logs");
        shaped("star_wood", NS + ":star_wood", 3, Map.of("L", log), "LL", "LL");
        shaped("stripped_star_wood", NS + ":stripped_star_wood", 3, Map.of("L", stripped), "LL", "LL");
        shaped("star_stairs", NS + ":star_stairs", 4, boards, "P  ", "PP ", "PPP");
        shaped("star_slab", NS + ":star_slab", 6, boards, "PPP");
        shaped("star_fence", NS + ":star_fence", 3, Map.of("P", planks, "S", "minecraft:stick"), "PSP", "PSP");
        shaped("star_fence_gate", NS + ":star_fence_gate", 1, Map.of("P", planks, "S", "minecraft:stick"), "SPS", "SPS");
        shaped("star_door", NS + ":star_door", 3, boards, "PP", "PP", "PP");
        shaped("star_trapdoor", NS + ":star_trapdoor", 2, boards, "PPP", "PPP");
        shaped("star_pressure_plate", NS + ":star_pressure_plate", 1, boards, "PP");
        shapeless("star_button", NS + ":star_button", 1, planks);
        shaped("star_sign", NS + ":star_sign", 3, Map.of("P", planks, "S", "minecraft:stick"), "PPP", "PPP", " S ");
        shaped("star_hanging_sign", NS + ":star_hanging_sign", 6, Map.of("L", stripped, "C", "minecraft:iron_chain"),
                "C C", "LLL", "LLL");
        shaped("star_shelf", NS + ":star_shelf", 6, Map.of("L", stripped), "LLL", "   ", "LLL");
        shaped("star_boat", NS + ":star_boat", 1, boards, "P P", "PPP");
        shapeless("star_chest_boat", NS + ":star_chest_boat", 1, "minecraft:chest", NS + ":star_boat");

        // Nexium asks for oak by name, and Starwood stands in for it: its drawers, and its ways back to planks
        String slab = NS + ":star_slab", stairs = NS + ":star_stairs";
        Map<String, String> drawer = Map.of("P", planks, "S", slab);
        shaped("oak_drawer_1x1_from_starwood", "nexium:oak_drawer_1x1", 1, drawer, "PSP", "S S", "PSP");
        shaped("oak_drawer_1x2_from_starwood", "nexium:oak_drawer_1x2", 2, drawer, "PSP", "PPP", "PSP");
        shaped("oak_drawer_2x2_from_starwood", "nexium:oak_drawer_2x2", 4, drawer, "SPS", "PPP", "SPS");
        shaped("star_planks_from_slabs", planks, 1, Map.of("S", slab), "SS");
        shapeless("star_planks_from_stairs", planks, 3, stairs, stairs, stairs, stairs);
    }

    static void shaped(String name, String result, int count, Map<String, String> key, String... pattern) throws IOException {
        shaped(name, result, key, pattern);
        Path file = RES.resolve("data/" + NS + "/recipe/" + name + ".json");
        Files.writeString(file, Files.readString(file).replace("\"id\": \"" + result + "\"}}",
                "\"id\": \"" + result + "\", \"count\": " + count + "}}"), StandardCharsets.UTF_8);
    }

    static void shapeless(String name, String result, int count, String... ingredients) throws IOException {
        write("data/" + NS + "/recipe/" + name + ".json", "{\"type\": \"minecraft:crafting_shapeless\", \"category\": \"misc\", "
                + "\"ingredients\": [\"" + String.join("\", \"", ingredients) + "\"], \"result\": {\"id\": \"" + result
                + "\", \"count\": " + count + "}}");
    }

    // ---- tags

    static void tags() throws IOException {
        // Starwood is a wood of its own, listed wherever oak is. Supernova logs are oak logs.
        for (String kind : new String[] {"block", "item"}) {
            tag("minecraft/tags/" + kind + "/oak_logs", NS + ":supernova_log");
            tag(NS + "/tags/" + kind + "/starwood_logs", NS + ":star_log", NS + ":star_wood", NS + ":stripped_star_log",
                    NS + ":stripped_star_wood");
            tag("minecraft/tags/" + kind + "/logs_that_burn", "#" + NS + ":starwood_logs");
            for (String[] shared : new String[][] {{"planks", "star_planks"}, {"wooden_stairs", "star_stairs"},
                    {"wooden_slabs", "star_slab"}, {"wooden_fences", "star_fence"}, {"fence_gates", "star_fence_gate"},
                    {"wooden_doors", "star_door"}, {"wooden_trapdoors", "star_trapdoor"},
                    {"wooden_pressure_plates", "star_pressure_plate"}, {"wooden_buttons", "star_button"},
                    {"wooden_shelves", "star_shelf"}}) {
                tag("minecraft/tags/" + kind + "/" + shared[0], NS + ":" + shared[1]);
            }
            tag("minecraft/tags/" + kind + "/leaves", NS + ":star_leaves", NS + ":stone_leaves", NS + ":iron_leaves", NS + ":copper_leaves",
                    NS + ":gold_leaves", NS + ":diamond_leaves", NS + ":emerald_leaves", NS + ":supernova_leaves");
            tag("minecraft/tags/" + kind + "/saplings", NS + ":star_sapling", NS + ":stone_sapling", NS + ":iron_sapling",
                    NS + ":copper_sapling", NS + ":gold_sapling", NS + ":diamond_sapling", NS + ":emerald_sapling",
                    NS + ":supernova_sapling");
        }
        tag("minecraft/tags/block/mineable/hoe", NS + ":star_leaves", NS + ":stone_leaves", NS + ":iron_leaves", NS + ":copper_leaves",
                NS + ":gold_leaves", NS + ":diamond_leaves", NS + ":emerald_leaves", NS + ":supernova_leaves");
        tag("minecraft/tags/block/mineable/axe", NS + ":sieve", NS + ":dew_barrel");
        tag("minecraft/tags/block/mineable/pickaxe", NS + ":crucible", NS + ":auto_sieve", NS + ":supernova_heart",
                NS + ":supernova_trophy", NS + ":driftwood_trophy", NS + ":ember_trophy", NS + ":current_trophy", NS + ":void_trophy",
                NS + ":altar", NS + ":pedestal", NS + ":titan_trophy");
        // The last chapter's seed star is lit by the seed, or by the heart it grows into
        tag(NS + "/tags/item/supernova", NS + ":supernova_sapling", NS + ":supernova_heart");
        tag(NS + "/tags/block/crucible_heat", "#minecraft:campfires", "#minecraft:fire", "minecraft:lava", "minecraft:torch",
                "minecraft:wall_torch", "minecraft:soul_torch", "minecraft:soul_wall_torch", "minecraft:copper_torch",
                "minecraft:copper_wall_torch");
        tag(NS + "/tags/item/crooks", NS + ":wooden_crook", NS + ":stone_crook");
        tag("minecraft/tags/block/standing_signs", NS + ":star_sign");
        tag("minecraft/tags/block/wall_signs", NS + ":star_wall_sign");
        tag("minecraft/tags/block/ceiling_hanging_signs", NS + ":star_hanging_sign");
        tag("minecraft/tags/block/wall_hanging_signs", NS + ":star_wall_hanging_sign");
        tag("minecraft/tags/item/signs", NS + ":star_sign");
        tag("minecraft/tags/item/hanging_signs", NS + ":star_hanging_sign");
        tag("minecraft/tags/item/boats", NS + ":star_boat");
        tag("minecraft/tags/item/chest_boats", NS + ":star_chest_boat");
        tag("minecraft/tags/entity_type/boat", NS + ":star_boat");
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
        // Grown beside a flower, now and then with a bee nest, as often as an oak
        tree("starwood_bees", "star_leaves", 4, "{\"type\": \"minecraft:beehive\", \"probability\": 0.05}");
        tree("stonebloom", "stone_leaves", 3);
        tree("ironbloom", "iron_leaves", 3);
        tree("copperbloom", "copper_leaves", 3);
        tree("goldbloom", "gold_leaves", 3);
        tree("diamondbloom", "diamond_leaves", 3);
        tree("emeraldbloom", "emerald_leaves", 3);
        // The island's biome: nothing generates in it, but it says which creatures appear and what bone meal can grow
        String creatures = String.join(", ",
                spawns("creature", spawn("sheep", 12, 4), spawn("pig", 10, 4), spawn("chicken", 10, 4), spawn("cow", 8, 4),
                        spawn("horse", 5, 2, 6), spawn("frog", 10, 2, 5)),
                spawns("monster", spawn("spider", 100, 4), spawn("zombie", 95, 4), spawn("zombie_villager", 5, 1),
                        spawn("skeleton", 100, 4), spawn("creeper", 100, 4), spawn("slime", 100, 4), spawn("enderman", 10, 1, 4),
                        spawn("witch", 5, 1), spawn("drowned", 100, 1), spawn("guardian", 20, 1, 2)),
                spawns("water_creature", spawn("squid", 2, 1, 4)),
                spawns("water_ambient", spawn("cod", 10, 3, 6), spawn("salmon", 5, 1, 5)));
        write("data/" + NS + "/worldgen/biome/starsea.json", """
                {"attributes": {"minecraft:visual/sky_color": "#7ba4ff",
                  "minecraft:gameplay/natural_mob_spawns": {"modifier": "overlay",
                    "argument": {"spawn_costs": {}, "spawns_by_category": {%s}}}},
                 "carvers": [], "features": [[], [], [], [], [], [], [], [], [], ["minecraft:flower_default", "minecraft:flower_plain"]],
                 "has_precipitation": false, "temperature": 0.8, "downfall": 0.4,
                 "effects": {"water_color": "#3f76e4"}}""".formatted(creatures));
        // Without these two tags slimes would keep to deep slime chunks, and drowned to water below the bottom of the world
        tag("minecraft/tags/worldgen/biome/allows_surface_slime_spawns", NS + ":starsea");
        tag("minecraft/tags/worldgen/biome/more_frequent_drowned_spawns", NS + ":starsea");
        write("data/" + NS + "/worldgen/world_preset/starseed.json", """
                {"dimensions": {
                  "minecraft:overworld": {"type": "minecraft:overworld", "generator": {"type": "minecraft:flat", "settings": {
                    "biome": "starseed_skies:starsea", "features": false, "lakes": false, "layers": [],
                    "structure_overrides": ["minecraft:strongholds"]}}},
                  "minecraft:the_nether": {"type": "minecraft:the_nether", "generator": {"type": "starseed_skies:void_nether",
                    "biome_source": {"type": "minecraft:multi_noise", "preset": "minecraft:nether"}}},
                  "minecraft:the_end": {"type": "minecraft:the_end", "generator": {"type": "minecraft:noise",
                    "biome_source": {"type": "minecraft:the_end"}, "settings": "minecraft:end"}}}}""");
        arena();
    }

    /** Where the titan is fought: a world of its own with nothing in it, under the End's sky. The arena is built by the mod. */
    static void arena() throws IOException {
        write("data/" + NS + "/dimension/arena.json", """
                {"type": "starseed_skies:arena",
                 "generator": {"type": "minecraft:flat", "settings": {"biome": "minecraft:the_void", "features": false, "lakes": false,
                   "layers": [], "structure_overrides": []}}}""");
        write("data/" + NS + "/dimension_type/arena.json", """
                {"ambient_light": 0.45,
                 "attributes": {
                   "minecraft:gameplay/bed_rule": {"can_set_spawn": "never", "can_sleep": "never"},
                   "minecraft:gameplay/straw_bed_rule": {"can_set_spawn": "never", "can_sleep": "never"},
                   "minecraft:gameplay/respawn_anchor_works": false,
                   "minecraft:visual/ambient_light_color": "#8a80b0",
                   "minecraft:visual/fog_color": "#181030",
                   "minecraft:visual/sky_color": "#000000",
                   "minecraft:visual/sky_light_color": "#ac60cd",
                   "minecraft:visual/sky_light_factor": 0.0},
                 "coordinate_scale": 1.0, "default_clock": "minecraft:the_end", "has_ceiling": false, "has_ender_dragon_fight": false,
                 "has_fixed_time": true, "has_skylight": true, "height": 256, "infiniburn": "#minecraft:infiniburn_end",
                 "logical_height": 256, "min_y": 0, "monster_spawn_block_light_limit": 0, "monster_spawn_light_level": 0,
                 "skybox": "end"}""");
    }

    static String spawns(String category, String... entries) {
        return "\"" + category + "\": [" + String.join(", ", entries) + "]";
    }

    static String spawn(String mob, int weight, int count) {
        return "{\"type\": \"minecraft:" + mob + "\", \"weight\": " + weight + ", \"count\": " + count + "}";
    }

    static String spawn(String mob, int weight, int least, int most) {
        return "{\"type\": \"minecraft:" + mob + "\", \"weight\": " + weight + ", \"count\": {\"type\": \"minecraft:uniform\", "
                + "\"min_inclusive\": " + least + ", \"max_inclusive\": " + most + "}}";
    }

    static void tree(String name, String leaves, int height, String... decorators) throws IOException {
        write("data/" + NS + "/worldgen/feature/" + name + ".json", """
                {"type": "minecraft:tree", "below_trunk_provider": "minecraft:soil_beneath_tree", "decorators": [%s],
                 "ignore_vines": true, "minimum_size": {"type": "minecraft:two_layers_feature_size"},
                 "foliage_placer": {"type": "minecraft:blob_foliage_placer", "height": 3, "offset": 0, "radius": 2},
                 "foliage_provider": {"id": "starseed_skies:%s", "properties": {"distance": "7", "persistent": "false", "waterlogged": "false"}},
                 "trunk_placer": {"type": "minecraft:straight_trunk_placer", "base_height": %d, "height_rand_a": 1, "height_rand_b": 0},
                 "trunk_provider": {"id": "starseed_skies:star_log", "properties": {"axis": "y"}}}""".formatted(
                        String.join(", ", decorators), leaves, height));
    }

    // ---- words

    static void lang() throws IOException {
        Map<String, String> words = new LinkedHashMap<>();
        words.put("itemGroup.starseed_skies", "Starseed Skies");
        words.put("generator.starseed_skies.starseed", "Starseed Skies");
        words.put("biome.starseed_skies.starsea", "Star Sea");
        words.put("block.starseed_skies.star_log", "Starwood Log");
        for (String[] piece : WOOD) words.put("block.starseed_skies." + piece[0], piece[1]);
        for (String boat : new String[] {"item", "entity"}) {
            words.put(boat + ".starseed_skies.star_boat", "Starwood Boat");
            words.put(boat + ".starseed_skies.star_chest_boat", "Starwood Boat with Chest");
        }
        words.put("block.starseed_skies.star_leaves", "Starwood Leaves");
        words.put("block.starseed_skies.star_sapling", "Starseed");
        words.put("block.starseed_skies.stone_leaves", "Stonebloom Leaves");
        words.put("block.starseed_skies.stone_sapling", "Stonebloom Seed");
        words.put("block.starseed_skies.sieve", "Sieve");
        words.put("item.starseed_skies.stardust", "Stardust");
        words.put("item.starseed_skies.pebble", "Pebble");
        words.put("item.starseed_skies.string_mesh", "String Mesh");
        words.put("item.starseed_skies.flint_mesh", "Flint Mesh");
        words.put("item.starseed_skies.iron_mesh", "Iron Mesh");
        words.put("item.starseed_skies.diamond_mesh", "Diamond Mesh");
        words.put("item.starseed_skies.wooden_crook", "Wooden Crook");
        words.put("item.starseed_skies.stone_crook", "Stone Crook");
        words.put("item.starseed_skies.wooden_hammer", "Wooden Hammer");
        words.put("item.starseed_skies.stone_hammer", "Stone Hammer");
        words.put("item.starseed_skies.star_chart", "Star Chart");
        words.put("block.starseed_skies.iron_leaves", "Ironbloom Leaves");
        words.put("block.starseed_skies.iron_sapling", "Ironbloom Seed");
        words.put("block.starseed_skies.copper_leaves", "Copperbloom Leaves");
        words.put("block.starseed_skies.copper_sapling", "Copperbloom Seed");
        words.put("block.starseed_skies.gold_leaves", "Goldbloom Leaves");
        words.put("block.starseed_skies.gold_sapling", "Goldbloom Seed");
        words.put("block.starseed_skies.dew_barrel", "Dew Barrel");
        words.put("block.starseed_skies.crucible", "Crucible");
        words.put("item.starseed_skies.ember_relic", "Ember Relic");
        words.put("block.starseed_skies.auto_sieve", "Auto Sieve");
        words.put("item.starseed_skies.current_relic", "Current Relic");
        words.put("item.starseed_skies.void_relic", "Void Relic");
        words.put("item.starseed_skies.nova_relic", "Nova Relic");
        words.put("block.starseed_skies.diamond_leaves", "Diamondbloom Leaves");
        words.put("block.starseed_skies.diamond_sapling", "Diamondbloom Seed");
        words.put("block.starseed_skies.emerald_leaves", "Emeraldbloom Leaves");
        words.put("block.starseed_skies.emerald_sapling", "Emeraldbloom Seed");
        words.put("block.starseed_skies.supernova_log", "Supernova Log");
        words.put("block.starseed_skies.supernova_leaves", "Supernova Leaves");
        words.put("block.starseed_skies.supernova_sapling", "Supernova Seed");
        words.put("block.starseed_skies.supernova_heart", "Supernova Heart");
        words.put("block.starseed_skies.supernova_trophy", "Supernova Trophy");
        words.put("block.starseed_skies.driftwood_trophy", "Driftwood Trophy");
        words.put("block.starseed_skies.ember_trophy", "Ember Trophy");
        words.put("block.starseed_skies.current_trophy", "Current Trophy");
        words.put("block.starseed_skies.void_trophy", "Void Trophy");
        words.put("message.starseed_skies.trophy", "Trophy earned: %s");
        words.put("message.starseed_skies.new_dawn", "New Dawn %s. Your next Starseed Skies world starts with more.");
        words.put("block.starseed_skies.altar", "Star Altar");
        words.put("block.starseed_skies.pedestal", "Star Pedestal");
        words.put("block.starseed_skies.arena_rock", "Nebula Rock");
        words.put("block.starseed_skies.arena_wall", "Veined Nebula Rock");
        words.put("block.starseed_skies.arena_ring", "Ringlight Rock");
        words.put("block.starseed_skies.arena_crystal", "Nebula Crystal");
        words.put("block.starseed_skies.titan_trophy", "Titan Trophy");
        words.put("item.starseed_skies.driftwood_star", "Driftwood Star");
        words.put("item.starseed_skies.ember_star", "Ember Star");
        words.put("item.starseed_skies.current_star", "Current Star");
        words.put("item.starseed_skies.void_star", "Void Star");
        words.put("item.starseed_skies.supernova_star", "Nova Star");
        words.put("entity.starseed_skies.star_titan", "Star Titan");
        words.put("entity.starseed_skies.titan_boulder", "Boulder");
        words.put("message.starseed_skies.chapter_star", "Every star of a chapter is lit: you have the %s. Keep it for the Star Altar.");
        words.put("message.starseed_skies.altar.wants", "The altar still wants: %s");
        words.put("message.starseed_skies.altar.busy", "The titan has already been called.");
        words.put("message.starseed_skies.altar.peaceful", "Nothing answers on Peaceful.");
        words.put("message.starseed_skies.altar.nowhere", "Nothing answers from here.");
        words.put("message.starseed_skies.titan.rises", "The Star Titan rises.");
        words.put("message.starseed_skies.titan.falls", "The Star Titan falls. You go home in %s seconds.");
        words.put("message.starseed_skies.titan.struck", "You were struck down, and woke at home with everything you carried.");
        words.put("message.starseed_skies.open_chart", "Press %s to open your Star Chart.");
        words.put("screen.starseed_skies.auto_sieve.energy", "%s / %s NE");
        words.put("screen.starseed_skies.auto_sieve.rate", "%s NE/t");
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

    /** The Star Trees: each tree's own star, and the three harvests above it. The counts are in Chart.java. */
    static void treeWords(Map<String, String> words) {
        String[][] trees = {
                {"starwood", "Starwood", "The first tree. It makes a wood of its own, and a crook finds seeds and stardust in its leaves.",
                        "Starwood logs", "16", "64", "256"},
                {"stonebloom", "Stonebloom", "Its leaves give pebbles, most of all to a crook. Four pebbles make cobblestone.",
                        "pebbles", "32", "128", "512"},
                {"ironbloom", "Ironbloom", "Its leaves give iron nuggets, most of all to a crook.", "iron nuggets", "32", "128", "512"},
                {"copperbloom", "Copperbloom", "Its leaves give copper nuggets, most of all to a crook.", "copper nuggets",
                        "32", "128", "512"},
                {"goldbloom", "Goldbloom", "Its leaves give gold nuggets, most of all to a crook.", "gold nuggets", "32", "128", "512"},
                {"diamondbloom", "Diamondbloom", "A crook finds a diamond nugget in one leaf in four. Nine make a diamond.",
                        "diamond nuggets", "16", "64", "256"},
                {"emeraldbloom", "Emeraldbloom", "Its leaves rarely hold an emerald: three in a hundred to a crook.", "emeralds",
                        "4", "16", "64"},
                {"supernova", "Supernova", "The last tree. It grows slowly, waits while something is in the way, and opens into one great crown."}};
        String[] steps = {"first", "second", "third"};
        for (String[] tree : trees) {
            words.put("quest.starseed_skies.grow_" + tree[0], tree[1]);
            words.put("quest.starseed_skies.grow_" + tree[0] + ".desc", tree[2]);
            for (int step = 0; step + 4 < tree.length; step++) {
                String star = "quest.starseed_skies." + tree[0] + "_" + (step + 1);
                words.put(star, tree[1] + ": " + steps[step] + " harvest");
                words.put(star + ".desc", "Hand in " + tree[step + 4] + " " + tree[3] + ".");
            }
        }
    }

    /** The Sieving maps' words. The chances they give are SieveTable's; SievingTest holds them to it. */
    static void sievingWords(Map<String, String> words) {
        // A material's name, then each thing it holds: its star's id, its name and how often in a hundred a string mesh finds it
        String[][] materials = {
                {"gravel", "flint:Flint:25", "coal:Coal:12", "iron:Iron Nuggets:20", "copper:Copper Nuggets:20", "gold:Gold Nuggets:5",
                        "redstone:Redstone:8", "lapis:Lapis Lazuli:5", "amethyst:Amethyst Shards:2", "deepslate:Deepslate:10",
                        "heavycore:Heavy Core:1"},
                {"sand", "cane:Sugar Cane:8", "cactus:Cactus:5", "kelp:Kelp:5", "bamboo:Bamboo:3", "pickle:Sea Pickles:3",
                        "cocoa:Cocoa Beans:3", "sponge:Sponge:3", "nautilus:Diamond Nautilus Armor:1"},
                {"dirt", "pebble:Pebbles:50", "wheat:Wheat Seeds:20", "beetroot:Beetroot Seeds:8", "pumpkin:Pumpkin Seeds:5",
                        "melon:Melon Seeds:5", "stardust:Stardust:5", "berries:Sweet Berries:3", "moss:Moss:2"},
                {"clay", "oak:Oak Sapling:5", "spruce:Spruce Sapling:5", "birch:Birch Sapling:5", "jungle:Jungle Sapling:5",
                        "acacia:Acacia Sapling:5", "darkoak:Dark Oak Sapling:5", "cherry:Cherry Sapling:5",
                        "mangrove:Mangrove Propagule:5"},
                {"soul sand", "quartz:Nether Quartz:20", "glowstone:Glowstone Dust:12", "bone:Bone:12", "wart:Nether Wart:8",
                        "crimson:Crimson Fungus:3", "warped:Warped Fungus:3", "breeze:Breeze Rod:1"},
                {"soul soil", "gunpowder:Gunpowder:10", "blaze:Blaze Powder:5", "weeping:Weeping Vines:3", "twisting:Twisting Vines:3",
                        "tear:Ghast Tear:2", "crimsonnylium:Crimson Nylium:2", "warpednylium:Warped Nylium:2", "echo:Echo Shard:1"}};
        for (String[] material : materials) {
            for (int i = 1; i < material.length; i++) {
                String[] find = material[i].split(":");
                int chance = Integer.parseInt(find[2]);
                String how = chance >= 15 ? "Often" : chance > 3 ? "Sometimes" : "Rarely";
                words.put("quest.starseed_skies.sift_" + find[0], find[1]);
                words.put("quest.starseed_skies.sift_" + find[0] + ".desc", how + " in " + material[0] + ": " + chance
                        + " in 100 with string, " + (chance * 2 >= 100 ? "every time" : chance * 2 + " in 100") + " with diamond.");
            }
        }
        for (String[] star : new String[][] {
                {"gravel", "Gravel", "Hammer cobblestone into gravel and show one here. A better mesh finds more of everything on this wheel."},
                {"sand", "Sand", "Hammer gravel into sand and show one here."},
                {"dirt", "Dirt", "Show some dirt. Two dirt and two gravel craft four coarse dirt, and a hoe turns each back into dirt."},
                {"clay", "Clay", "Hammer sand into clay and show one here. Its wheel holds the saplings of the other woods."},
                {"soulsand", "Soul Sand", "It drifts on rocks in the Nether. Show one here."},
                {"soulsoil", "Soul Soil", "Hammer soul sand into soul soil and show one here."},
                {"woodenhammer", "Wooden Hammer", "It breaks cobblestone into gravel. Show one."},
                {"stonehammer", "Stone Hammer", "The same work, for longer. Show one."},
                {"sieve", "Sieve", "Put a mesh on it, then a block, and click until it is sifted. Show one."},
                {"stringmesh", "String Mesh", "Three string and six sticks. The better meshes are counted against it. Show one."},
                {"flintmesh", "Flint Mesh", "A string mesh with four flint round it. Each find is a quarter likelier. Show one."},
                {"ironmesh", "Iron Mesh", "A flint mesh with four iron ingots round it. Half again as likely as string. Show one."},
                {"diamondmesh", "Diamond Mesh", "An iron mesh with four diamonds round it. Twice as likely as string. Show one."},
                {"autosieve", "Auto Sieve", "With power and any of the meshes it sifts by itself. Show one."}}) {
            words.put("quest.starseed_skies.sift_" + star[0], star[1]);
            words.put("quest.starseed_skies.sift_" + star[0] + ".desc", star[2]);
        }
    }

    /** The four Nexium maps: their tabs and rows, and what each star shows. */
    static void nexiumWords(Map<String, String> words) {
        String screen = "screen.starseed_skies.chart.";
        for (String[] line : new String[][] {{"chapter.storage", "Storage"}, {"chapter.power", "Power"}, {"chapter.farms", "Farms"},
                {"chapter.gear", "Gear"}, {"row.drawers", "Drawers"}, {"row.upgrades", "Upgrades"}, {"row.barrels", "Barrels"},
                {"row.network", "Network"}, {"row.crafting", "Crafting"}, {"row.tanks", "Tanks"}, {"row.machines", "Machines"},
                {"row.thermal", "Thermal"}, {"row.sun", "Sun and core"}, {"row.batteries", "Batteries"}, {"row.cells", "Cells"},
                {"row.conduits", "Conduits"}, {"row.fields", "Fields"}, {"row.pens", "Pens and water"}, {"row.monsters", "Monsters"},
                {"row.nether", "Nether and End"}, {"row.works", "Works"}, {"row.multitools", "Multitools"},
                {"row.build", "Build and fly"}, {"row.backpack", "Backpack"}, {"row.armour", "Nexium armour"},
                {"row.arms", "Nexium arms"}, {"row.gadgets", "Gadgets"}, {"show_one", "Click the star to show it"}}) {
            words.put(screen + line[0], line[1]);
        }
        for (String[] star : new String[][] {
                // Storage
                {"drawer", "Drawer", "Holds a great many of one item. Any wood and any size counts."},
                {"compacting_drawer", "Compacting Drawer", "Keeps nuggets, ingots and blocks as one pile, whichever you put in."},
                {"drawer_controller", "Drawer Controller", "Drawers touching it, or each other, answer as one, up to 12 blocks away."},
                {"padlock", "Padlock", "Locks a chest, drawer or machine to you and the players you list."},
                {"lock_upgrade", "Drawer Key", "Locks a drawer to what it holds, even when empty. The key is never used up."},
                {"trash_can", "Trash Can", "Destroys what goes in, so that a full farm never backs up."},
                {"controller_slave", "Controller Slave", "Carries a Drawer Controller's reach on to more drawers."},
                {"iron_capacity_upgrade", "Iron Capacity Upgrade", "A drawer holds twice as much. Four fit, and they add up."},
                {"gold_capacity_upgrade", "Gold Capacity Upgrade", "A drawer holds four times as much."},
                {"diamond_capacity_upgrade", "Diamond Capacity Upgrade", "A drawer holds eight times as much."},
                {"emerald_capacity_upgrade", "Emerald Capacity Upgrade", "A drawer holds sixteen times as much."},
                {"netherite_capacity_upgrade", "Netherite Capacity Upgrade", "A drawer holds 32 times as much."},
                {"nexium_capacity_upgrade", "Nexium Capacity Upgrade", "A drawer holds 64 times as much, the most one upgrade gives."},
                {"void_upgrade", "Void Upgrade", "A drawer throws away what no longer fits. Handy for cobblestone."},
                {"iron_barrel", "Iron Barrel", "45 slots. A barrel upgrade raises a barrel where it stands, contents and all."},
                {"gold_barrel", "Gold Barrel", "66 slots, raised from an Iron Barrel."},
                {"diamond_barrel", "Diamond Barrel", "84 slots, raised from a Gold Barrel."},
                {"emerald_barrel", "Emerald Barrel", "102 slots, raised from a Diamond Barrel."},
                {"netherite_barrel", "Netherite Barrel", "120 slots, raised from an Emerald Barrel."},
                {"nexium_barrel", "Nexium Barrel", "138 slots, the biggest barrel there is."},
                {"storage_connector", "Storage Connector", "Joins every chest, barrel and drawer touching it to the network."},
                {"crafting_terminal", "Crafting Terminal", "Everything on the network in one screen, beside a crafting grid."},
                {"disk_drive", "Disk Drive", "Holds eight storage disks on the network."},
                {"16k_storage_disk", "16k Storage Disk", "16,000 items of any kinds."},
                {"64k_storage_disk", "64k Storage Disk", "64,000 items of any kinds."},
                {"256k_storage_disk", "256k Storage Disk", "256,000 items of any kinds."},
                {"1m_storage_disk", "1M Storage Disk", "A million items of any kinds."},
                {"nexium_storage_disk", "Nexium Storage Disk", "Four million items of any kinds."},
                {"filtered_connector", "Filtered Connector", "Joins only the one storage it faces, through a filter."},
                {"blank_pattern", "Blank Pattern", "A recipe waiting to be written."},
                {"pattern_encoder", "Pattern Encoder", "Writes a recipe onto a Blank Pattern."},
                {"autocrafter", "Autocrafter", "Crafts what the network is asked for, and feeds machines touching it."},
                {"autocraft_monitor", "Autocrafting Monitor", "Lists every craft with its progress, and can cancel one."},
                {"crafting_storage_tablet", "Crafting Storage Tablet", "Opens your storage network from anywhere, in any dimension."},
                {"dimensional_input", "Dimensional Input", "Takes items and fluids and sends them to its outputs, any distance."},
                {"dimensional_output", "Dimensional Output", "Where what a Dimensional Input takes comes out."},
                {"iron_fluid_tank", "Iron Fluid Tank", "16 buckets of one fluid."},
                {"gold_fluid_tank", "Gold Fluid Tank", "64 buckets of one fluid."},
                {"diamond_fluid_tank", "Diamond Fluid Tank", "256 buckets of one fluid."},
                {"nexium_fluid_tank", "Nexium Fluid Tank", "1,024 buckets of one fluid."},
                {"fluid_drawer_1x1", "Fluid Drawer", "32 buckets of one fluid, and it takes a drawer's upgrades."},
                {"fluid_intake", "Fluid Intake", "Draws from the water or lava touching it. An endless source is never drained."},
                // Power
                {"combustion_generator", "Combustion Generator", "Burns any furnace fuel for 40 NE a tick."},
                {"nexium_combustion_generator", "Nexium Combustion Generator", "Eight Combustion Generators in one block: 320 NE a tick."},
                {"nexus_furnace", "Nexus Furnace", "Cooks eight stacks at once on power."},
                {"power_meter", "Power Meter", "Shows what a conduit network makes, uses and stores."},
                {"freezer", "Freezer", "Turns water into ice."},
                {"water_spring", "Infinite Water Source", "Beside a Fluid Intake, a bucket of water every ten seconds, anywhere."},
                {"lava_spring", "Infinite Lava Source", "Beside a Fluid Intake, a bucket of lava every ten seconds, for good."},
                {"thermal_generator", "Thermal Generator", "Burns lava for 80 NE a tick."},
                {"advanced_thermal_generator", "Advanced Thermal Generator", "Burns lava for 320 NE a tick."},
                {"nexium_thermal_generator", "Nexium Thermal Generator", "Burns lava for 1,280 NE a tick."},
                {"solar_panel", "Solar Panel", "30 NE a tick by day under open sky, less in rain, nothing at night."},
                {"nexium_solar_panel", "Nexium Solar Panel", "The work of eight Solar Panels: 240 NE a tick by day."},
                {"redstone_fuel_rod", "Redstone Fuel Rod", "What the Redstone Reactor burns. Nine fit."},
                {"redstone_reactor", "Redstone Reactor", "The strongest generator: 1,800 NE a tick with nine rods."},
                {"iron_battery", "Iron Battery", "Stores 250,000 NE."},
                {"gold_battery", "Gold Battery", "Stores a million NE."},
                {"diamond_battery", "Diamond Battery", "Stores ten million NE."},
                {"nexium_battery", "Nexium Battery", "Stores a billion NE."},
                {"charging_station", "Charging Station", "Charges cells, Jetpacks and Tablets from the power beside it."},
                {"iron_cell", "Iron Cell", "A battery for what you carry: 250,000 NE."},
                {"gold_cell", "Gold Cell", "A battery for what you carry: a million NE."},
                {"diamond_cell", "Diamond Cell", "A battery for what you carry: ten million NE."},
                {"nexium_cell", "Nexium Cell", "A battery for what you carry: a hundred million NE."},
                {"conduit", "Conduit", "Carries items, fluids and power together: 2,500 NE a tick."},
                {"advanced_conduit", "Advanced Conduit", "The second tier: 50,000 NE a tick, and faster with items and fluids."},
                {"nexium_conduit", "Nexium Conduit", "The third tier: a million NE a tick."},
                {"conduit_wrench", "Conduit Wrench", "Sets what each side of a conduit does."},
                {"conduit_speed_upgrade", "Conduit Speed Upgrade", "Moves items and fluids faster. Three fit in a conduit's side."},
                {"transfer_speed_upgrade", "Transfer Speed Upgrade", "A Dimensional Input sends 16 items at a time, or stacks with two."},
                {"basic_filter", "Basic Filter", "Lets up to nine items through, or keeps them out."},
                {"advanced_filter", "Advanced Filter", "A filter that goes by item tags too, such as every ore."},
                // Farms
                {"farm_assembler", "Farm Assembler", "Builds every one-block farm from what you put into it."},
                {"sugar_cane_farm", "Sugar Cane Farm", "Sugar cane from one block, on power."},
                {"crop_farm", "Crop Farm", "Wheat, carrots, potatoes and beetroot from one block."},
                {"bamboo_farm", "Bamboo Farm", "Bamboo from one block."},
                {"gourd_farm", "Gourd and Cactus Farm", "Melons, pumpkins, cactus and kelp, all at once."},
                {"moss_farm", "Moss Farm", "Moss and pale moss, with no bone meal."},
                {"tree_farm", "Tree Farm", "Grows the logs you pick."},
                {"livestock_farm", "Livestock Farm", "What cows, pigs, sheep and chickens give."},
                {"bee_farm", "Bee Farm", "Honeycomb and bottles of honey."},
                {"froglight_farm", "Froglight Farm", "All three froglights."},
                {"ocean_farm", "Ocean Farm", "Prismarine, fish and what the drowned drop."},
                {"villager_breeder", "Villager Breeder", "A grown villager with no job every ten minutes."},
                {"captured_mob", "Captured Mob", "Sneak and right-click a mob with an empty hand to pick it up."},
                {"monster_farm", "Monster Farm", "The drops of the common monsters, from one block."},
                {"iron_farm", "Iron Farm", "Iron that nobody has to sieve for."},
                {"slime_farm", "Slime Farm", "Slime balls from one block."},
                {"witch_farm", "Witch Farm", "What a witch drops, redstone and glowstone among it."},
                {"xp_farm", "Experience Farm", "Makes experience and keeps it until you take it."},
                {"hostile_mob_switch", "Hostile Mob Switch", "While it is on, no hostile mob spawns near any player."},
                {"nether_wart_farm", "Nether Wart Farm", "Nether wart from one block."},
                {"nether_mob_farm", "Nether Mob Farm", "What blazes, ghasts and magma cubes drop."},
                {"piglin_barter", "Piglin Barter Farm", "What piglins barter, and now and then ancient debris."},
                {"zombified_piglin_farm", "Zombified Piglin Farm", "Gold nuggets and ingots."},
                {"wither_skeleton_farm", "Wither Skeleton Farm", "Coal, bones and sometimes a wither skeleton's skull."},
                {"shulker_farm", "Shulker Farm", "Shulker shells."},
                {"generator_farm", "Generator", "Cobblestone, gravel, sand, dirt, clay and more from one block. You pick."},
                {"gem_farm", "Gem Farm", "Diamonds and emeralds, every five minutes. Its deepslate is sieved."},
                // Gear
                {"stone_aiot", "Stone AIOT", "Pickaxe, axe, shovel, hoe and sword in one, in stone."},
                {"copper_aiot", "Copper AIOT", "All five tools in one, in copper."},
                {"iron_aiot", "Iron AIOT", "All five tools in one, in iron."},
                {"golden_aiot", "Golden AIOT", "All five tools in one, in gold."},
                {"diamond_aiot", "Diamond AIOT", "All five tools in one, in diamond."},
                {"netherite_aiot", "Netherite AIOT", "All five tools in one, in netherite."},
                {"nexium_aiot", "Nexium AIOT", "The best of them, with Haste II while you hold it."},
                {"iron_builder", "Iron Construction Builder", "Builds out from the block you click, up to nine at a time."},
                {"diamond_builder", "Diamond Construction Builder", "Up to 27 blocks a click."},
                {"netherite_builder", "Netherite Construction Builder", "Up to 64 blocks a click."},
                {"nexium_builder", "Nexium Construction Builder", "Up to 128 blocks a click, and it never breaks."},
                {"iron_jetpack", "Iron Jetpack", "Short hops, with no hover. It flies on a battery cell."},
                {"jetpack", "Diamond Jetpack", "Full flight, with hover."},
                {"nexium_jetpack", "Nexium Jetpack", "Full flight, and faster."},
                {"bedrock_breaker_elixir", "Elixir of Bedrock Breaking", "For five minutes a diamond pickaxe or better mines bedrock."},
                {"backpack", "Backpack", "36 stacks worn on your back, with room for six modules."},
                {"auto_torch_module", "Auto Torch Module", "Places torches wherever a monster could still spawn nearby."},
                {"restocking_module", "Restocking Module", "Tops up the stack you are using from the Backpack."},
                {"feeding_module", "Feeding Module", "Eats for you from the Backpack."},
                {"crafting_module", "Crafting Module", "A crafting grid on the Backpack's screen."},
                {"compacting_module", "Compacting Module", "Packs what the Backpack holds into blocks."},
                {"sort_module", "Sort Module", "Sorts the Backpack each time you close it."},
                {"magnet_module", "Magnet Module", "Pulls dropped items straight into the Backpack."},
                {"void_module", "Void Module", "Destroys what is on its list as you pick it up."},
                {"stacking_module", "Stacking Module", "Each of the Backpack's slots holds twice as much."},
                {"nexium_ingot", "Nexium Ingot", "A diamond, an emerald and a netherite ingot make three."},
                {"nexium_block", "Block of Nexium", "Nine ingots. A beacon can stand on it."},
                {"nexium_helmet", "Nexium Helmet", "A netherite helmet and a Nexium ingot, at a smithing table."},
                {"nexium_chestplate", "Nexium Chestplate", "A netherite chestplate and a Nexium ingot, at a smithing table."},
                {"nexium_leggings", "Nexium Leggings", "Netherite leggings and a Nexium ingot, at a smithing table."},
                {"nexium_boots", "Nexium Boots", "Netherite boots and a Nexium ingot, at a smithing table."},
                {"nexium_shield", "Nexium Shield", "An axe puts it out of use for only half as long."},
                {"nexium_shears", "Nexium Shears", "Everything shears do, for far longer."},
                {"nexium_sword", "Nexium Sword", "One more attack damage than netherite."},
                {"nexium_spear", "Nexium Spear", "A step past the netherite spear."},
                {"nexium_mace", "Nexium Mace", "The mace, one step up. Its heavy core and breeze rod are sieved."},
                {"nexium_trident", "Nexium Trident", "Hits for ten in the hand and nine thrown."},
                {"nexium_bow", "Nexium Bow", "Its arrows fly faster, and it draws sooner."},
                {"nexium_crossbow", "Nexium Crossbow", "Its arrows fly faster and hit harder."},
                {"nexium_dog_armor", "Nexium Dog Armor", "For the dog that comes out of a Dog Egg."},
                {"nexium_horse_armor", "Nexium Horse Armor", "The toughest thing a horse can wear."},
                {"nexium_nautilus_armor", "Nexium Nautilus Armor", "The toughest thing a nautilus can wear."},
                {"magnet", "Magnet", "Pulls items and experience to you from your trinket slot."},
                {"enchanted_grindstone", "Enchanted Grindstone", "Takes enchantments off one at a time, each onto a book."},
                {"elevator", "Elevator", "Right-click one to go to any other in the same column."},
                {"nexus_link_module", "Nexus Link Module", "What your tool mines goes into your storage network."},
                {"reinforced_glass", "Reinforced Glass", "Tinted glass that only you can break."},
                {"dimensional_anchor", "Dimensional Anchor", "Keeps the chunks around it loaded."},
                {"temppad", "Temppad", "Saves places and opens a doorway to one of them."},
                {"large_sponge", "Large Sponge", "Nine sponges in one. Sponges are sieved from sand."},
                {"huge_sponge", "Huge Sponge", "Nine Large Sponges in one."},
                {"giant_sponge", "Giant Sponge", "Nine Huge Sponges in one."}}) {
            words.put("quest.starseed_skies.nx_" + star[0], star[1]);
            words.put("quest.starseed_skies.nx_" + star[0] + ".desc", star[2]);
        }
    }


    /** The shop's words. What it sells is in src/main/java/net/starseed/quest/Shop.java. */
    static void bountyWords(Map<String, String> words) {
        String screen = "screen.starseed_skies.chart.";
        for (String[] line : new String[][] {{"chapter.bounties", "Bounties"}, {"swap", "Swap"},
                {"bounty_ready", "Click to hand these in"}, {"bounty_gathering", "Still gathering"},
                {"bounty_about", "Hand these in and they are used up. A new job takes this one's place."},
                {"bounty_short", "%s more to gather"}, {"swap_now", "Click to swap this job, for %s stardust"},
                {"swap_hint", "Swap changes a job you do not want, for %s stardust"},
                {"swap_hint_short", "Swap: a new job for %s stardust"}, {"filled", "%s bounties filled"},
                {"filled_one", "%s bounty filled"}}) {
            words.put(screen + line[0], line[1]);
        }
    }

    static void shopWords(Map<String, String> words) {
        String screen = "screen.starseed_skies.chart.";
        for (String[] line : new String[][] {{"group.trade", "Trade"}, {"chapter.shop", "Shop"}, {"shop_title", "Stardust Shop"},
                {"stall.keepsakes", "Keepsakes"}, {"stall.supplies", "Supplies"}, {"shop_row.trims", "Trims"},
                {"shop_row.sherds", "Sherds"}, {"shop_row.treasures", "Treasures"}, {"shop_row.finds", "Sieve finds"},
                {"shop_row.saplings", "Saplings"}, {"shop_row.blocks", "Blocks"}, {"purse", "You have %s stardust"}, {"price", "Price"},
                {"you_have", "You have %s"}, {"buy", "Click to buy"}, {"short_dust", "%s stardust short"}, {"many", "%s x%s"}}) {
            words.put(screen + line[0], line[1]);
        }
        // Each trim is told by where the sky world would have to find it
        for (String[] trim : new String[][] {{"sentry", "pillager outposts"}, {"dune", "desert temples"}, {"coast", "shipwrecks"},
                {"wild", "jungle temples"}, {"ward", "ancient cities"}, {"vex", "woodland mansions"}, {"eye", "strongholds"},
                {"tide", "ocean monuments"}, {"wayfinder", "trail ruins"}, {"raiser", "trail ruins"}, {"shaper", "trail ruins"},
                {"host", "trail ruins"}, {"silence", "ancient cities"}, {"flow", "trial chambers"}, {"bolt", "trial chambers"}}) {
            words.put("shop.starseed_skies." + trim[0] + "_armor_trim_smithing_template",
                    "From " + trim[1] + ", which a sky world has none of. Seven diamonds and a block copy it.");
        }
        for (String sherd : ("angler archer arms_up blade brewer burn danger explorer flow friend guster heart heartbreak howl miner "
                + "mourner plenty prize scrape sheaf shelter skull snort").split(" ")) {
            words.put("shop.starseed_skies." + sherd + "_pottery_sherd",
                    "From ruins a sky world has none of. With bricks or more sherds it makes a decorated pot.");
        }
        for (String[] ware : new String[][] {
                {"music_disc_otherside", "From dungeons, strongholds and ancient cities, which a sky world has none of."},
                {"music_disc_5", "From ancient cities, in pieces. Here it comes whole."},
                {"music_disc_relic", "Dug up in trail ruins, which a sky world has none of."},
                {"music_disc_creator", "From trial chambers, which a sky world has none of."},
                {"music_disc_creator_music_box", "From trial chambers, which a sky world has none of."},
                {"music_disc_precipice", "From trial chambers, which a sky world has none of."},
                {"music_disc_bounce", "From mineshafts, which a sky world has none of."},
                {"heart_of_the_sea", "From buried treasure, which a sky world has none of. A conduit needs one."},
                {"deepslate", "Sieved from gravel. Sixteen at a time, for when building will not wait."},
                {"heavy_core", "Rare in gravel. The heart of a mace."},
                {"sponge", "Sometimes in sand. Nexium's sponges are made of it."},
                {"diamond_nautilus_armor", "Rare in sand. Armor for a nautilus, and the start of Nexium's."},
                {"breeze_rod", "Rare in soul sand. A mace needs one."},
                {"echo_shard", "Rare in soul soil. Buy one when the sieve is being stubborn."},
                {"amethyst_shard", "Sometimes in gravel. Four make a block of amethyst."},
                {"crimson_nylium", "Rare in soul soil. Bone meal grows a crimson forest's plants on it."},
                {"warped_nylium", "Rare in soul soil. Bone meal grows a warped forest's plants on it."},
                {"oak_sapling", "Sieved from clay. Here is one right away."},
                {"spruce_sapling", "Sieved from clay. Four in a square grow a tall one."},
                {"birch_sapling", "Sieved from clay. Here is one right away."},
                {"jungle_sapling", "Sieved from clay. Cocoa grows on its wood."},
                {"acacia_sapling", "Sieved from clay. It grows bent."},
                {"dark_oak_sapling", "Sieved from clay. It takes four in a square to grow."},
                {"cherry_sapling", "Sieved from clay. Pink petals when it is grown."},
                {"mangrove_propagule", "Sieved from clay. Plant it and a mangrove grows."},
                {"dirt", "A stack of it, ready for the sieve."},
                {"gravel", "A stack of it, without the hammering."},
                {"sand", "A stack of it, without the hammering."},
                {"clay", "A stack of it, ready for the sieve."},
                {"soul_sand", "A stack of it, without a trip to the Nether."},
                {"soul_soil", "A stack of it, without hammering soul sand."}}) {
            words.put("shop.starseed_skies." + ware[0], ware[1]);
        }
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
                {"group.production", "Production"}, {"chapter.sieving", "Sieving"}, {"chapter.deepsieving", "Deep Sieving"}, {"group.storage", "Storage & Power"},
                {"chapter.nexium", "Nexium"}, {"group.challenges", "Challenges"}, {"chapter.trophies", "Trophies"},
                {"lit", "%s of %s stars lit"}, {"needs", "Needs"}, {"needs_nothing", "Needs nothing"}, {"reward", "Reward"},
                {"pin", "Right-click a star to pin it"}, {"locked", "Light the star before this one first"},
                {"light", "Click the star to light it"}, {"hand_in", "Click the star to hand these in"}, {"short", "You have %s of %s"},
                {"claim", "Click the star to claim your reward"}, {"claimed", "Claimed"}, {"no_room", "Make room in your inventory first"},
                {"relic_again", "Click the star for another %s"},
                {"other_world", "The star chart only works in Starseed Skies worlds"}, {"fortress", "Fortress: %s blocks"},
                {"fortress_elsewhere", "Find the way in the Nether"}, {"fortress_none", "No fortresses in this world"},
                {"kept", "You keep it"}, {"show", "Click the star to show these"}, {"shown", "Done"}, {"new_dawn", "New Dawn %s"},
                {"wall_lit", "%s of %s lit"}, {"row.gates", "Gates"}, {"row.feats", "Feats"}, {"row.totals", "Totals"},
                {"of", "%s of %s"}, {"kilometres", "%s of %s km"}, {"from_new_dawn", "Its trophy comes from New Dawn"},
                {"by_itself", "It lights by itself"}, {"claim_trophy", "Click the slot to claim your trophy"},
                {"pin_slot", "Right-click a slot to pin it"}, {"tree.starwood", "Starwood"}, {"tree.stonebloom", "Stone"},
                {"tree.ironbloom", "Iron"}, {"tree.copperbloom", "Copper"}, {"tree.goldbloom", "Gold"}, {"tree.diamondbloom", "Diamond"},
                {"tree.emeraldbloom", "Emerald"}, {"tree.supernova", "Supernova"}, {"handed_in", "Handed in %s"}, {"seed", "Seed"},
                {"starseed_from", "From the chest on your rock, and Starwood leaves"}, {"grown", "Grown in this world"},
                {"grows", "It lights when the tree grows in this world"}, {"opens_with", "Opens with %s"}}) {
            words.put(screen + "." + line[0], line[1]);
        }
        for (String[] slot : new String[][] {
                {"trophy_driftwood", "Driftwood", "Light The Gate, at the end of the first chapter."},
                {"trophy_ember", "Ember", "Light The Ember Gate, at the end of the second chapter."},
                {"trophy_current", "Current", "Light The Current Gate, at the end of the third chapter."},
                {"trophy_void", "Void", "Light The Void Gate, at the end of the fourth chapter."},
                {"trophy_supernova", "Supernova", "Light New Dawn, at the end of the last chapter."},
                {"wither_down", "Wither Down", "Kill the Wither."},
                {"dragon_down", "Dragon Down", "Kill the Ender Dragon."},
                {"full_orchard", "Full Orchard", "Grow all seven star trees in this world, from Starwood to Emeraldbloom."},
                {"farmhand", "Farmhand", "Get your hands on eight kinds of Nexium farm."},
                {"full_beacon", "Full Beacon", "Build a beacon on all four levels of its pyramid."},
                {"sifter", "Sifter", "Sift 10,000 blocks in this world, by hand or with an Auto Sieve."},
                {"miner", "Miner", "Mine 10,000 blocks."},
                {"forester", "Forester", "Grow 100 star trees in this world."},
                {"traveller", "Traveller", "Travel 100 kilometres: on foot, in flight or however you like."},
                {"builder", "Builder", "Place 5,000 blocks."}}) {
            words.put("trophy.starseed_skies." + slot[0], slot[1]);
            words.put("trophy.starseed_skies." + slot[0] + ".desc", slot[2]);
        }
        treeWords(words);
        sievingWords(words);
        nexiumWords(words);
        shopWords(words);
        bountyWords(words);
        words.put("message.starseed_skies.tree", "Star lit: %s has grown");
        words.put("hud.starseed_skies.fortress", "Fortress");
        words.put("hud.starseed_skies.fortress_blocks", "%s blocks");
        for (String[] star : new String[][] {
                {"start", "A Single Star-Seed", "Click this star to light it, and again for your reward. Your chest is waiting on the rock."},
                {"chest", "Supplies", "Take the Starseeds, bone meal and bread from the chest. Light this star, then plant a Starseed."},
                {"plant", "Put Down Roots", "Plant a Starseed on the dirt and use bone meal on it. Punch the trunk and bring one log here."},
                {"logs", "Timber", "Bring three more logs. You get two Starseeds for them: plant those for a steady supply."},
                {"planks", "Boards", "Open your inventory and put a log in the crafting grid to make planks. Bring four."},
                {"crook", "The Crook", "Make a crafting table. Crook: 2 sticks along the top, 2 under the right one. Make two."},
                {"seeds", "Scatter", "Hold your crook and break the pink leaves for Starseeds. Bring four, and plant any spares."},
                {"string", "Threads", "The crook also finds string in the leaves. Bring two, and keep three more for a mesh."},
                {"stardust", "Stardust", "The crook finds stardust in the leaves too. Bring four, and save eight more for later."},
                {"stonebloom", "A Stone That Grows", "At a crafting table, add 4 stardust to a Starseed. Make two: bring one here, plant the other."},
                {"pebbles", "Stone Harvest", "Grow your Stonebloom with bone meal, then break its leaves with the crook. Bring 8 pebbles."},
                {"cobble", "First Stone", "Four pebbles make cobblestone. Bring eight."},
                {"furnace", "Warmth", "Eight cobblestone make a furnace. Bring one."},
                {"stonecrook", "A Sturdier Crook", "A stone crook lasts far longer. Bring one."},
                {"hammer", "The Hammer", "At the table: 2 planks and 2 sticks in a hammer shape, handle down to the left. Make two."},
                {"stonehammer", "A Heavier Swing", "Like the wooden hammer, with cobblestone for the head. Bring one."},
                {"gravel", "Crushed", "Place cobblestone on the ground and break it with your hammer. Bring four gravel."},
                {"sieve", "The Sieve", "At the table: a U of five planks on two stick legs. Make two: this star keeps one."},
                {"mesh", "A Fine Net", "3 string down the middle, sticks down both sides. Make two: one here, one on your sieve."},
                {"flint", "Sharp Finds", "Right-click your sieve with the mesh, then with gravel, and keep clicking. Bring four flint."},
                {"iron", "A Little Iron", "Gravel holds specks of iron. Bring six nuggets."},
                {"copper", "A Little Copper", "And specks of copper. Bring six nuggets."},
                {"magnet", "Pull", "A Magnet draws dropped items to you, so less is lost to the void. Bring one."},
                {"connector", "Wired Together", "Four copper nuggets, two redstone, two chests and a hopper make a storage connector. Bring one."},
                {"bench", "Workbench", "Bring a crafting table."},
                {"drawer", "Somewhere to Put It", "Planks and slabs make a Nexium drawer. Bring one."},
                {"gate", "The Gate", "Thirty-two cobblestone close the first age and earn the Ember Relic, the key to the next."},
                // Chapter II. Keep descriptions short: the chart shows three lines, and fewer words fit in a small window
                {"relic", "The Ember Relic", "The Gate gave you this, and it is still warm. It opens the Ember Age."},
                {"bucket", "Carry It", "Three iron ingots make a bucket. Bring one."},
                {"barrel", "Dew Barrel", "Six planks and a copper ingot. Bring one, and build another to keep."},
                {"water", "First Water", "A Dew Barrel fills itself in about a minute. Bucket it out. You get the bucket back."},
                {"crucible", "Crucible", "Seven cobblestone, set out like a cauldron. Bring one, and build another to keep."},
                {"lava", "First Fire", "Set a crucible over a torch and click sixteen cobblestone in. A minute later, bucket out lava."},
                {"quarry", "Endless Stone", "Water meeting lava makes cobblestone that never runs out. Bring sixty-four."},
                {"stone", "Smelted", "Cobblestone smelts into stone. Bring sixteen."},
                {"blast", "Hotter", "Five iron ingots, a furnace and three smooth stone make a blast furnace. Bring one."},
                {"generator", "First Power", "A Combustion Generator burns coal into power: copper block, furnace, redstone, iron nuggets."},
                {"nexus", "The Nexus Furnace", "Smoker, furnace, blast furnace, copper and redstone blocks, iron nuggets. It runs on power."},
                {"embergate", "The Ember Gate", "Four gold ingots close the second age and earn the Current Relic."},
                {"ironbloom", "A Metal Tree", "A Stonebloom Seed and four iron nuggets. Its leaves drop iron to your crook."},
                {"ironharvest", "Iron Harvest", "Bring thirty-two iron nuggets."},
                {"copperbloom", "A Red Tree", "A Stonebloom Seed and four copper nuggets. Bring one."},
                {"copperblock", "Block by Block", "Nine copper ingots make a block. The generator and the Nexus Furnace each need one too."},
                {"goldbloom", "A Bright Tree", "A Stonebloom Seed and four gold nuggets, sieved from gravel. Bring one."},
                {"goldharvest", "Gold Harvest", "Bring sixteen gold nuggets."},
                {"hopper", "Funnel", "Five iron ingots and a chest make a hopper. Bring one."},
                {"aiot", "One Tool", "Craft the five iron tools, then combine them into Nexium's Iron AIOT. Bring it."},
                {"compacting", "Packed Away", "A drawer, stone, pistons and a nugget. It holds nuggets, ingots and blocks as one."},
                {"charcoal", "Fuel", "Smelt logs into charcoal. Bring eight."},
                {"smoker", "Smoke", "Four logs round a furnace make a smoker. The Nexus Furnace needs one too."},
                {"redstone", "Red Dust", "Gravel holds a little redstone. Bring four."},
                {"pressed", "Pressed Stone", "Nine cobblestone press into one compressed cobblestone. Bring four."},
                // Chapter III
                {"spark", "The Current Relic", "It hums in your hand. It opens the age where things run by themselves."},
                {"assembler", "Farm Assembler", "Four crafting tables. Bring one, and you get it back."},
                {"gravelfarm", "Endless Gravel", "Make a Generator farm at the Assembler. Bring it. You get it back."},
                {"ontap", "On Tap", "Power the Generator, pick gravel in its Outputs menu and bring 128."},
                {"autosieve", "Hands Free", "Build an Auto Sieve. With power and a mesh it sieves by itself. You get it back."},
                {"haul", "First Haul", "Bring sixty-four iron nuggets."},
                {"red", "Red Flood", "Bring sixty-four redstone."},
                {"blue", "Blue Stones", "Gravel hides lapis lazuli. Bring sixteen."},
                {"blocks", "Iron by the Block", "Bring four iron blocks."},
                {"currentgate", "The Current Gate", "Eight redstone blocks close the third age and earn the Void Relic."},
                {"conduit", "Move It", "Conduits carry items, water, lava and power. Bring eight; you get them back."},
                {"wrench", "The Wrench", "A Conduit Wrench changes what each side of a conduit does. Bring one."},
                {"cane", "Sweet Cane", "Sieved sand now and then hides sugar cane. Plant it by water and bring eight."},
                {"filter", "Sorting Out", "A Basic Filter tells a conduit what to carry. Bring one."},
                {"intake", "Drink It In", "A Fluid Intake draws in the water it touches. Bring one."},
                {"tank", "Holding Tank", "Bring an Iron Fluid Tank. You get it back."},
                {"canefarm", "Cane Farm", "Make a Sugar Cane Farm at the Assembler. Bring it. You get it back."},
                {"pattern", "Patterns", "A Pattern Encoder writes recipes down. Bring one."},
                {"autocrafter", "It Builds Itself", "An Autocrafter makes things from your patterns. Bring one."},
                {"twice", "Twice the Power", "Machines are hungry. Bring two Combustion Generators; you get both back."},
                {"treefarm", "Tree Farm", "Make a Tree Farm at the Assembler from any logs. Bring it. You get it back."},
                {"lumber", "Endless Wood", "Let the Tree Farm work. Bring 128 oak logs."},
                {"stoke", "Keep It Burning", "Smelt logs into charcoal for your generators. Bring thirty-two."},
                {"battery", "Stored Power", "An Iron Battery keeps spare power for later. Bring one."},
                {"cell", "Pocket Power", "Bring an Iron Cell."},
                {"charger", "Charge Up", "A Charging Station fills your cells. Bring one."},
                {"pull", "Come Here", "A Magnet draws dropped items to you. Bring one; you get it back."},
                // Chapter IV
                {"voidrelic", "The Void Relic", "It weighs nothing. It opens the age of other places, and hands you your first emerald."},
                {"portal", "Into the Red", "Your Generator makes obsidian. Ten for this star, and ten more for the door you walk through."},
                {"rocks", "Drifting Rocks", "The Nether here is empty but for rocks. Watch your step, and bring sixty-four netherrack."},
                {"quartz", "White Veins", "Some rocks are streaked with quartz. Bring thirty-two."},
                {"blaze", "Fortress Fire", "Fortresses still float out there. Bridge to one and bring eight blaze rods."},
                {"soulsand", "Grasping Sand", "Soul sand drifts on rocks of its own. Bring four."},
                {"skulls", "Three Skulls", "Wither skeletons guard the fortresses. Bring three of their skulls; you get them back."},
                {"wither", "The Wither", "Four soul sand and three skulls, far from home. Bring its star; you keep it."},
                {"eyes", "Watching Eyes", "Blaze powder and ender pearls. Endermen crowd where blue specks drift. Bring twelve; keep them."},
                {"frames", "Build a Door", "Craft twelve portal frames. Set them from inside the ring; sneak with an empty hand to lift one."},
                {"endstone", "The Other Side", "Set your eyes in the frames and step through. Bring sixty-four end stone."},
                {"dragon", "Dragon's Breath", "Face the dragon. Catch its breath in glass bottles and bring four."},
                {"voidgate", "The Void Gate", "Four Nexium ingots close the fourth age and earn the Nova Relic, the key to the last."},
                {"terminal", "One Big Chest", "A Crafting Terminal shows all your storage network holds. Bring one; you get it back."},
                {"diskdrive", "Disk Drive", "A Disk Drive holds the disks of a storage network. Bring one; you get it back."},
                {"disk", "First Disk", "Bring a 16k Storage Disk. You get it back."},
                {"controller", "All the Drawers", "A Drawer Controller puts a wall of drawers on the network. Bring one; you get it back."},
                {"bigdisk", "A Bigger Disk", "Bring a 64k Storage Disk. You get it back."},
                {"input", "Send It Home", "A Dimensional Input sends items home from the Nether or the End. Bring one; you get it back."},
                {"output", "Received", "A Dimensional Output takes what the Input sends. Bring one; you get it back."},
                {"anchor", "Stay Awake", "A Dimensional Anchor keeps farms running. Piglins trade its crying obsidian. You get it back."},
                {"diamondbloom", "A Hard Tree", "A Stonebloom Seed and four diamond nuggets. Its leaves drop diamond nuggets to your crook."},
                {"diamonds", "Diamond Harvest", "Bring thirty-six diamond nuggets."},
                {"emeraldbloom", "A Green Tree", "A Stonebloom Seed and an emerald. Its leaves hide emeralds, though not often."},
                {"emeralds", "Emerald Harvest", "Bring eight emeralds."},
                {"barter", "Fair Trade", "Make a Piglin Barter Farm at the Assembler. Bring it; you get it back."},
                {"netherite", "Old Debris", "Ancient debris hides in dark rocks and bastions. Bring a netherite ingot."},
                {"nexium", "Nexium", "A diamond, an emerald and a netherite ingot make Nexium. Bring one; you get it back."},
                {"temppad", "Doorways", "A Temppad opens a door to any place you saved. Bring one; you get it back."},
                // Chapter V
                {"novarelic", "The Nova Relic", "The Void Gate gave you this. It opens the last age."},
                {"light", "Light of Starwood", "Bring sixty-four stardust. It all goes into what comes next."},
                {"weight", "Weight of Stone", "Bring thirty-two compressed cobblestone."},
                {"novairon", "Iron Harvest", "Bring eight blocks of iron."},
                {"novacopper", "Copper Harvest", "Bring eight blocks of copper."},
                {"novagold", "Gold Harvest", "Bring eight blocks of gold."},
                {"novadiamond", "Diamond Heart", "Bring two blocks of diamond."},
                {"novaemerald", "Emerald Heart", "Bring two blocks of emerald."},
                {"novaseed", "The Supernova Seed", "Every age and all seven star trees, in one seed. Craft it; it is yours to plant."},
                {"novaheart", "A Star Is Born", "Grow the seed on open soil, then take the heart from under its crown."},
                {"newdawn", "New Dawn", "Give up one heart for a trophy. Your next world starts with more."},
                {"oldtool", "The Old Tool", "Show your Netherite AIOT. You keep it."},
                {"onetool", "One Tool", "Show your Nexium AIOT. You keep it."},
                {"liftoff", "Lift Off", "Show a Diamond Jetpack. You keep it."},
                {"flight", "Flight", "Show a Nexium Jetpack."},
                {"reactor", "Reactor", "Show a Redstone Reactor."},
                {"sun", "Bottled Sun", "Show a Nexium Solar Panel."},
                {"charge", "Full Charge", "Show a Nexium Battery."},
                {"vault", "Endless Shelves", "Show a Nexium Storage Disk."},
                {"nexiumblock", "A Solid Block", "Show a Block of Nexium."},
                {"bottomless", "Bottomless", "Show a Nexium Barrel."},
                {"armor", "Dressed in Stars", "Show a Nexium Chestplate."},
                {"beacon", "A Light Above", "Show a beacon."},
                {"egg", "The Last Egg", "Show the dragon egg."},
                {"wings", "Borrowed Wings", "Show an elytra, from the cities past the End."}}) {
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
