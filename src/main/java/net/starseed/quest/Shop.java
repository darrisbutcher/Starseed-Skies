package net.starseed.quest;

import java.util.ArrayList;
import java.util.List;

/**
 * What the chart's shop sells for stardust. Keepsakes are what no structure of a sky world can give: armor trims, pottery sherds,
 * some music discs and the heart of the sea. Supplies get past the slow parts. A thing is bought as often as there is stardust
 * for it. Plain Java with ids as strings, so it is tested without the game.
 */
public final class Shop {
    /** What pays. */
    public static final String STARDUST = "starseed_skies:stardust";

    /** One thing on sale: what a purchase gives, how many of it, its price in stardust and the column it stands in. */
    public record Ware(String item, int count, int price, int column) {}

    /** A row of wares, its slots' tops {@code y} units below the first row's. A row with no name carries on the one above. */
    public record Row(String name, int y, List<Ware> wares) {}

    /** One tab of the shop, its columns {@code step} units apart. */
    public record Stall(String id, int step, List<Row> rows) {
        public List<Ware> wares() {
            return rows.stream().flatMap(row -> row.wares().stream()).toList();
        }
    }

    public static final List<Stall> STALLS = List.of(keepsakes(), supplies());

    /** The ware that gives this item, or null. */
    public static Ware find(String item) {
        for (Stall stall : STALLS) {
            for (Ware ware : stall.wares()) {
                if (ware.item().equals(item)) return ware;
            }
        }
        return null;
    }

    private static Stall keepsakes() {
        List<Ware> trims = named("minecraft:%s_armor_trim_smithing_template", 64,
                "sentry dune coast wild ward vex eye tide wayfinder raiser shaper host silence flow bolt");
        List<Ware> treasures = named("minecraft:music_disc_%s", 48, "otherside 5 relic creator creator_music_box precipice bounce");
        treasures.add(new Ware("minecraft:heart_of_the_sea", 1, 64, 8)); // no disc, so it stands a little apart from them
        String sherd = "minecraft:%s_pottery_sherd";
        return new Stall("keepsakes", 29, List.of(
                new Row("trims", 0, trims),
                new Row("sherds", 44, named(sherd, 16,
                        "angler archer arms_up blade brewer burn danger explorer flow friend guster heart heartbreak howl miner")),
                new Row("", 84, named(sherd, 16, "mourner plenty prize scrape sheaf shelter skull snort")),
                new Row("treasures", 134, List.copyOf(treasures))));
    }

    private static Stall supplies() {
        return new Stall("supplies", 40, List.of(
                new Row("finds", 0, listed("deepslate:16:32 heavy_core:1:64 sponge:1:16 diamond_nautilus_armor:1:64 breeze_rod:1:32 "
                        + "echo_shard:1:32 amethyst_shard:4:16 crimson_nylium:1:16 warped_nylium:1:16")),
                new Row("saplings", 62, listed("oak_sapling:1:8 spruce_sapling:1:8 birch_sapling:1:8 jungle_sapling:1:8 "
                        + "acacia_sapling:1:8 dark_oak_sapling:1:8 cherry_sapling:1:8 mangrove_propagule:1:8")),
                new Row("blocks", 124, listed("dirt:64:16 gravel:64:16 sand:64:24 clay:64:32 soul_sand:64:32 soul_soil:64:48"))));
    }

    /** One of each name at one price, in columns from the first. */
    private static List<Ware> named(String item, int price, String names) {
        List<Ware> wares = new ArrayList<>();
        for (String name : names.split(" ")) wares.add(new Ware(String.format(item, name), 1, price, wares.size()));
        return wares;
    }

    /** Vanilla things, each written as name:count:price, in columns from the first. */
    private static List<Ware> listed(String written) {
        List<Ware> wares = new ArrayList<>();
        for (String word : written.split(" ")) {
            String[] parts = word.split(":");
            wares.add(new Ware("minecraft:" + parts[0], Integer.parseInt(parts[1]), Integer.parseInt(parts[2]), wares.size()));
        }
        return List.copyOf(wares);
    }

    private Shop() {}
}
