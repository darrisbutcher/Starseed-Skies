import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

/**
 * Sketches of the stardust shop, drawn into docs/previews/shop: a page of the star chart with two tabs, at GUI scale 2. Nothing
 * here is part of the mod yet, and there is no art of our own.
 * Run: java tools/GenShopPreviews.java &lt;minecraft-client.jar&gt; &lt;nexium.jar&gt;
 */
public class GenShopPreviews {
    static final File OUT = new File("docs/previews/shop");
    /** The stardust the sketched player carries. */
    static final int HAS = 40;
    static final Color SHORT = new Color(0xE58A74), SLOT = new Color(36, 28, 74, 215), EDGE = new Color(0x6E60A8);
    static final String[] TABS = {"Keepsakes", "Supplies"};

    /** One thing on sale: its name, picture, how many a purchase gives and its price in stardust. */
    record Ware(String name, String icon, int count, int price) {}

    /** A row of wares under one name, its slots' tops at y. */
    record Row(String name, int y, List<Ware> wares) {}

    static List<Ware> wares(String names, String icon, int price) {
        List<Ware> wares = new ArrayList<>();
        for (String name : names.split(" ")) wares.add(new Ware(name, icon.replace("*", name), 1, price));
        return wares;
    }

    static Ware block(String name, String top, String side, int count, int price) {
        return new Ware(name, "cube:mc:block/" + top + ",mc:block/" + side, count, price);
    }

    static Ware thing(String name, String item, int count, int price) {
        return new Ware(name, "mc:item/" + item, count, price);
    }

    public static void main(String[] args) throws IOException {
        GenVoidPreviews.minecraft = new ZipFile(args[0]);
        GenVoidPreviews.nexium = new ZipFile(args[1]);
        GenPreviews.minecraft = GenEmberPreviews.minecraft = GenVoidPreviews.minecraft;
        GenPreviews.nexium = GenEmberPreviews.nexium = GenVoidPreviews.nexium;
        GenPreviews.font = GenPreviews.read(GenVoidPreviews.minecraft, "assets/minecraft/textures/font/ascii.png");
        OUT.mkdirs();
        keepsakes();
        supplies();
    }

    /** What no structure of a sky world can give. */
    static void keepsakes() throws IOException {
        List<Ware> trims = wares("sentry dune coast wild ward vex eye tide wayfinder raiser shaper host silence flow bolt",
                "mc:item/*_armor_trim_smithing_template", 64);
        List<Ware> sherds = wares("angler archer arms_up blade brewer burn danger explorer flow friend guster heart heartbreak "
                + "howl miner mourner plenty prize scrape sheaf shelter skull snort", "mc:item/*_pottery_sherd", 16);
        List<Ware> discs = wares("otherside 5 relic creator creator_music_box precipice bounce", "mc:item/music_disc_*", 48);
        discs.add(thing("Heart of the Sea", "heart_of_the_sea", 1, 64));
        List<Row> rows = List.of(
                new Row("Trims", 46, trims),
                new Row("Sherds", 90, sherds.subList(0, 15)),
                new Row("", 130, sherds.subList(15, sherds.size())),
                new Row("Treasures", 180, discs.subList(0, 7)));
        Page page = new Page("Keepsakes");
        for (Row row : rows) page.row(row, 200, 29);
        // The heart of the sea is no disc, so it stands a little apart from them
        page.row(new Row("", 180, discs.subList(7, 8)), 200 + 8 * 29, 29);
        page.hover(200, 46, trims.getFirst(), "Sentry Armor Trim",
                "From pillager outposts, which a sky world has none of. Seven diamonds copy it.");
        page.save("stardust-shop-keepsakes.png");
    }

    /** Shortcuts past the slow parts. */
    static void supplies() throws IOException {
        List<Ware> finds = List.of(
                block("Deepslate", "deepslate_top", "deepslate", 16, 32),
                block("Heavy Core", "heavy_core", "heavy_core", 1, 64),
                block("Sponge", "sponge", "sponge", 1, 16),
                thing("Diamond Nautilus Armor", "diamond_nautilus_armor", 1, 64),
                thing("Breeze Rod", "breeze_rod", 1, 32),
                thing("Echo Shard", "echo_shard", 1, 32),
                thing("Amethyst Shard", "amethyst_shard", 4, 16),
                block("Crimson Nylium", "crimson_nylium", "crimson_nylium_side", 1, 16),
                block("Warped Nylium", "warped_nylium", "warped_nylium_side", 1, 16));
        List<Ware> saplings = new ArrayList<>(wares("oak spruce birch jungle acacia dark_oak cherry", "mc:block/*_sapling", 8));
        saplings.add(thing("Mangrove Propagule", "mangrove_propagule", 1, 8));
        List<Ware> blocks = List.of(
                block("Dirt", "dirt", "dirt", 64, 16),
                block("Gravel", "gravel", "gravel", 64, 16),
                block("Sand", "sand", "sand", 64, 24),
                block("Clay", "clay", "clay", 64, 32),
                block("Soul Sand", "soul_sand", "soul_sand", 64, 32),
                block("Soul Soil", "soul_soil", "soul_soil", 64, 48));
        Page page = new Page("Supplies");
        page.row(new Row("Sieve finds", 56, finds), 220, 40);
        page.row(new Row("Saplings", 118, saplings), 220, 40);
        page.row(new Row("Blocks", 180, blocks), 220, 40);
        page.hover(220 + 5 * 40, 56, finds.get(5), "Echo Shard", "Rare in soul soil. Buy one when the sieve is being stubborn.");
        page.save("stardust-shop-supplies.png");
    }

    /** One tab of the shop, over the chart's sky. */
    static class Page extends GenSievingPreviews.Screen {
        final String open;
        final BufferedImage dust;

        Page(String open) throws IOException {
            super();
            this.open = open;
            dust = GenPreviews.icon("ss:item/stardust");
        }

        /** Stardust at half size and a number after it. */
        void price(int x, int y, String words, Color colour) {
            big.drawImage(dust, x * 2, y * 2 - 2, 16, 16, null);
            text(words, x + 9, y, colour);
        }

        void row(Row row, int left, int step) throws IOException {
            if (!row.name().isEmpty()) text(row.name(), 143, row.y() + 7, GenPreviews.TEAL);
            for (int i = 0; i < row.wares().size(); i++) {
                Ware ware = row.wares().get(i);
                int x = left + i * step, y = row.y();
                big.setColor(EDGE);
                big.fillRect(x * 2, y * 2, 44, 44);
                big.setColor(SLOT);
                big.fillRect(x * 2 + 2, y * 2 + 2, 40, 40);
                big.drawImage(GenPreviews.icon(ware.icon()), x * 2 + 6, y * 2 + 6, 32, 32, null);
                if (ware.count() > 1) {
                    String count = String.valueOf(ware.count());
                    text(count, x + 21 - GenPreviews.textWidth(count), y + 13, GenPreviews.WHITE);
                }
                String cost = String.valueOf(ware.price());
                price(x + (22 - 9 - GenPreviews.textWidth(cost)) / 2, y + 25, cost, ware.price() <= HAS ? GenPreviews.WHITE : SHORT);
            }
        }

        /** The pointer on a ware, and the panel that tells about it. */
        void hover(int x, int y, Ware ware, String title, String words) throws IOException {
            brackets(x + 11, y + 11);
            panel(title, words, GenPreviews.icon(ware.icon()));
            text("Price", 190, 316, GenPreviews.GREY);
            item(dust, 222, 312);
            text("x" + ware.price(), 242, 316, GenPreviews.WHITE);
            text("You have " + HAS, 190, 338, GenPreviews.GREY);
            boolean can = ware.price() <= HAS;
            String status = can ? "Click to buy" : (ware.price() - HAS) + " stardust short";
            text(status, 626 - GenPreviews.textWidth(status), 338, can ? GenPreviews.GREY : SHORT);
        }

        @Override
        void save(String name) throws IOException {
            GenPreviews.panel(g, 4, 4, 132, 352);
            text("STAR CHART", 14, 12, GenPreviews.PEACH);
            String[][] list = {{"Story", null}, {"I. Driftwood", "27/27"}, {"II. Ember", "25/25"}, {"III. Current", "14/27"},
                    {"IV. Void", "0/29"}, {"V. Supernova", ""}, {"Growth", null}, {"Star Trees", "9/29"}, {"Production", null},
                    {"Sieving", "21/37"}, {"Deep Sieving", "3/26"}, {"Storage & Power", null}, {"Nexium", "33/152"},
                    {"Challenges", null}, {"Trophies", "2/15"}, {"Trade", null}, {"Shop", ""}};
            int y = 30;
            for (String[] line : list) {
                if (line[1] == null) {
                    y += 4;
                    text(line[0], 12, y, GenPreviews.TEAL);
                } else {
                    if (line[0].equals("Shop")) {
                        g.setColor(new Color(47, 214, 207, 60));
                        g.fillRect(9, y - 3, 122, 14);
                    }
                    boolean locked = line[0].equals("IV. Void") || line[0].equals("V. Supernova");
                    text(line[0], 18, y, locked ? GenPreviews.GREY : GenPreviews.WHITE);
                    if (!line[1].isEmpty()) text(line[1], 128 - GenPreviews.textWidth(line[1]), y, GenPreviews.GREY);
                }
                y += 16;
            }
            String purse = "You have " + HAS + " stardust";
            text("Stardust Shop", 150, 12, GenPreviews.WHITE);
            text(purse, 150, 24, GenPreviews.GREY);
            int x = 150 + GenPreviews.textWidth(purse) + 24;
            for (String tab : TABS) {
                int wide = GenPreviews.textWidth(tab);
                if (tab.equals(open)) {
                    g.setColor(new Color(47, 214, 207, 60));
                    g.fillRect(x - 6, 13, wide + 12, 15);
                    g.setColor(GenPreviews.TEAL);
                    g.fillRect(x - 6, 28, wide + 12, 1);
                }
                text(tab, x, 17, tab.equals(open) ? GenPreviews.WHITE : GenPreviews.GREY);
                x += wide + 20;
            }
            g.dispose();
            big.drawImage(over, 0, 0, 1280, 720, null);
            for (Object[] item : items) {
                int size = item.length > 3 ? (int) item[3] : 16;
                big.drawImage((BufferedImage) item[0], (int) item[1] * 2, (int) item[2] * 2, size * 2, size * 2, null);
            }
            big.dispose();
            ImageIO.write(screen, "png", new File(OUT, name));
        }
    }
}
