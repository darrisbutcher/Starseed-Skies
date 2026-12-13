import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

/**
 * Draws proposed art into docs/previews, for approval. Nothing here is part of the mod yet.
 * Run: java tools/GenPreviews.java &lt;minecraft-client.jar&gt; &lt;nexium.jar&gt;
 */
public class GenPreviews {
    static final File OUT = new File("docs/previews");
    static final Map<String, BufferedImage> ART = new LinkedHashMap<>();
    static ZipFile minecraft, nexium;
    static BufferedImage font;

    static final Color TEAL = new Color(0x2FD6CF), PEACH = new Color(0xFFB38A), MAGENTA = new Color(0xC94FB0),
            INK = new Color(0x140D2E), WHITE = new Color(0xF4EFFF), GREY = new Color(0x8A84A8);

    public static void main(String[] args) throws IOException {
        minecraft = new ZipFile(args[0]);
        nexium = new ZipFile(args[1]);
        font = read(minecraft, "assets/minecraft/textures/font/ascii.png");
        new File(OUT, "textures").mkdirs();
        textures();
        sheet();
        starChart();
    }

    // ---------------------------------------------------------------- textures

    static void textures() throws IOException {
        art("starseed", "0123456", new int[] {0xFFFFFF, 0xFFE9A8, 0xFFB38A, 0x2FD6CF, 0x17877F, 0x6B4E8E, 0x45305F},
                "................", ".......1........", ".......0........", "......101.......", "...1110001112...", ".....12021......",
                "......121.......", ".....1.5.2......", "....2..5........", ".......5..33....", "...33..5.334....", "...433.5334.....",
                "....433554......", "......455.......", ".......65.......", "......6556......");
        art("stonebloom_seed", "012345", new int[] {0xEAF2FF, 0xB7C4D9, 0x7E8AA8, 0x2FD6CF, 0x17877F, 0x45405F},
                "................", "................", ".......01.......", "......0112......", ".....001122.....", ".....011122.....",
                "......1122......", ".......52.......", ".......5........", "..33...5........", "..433..5..33....", "...4335..334....",
                "....435.334.....", "......5554......", ".......5........", "......555.......");
        art("starwood_log", null, null);
        art("starwood_log_top", null, null);
        art("starwood_leaves", null, null);
        art("stonebloom_leaves", null, null);
        art("stardust", "012", new int[] {0xFFFFFF, 0x9AF5EF, 0x2FD6CF},
                "................", "................", "...........0....", "..........010...", "...0.......0....", "................",
                ".......0........", "......010.......", "..0....0....1...", ".........1......", "....1..11201....", "...121112221....",
                "..12221222221...", ".122222222222...", "................", "................");
        art("pebble", "0123", new int[] {0xC9CFDD, 0x9AA1B5, 0x6E7489, 0x454A5C},
                "................", "................", "................", "................", ".......0011.....", "......001112....",
                "......011122....", ".......1223.....", "...001..33......", "..001112........", "..011122..0011..", "...12223.001112.",
                "....333..011122.", "..........12233.", "...........33...", "................");
        art("string_mesh", "01", new int[] {0xF1EEF8, 0xA9A3C0},
                "................", ".00000000000000.", ".01..01..01..10.", ".0.1.0.1.0.1.10.", ".0..10..10..100.", ".0..01..01..010.",
                ".00000000000000.", ".01..01..01..10.", ".0.1.0.1.0.1.10.", ".0..10..10..100.", ".0..01..01..010.", ".00000000000000.",
                ".01..01..01..10.", ".0.1.0.1.0.1.10.", ".00000000000000.", "................");
        int[] wood = {0xC89A5E, 0x9B6F3C, 0x62431F}, stone = {0xC9CFDD, 0x8C93A8, 0x50566B}, handle = {0x8A6236, 0x54391A};
        for (var tier : Map.of("wooden", wood, "stone", stone).entrySet()) {
            int[] h = tier.getValue();
            int[] palette = {h[0], h[1], h[2], handle[0], handle[1]};
            art(tier.getKey() + "_crook", "01234", palette,
                    "................", ".........0000...", "........011110..", ".......01....10.", ".......34.....1.", "......34.....12.",
                    "......34.....2..", ".....34.........", ".....34.........", "....34..........", "....34..........", "...34...........",
                    "...34...........", "..34............", "..34............", "..4.............");
            art(tier.getKey() + "_hammer", "01234", palette,
                    "................", "........00......", ".......0110.....", "......011110....", ".....01111110...", "......21111110..",
                    ".......2111111..", "........324111..", ".......34..211..", "......34....2...", ".....34.........", "....34..........",
                    "...34...........", "..34............", ".34.............", ".4..............");
        }
    }

    static void art(String name, String keys, int[] palette, String... rows) throws IOException {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        if (keys == null) procedural(name, img);
        else {
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    int k = keys.indexOf(rows[y].charAt(x));
                    if (k >= 0) img.setRGB(x, y, 0xFF000000 | palette[k]);
                }
            }
        }
        ART.put(name, img);
        ImageIO.write(img, "png", new File(OUT, "textures/" + name + ".png"));
    }

    static void procedural(String name, BufferedImage img) {
        Random r = new Random(name.hashCode());
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int c;
                if (name.equals("starwood_log")) {
                    int[] bark = {0x2A2050, 0x342862, 0x403274, 0x1F173E};
                    c = bark[(x % 4 == 0) ? 3 : r.nextInt(3)];
                    if (r.nextInt(28) == 0) c = 0x2FD6CF;
                } else if (name.equals("starwood_log_top")) {
                    int ring = (int) Math.max(Math.abs(x - 7.5), Math.abs(y - 7.5));
                    c = ring >= 7 ? 0x2A2050 : ring % 2 == 0 ? 0xE6A88C : 0xB9796F;
                    if (ring == 0) c = 0xFFE9A8;
                } else {
                    boolean bloom = name.equals("stonebloom_leaves");
                    int[] leaf = bloom ? new int[] {0x2C6B73, 0x3B8A8C, 0x24545F, 0x4DA39E} : new int[] {0x8E3A8C, 0xB84FA3, 0x6B2A72, 0xE06FB4};
                    if (r.nextInt(9) == 0) continue; // holes
                    c = leaf[r.nextInt(leaf.length)];
                    if (r.nextInt(22) == 0) c = bloom ? 0xC9CFDD : 0xFFF3D0;
                }
                img.setRGB(x, y, 0xFF000000 | c);
            }
        }
        if (name.equals("stonebloom_leaves")) {
            for (int[] p : new int[][] {{3, 4}, {10, 3}, {6, 10}, {12, 11}}) {
                img.setRGB(p[0], p[1], 0xFFC9CFDD);
                img.setRGB(p[0] + 1, p[1], 0xFF9AA1B5);
                img.setRGB(p[0], p[1] + 1, 0xFF9AA1B5);
                img.setRGB(p[0] + 1, p[1] + 1, 0xFF6E7489);
            }
        }
    }

    static void sheet() throws IOException {
        int cols = 5, cellW = 150, cellH = 150;
        int rows = (ART.size() + cols - 1) / cols;
        BufferedImage img = new BufferedImage(cols * cellW, rows * cellH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0x3A3550));
        g.fillRect(0, 0, img.getWidth(), img.getHeight());
        int i = 0;
        for (var entry : ART.entrySet()) {
            int x = i % cols * cellW, y = i / cols * cellH;
            g.drawImage(entry.getValue(), x + 27, y + 14, 96, 96, null);
            String label = entry.getKey().replace('_', ' ');
            BufferedImage text = new BufferedImage(cellW / 1, 10, BufferedImage.TYPE_INT_ARGB);
            Graphics2D tg = text.createGraphics();
            int width = textWidth(label);
            draw(tg, label, 0, 0, WHITE);
            tg.dispose();
            double scale = Math.min(2.0, (cellW - 8.0) / width);
            g.drawImage(text, x + (int) ((cellW - width * scale) / 2), y + 118, (int) (text.getWidth() * scale), (int) (10 * scale), null);
            i++;
        }
        g.dispose();
        ImageIO.write(img, "png", new File(OUT, "textures.png"));
    }

    // ---------------------------------------------------------------- star chart screen

    record Quest(String id, double x, double y, boolean big, String parents, String icon, String state) {}

    static final int[] SIZES = {16, 32, 64};
    /** A star node fills a box of this many GUI pixels, whatever size its texture is. */
    static final int NODE = 32;

    /** The chart at GUI scale 2 (1280 by 720), once for each size of the star and sky art. */
    static void starChart() throws IOException {
        List<Quest> quests = new ArrayList<>();
        for (String line : """
                start 0 0 big - ss:block/star_sapling done
                chest 1 0 . start mc:item/bread done
                plant 2 0 . chest ss:block/star_sapling done
                logs 3 0 . plant cube:ss:block/star_log_top,ss:block/star_log done
                planks 4 0 . logs cube:mc:block/oak_planks done
                crook 5 0 big planks ss:item/wooden_crook done
                seeds 5 -1.6 . crook cube:ss:block/star_leaves done
                string 6 -1.6 . crook mc:item/string done
                stardust 6 0 . crook ss:item/stardust done
                stonebloom 7 0 . stardust ss:block/stone_sapling avail
                pebbles 8 0 . stonebloom ss:item/pebble locked
                cobble 9 0 big pebbles cube:mc:block/cobblestone locked
                furnace 9 -1.6 . cobble cube:mc:block/furnace_top,mc:block/furnace_front,mc:block/furnace_side locked
                stonecrook 10 -1.6 . cobble ss:item/stone_crook locked
                hammer 9 1.5 . cobble ss:item/wooden_hammer locked
                stonehammer 10 1.5 . cobble ss:item/stone_hammer locked
                gravel 8 1.5 . hammer cube:mc:block/gravel locked
                sieve 7 1.5 big gravel sieve locked
                mesh 7 3 . sieve ss:item/string_mesh locked
                flint 6 1.5 . sieve mc:item/flint locked
                iron 6 3 . sieve mc:item/iron_nugget locked
                copper 5 1.5 . sieve mc:item/copper_nugget locked
                magnet 5 3 . iron nx:item/magnet locked
                connector 4 3 . copper mc:item/redstone locked
                bench 3 1.5 . planks cube:mc:block/crafting_table_top,mc:block/crafting_table_front,mc:block/crafting_table_side avail
                drawer 3 3 . bench cube:mc:block/barrel_top,mc:block/barrel_side avail
                gate 1.4 3 big drawer mc:item/nether_star locked""".split("\n")) {
            String[] p = line.strip().split(" +");
            quests.add(new Quest(p[0], Double.parseDouble(p[1]), Double.parseDouble(p[2]), p[3].equals("big"), p[4], p[5], p[6]));
        }
        Map<String, int[]> at = new LinkedHashMap<>();
        Map<String, Quest> byId = new LinkedHashMap<>();
        for (Quest q : quests) {
            at.put(q.id(), new int[] {168 + (int) Math.round(q.x() * 44), 120 + (int) Math.round(q.y() * 36)});
            byId.put(q.id(), q);
        }
        for (int size : SIZES) chart(size, quests, byId, at);
        nodeSheet();
        modArt();    }

    /** The approved size (32), saved as the files the mod's screen draws. */
    static void modArt() throws IOException {
        File gui = new File(OUT, "gui");
        gui.mkdirs();
        ImageIO.write(chartSky(32), "png", new File(gui, "sky.png"));
        for (boolean big : new boolean[] {false, true}) {
            for (String[] state : new String[][] {{"done", "lit"}, {"avail", "open"}, {"locked", "locked"}}) {
                ImageIO.write(node(32, state[0], big), "png", new File(gui, "node_" + (big ? "big_" : "") + state[1] + ".png"));
            }
        }
    }

    static void chart(int size, List<Quest> quests, Map<String, Quest> byId, Map<String, int[]> at) throws IOException {
        BufferedImage screen = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_ARGB);
        Graphics2D big = screen.createGraphics();
        big.drawImage(chartSky(size), 0, 0, 1280, 720, null);

        // constellation lines, in GUI pixels
        BufferedImage lines = new BufferedImage(640, 360, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = lines.createGraphics();
        for (Quest q : quests) {
            for (String parent : q.parents().split(",")) {
                if (!byId.containsKey(parent)) continue;
                int[] a = at.get(parent), b = at.get(q.id());
                boolean lit = byId.get(parent).state().equals("done") && q.state().equals("done");
                boolean next = byId.get(parent).state().equals("done") && q.state().equals("avail");
                g.setColor(lit ? TEAL : next ? PEACH : new Color(138, 132, 168, 120));
                g.setStroke(next ? new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] {3, 3}, 0)
                        : new BasicStroke(lit ? 2 : 1));
                g.drawLine(a[0], a[1], b[0], b[1]);
            }
        }
        g.dispose();
        big.drawImage(lines, 0, 0, 1280, 720, null);

        for (Quest q : quests) {
            int[] p = at.get(q.id());
            big.drawImage(node(size, q.state(), q.big()), p[0] * 2 - NODE, p[1] * 2 - NODE, NODE * 2, NODE * 2, null);
            BufferedImage icon = icon(q.icon());
            big.drawImage(q.state().equals("locked") ? dim(icon) : icon, p[0] * 2 - 16, p[1] * 2 - 16, 32, 32, null);
        }

        // panels and words, in GUI pixels
        BufferedImage over = new BufferedImage(640, 360, BufferedImage.TYPE_INT_ARGB);
        g = over.createGraphics();
        int[] hover = at.get("stonebloom");
        g.setColor(WHITE);
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                g.fillRect(hover[0] + (sx < 0 ? -17 : 11), hover[1] + (sy < 0 ? -17 : 16), 6, 1);
                g.fillRect(hover[0] + (sx < 0 ? -17 : 16), hover[1] + (sy < 0 ? -17 : 11), 1, 6);
            }
        }
        panel(g, 4, 4, 132, 352);
        draw(g, "STAR CHART", 14, 12, PEACH);
        String[][] rows = {{"Story", null}, {"I. Driftwood", "9/27"}, {"II. Ember", "locked"}, {"III. Current", "locked"}, {"IV. Void", "locked"},
                {"V. Supernova", "locked"}, {"Growth", null}, {"Star Trees", "2/8"}, {"Production", null}, {"Sieving", "0/12"},
                {"Storage & Power", null}, {"Nexium", "0/9"}, {"Challenges", null}, {"Trophies", "0/10"}};
        int y = 30;
        for (String[] row : rows) {
            if (row[1] == null) {
                y += 4;
                draw(g, row[0], 12, y, TEAL);
            } else {
                if (row[0].equals("I. Driftwood")) {
                    g.setColor(new Color(47, 214, 207, 60));
                    g.fillRect(9, y - 3, 122, 14);
                }
                draw(g, row[0], 18, y, row[1].equals("locked") ? GREY : WHITE);
                if (!row[1].equals("locked")) draw(g, row[1], 128 - textWidth(row[1]), y, GREY);
            }
            y += 16;
        }
        draw(g, "I. Driftwood", 150, 12, WHITE);
        draw(g, "9 of 27 stars lit", 150, 24, GREY);
        g.setColor(new Color(0x2A2350));
        g.fillRect(470, 16, 156, 6);
        g.setColor(TEAL);
        g.fillRect(470, 16, 156 * 9 / 27, 6);
        panel(g, 142, 262, 494, 94);
        draw(g, "A Stone That Grows", 190, 272, PEACH);
        draw(g, "Press four stardust into a Starseed. What comes up blooms", 190, 286, WHITE);
        draw(g, "with pebbles, and four pebbles make cobblestone.", 190, 298, WHITE);
        draw(g, "Needs", 190, 318, GREY);
        draw(g, "x1", 246, 318, WHITE);
        draw(g, "Reward", 290, 318, GREY);
        draw(g, "x8", 352, 318, WHITE);
        draw(g, "Right-click a star to pin it", 190, 340, GREY);
        g.dispose();
        big.drawImage(over, 0, 0, 1280, 720, null);
        big.drawImage(icon("ss:block/stone_sapling"), 300, 544, 64, 64, null);
        big.drawImage(icon("ss:block/stone_sapling"), 452, 627, 32, 32, null);
        big.drawImage(icon("mc:item/bone_meal"), 664, 627, 32, 32, null);
        big.dispose();
        ImageIO.write(screen, "png", new File(OUT, "star-chart-" + size + ".png"));
    }

    /** The same nebula at each size; only how fine its pixels are changes. */
    static BufferedImage chartSky(int size) {
        double f = size / 32.0;
        int w = (int) (640 * f), h = (int) (360 * f);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0x0E0824));
        g.fillRect(0, 0, w, h);
        Random r = new Random(7);
        Color[] clouds = {new Color(0x7A2A8C), new Color(0xD9557F), new Color(0x2C2A8C), new Color(0x1D6F86)};
        for (int i = 0; i < 46; i++) {
            Color c = clouds[r.nextInt(clouds.length)];
            double t = r.nextDouble();
            double y = (1 - t) * 252 + r.nextInt(180) - 36;
            glow(g, (int) (t * 640 * f), (int) (y * f), (int) ((40 + r.nextInt(80)) * f), c, 45);
        }
        for (int i = 0; i < 420; i++) {
            int alpha = 60 + r.nextInt(190);
            g.setColor(new Color(235, 230, 255, alpha));
            int dot = r.nextInt(14) == 0 ? 2 : 1;
            g.fillRect((int) (r.nextInt(640) * f), (int) (r.nextInt(360) * f), dot, dot);
        }
        g.setColor(new Color(20, 13, 46, 150));
        g.fillRect(0, 0, w, h);
        g.dispose();
        return img;
    }

    /** A star node: lit (done), open (avail) or locked, and larger with eight rays for a milestone. */
    static BufferedImage node(int size, String state, boolean big) {
        boolean done = state.equals("done"), avail = state.equals("avail");
        int rim = done ? 0x2FD6CF : avail ? 0xFFB38A : 0x6B6496;
        int light = done ? 0xB4FBF4 : avail ? 0xFFE4CF : 0x9B95BC;
        int shade = done ? 0x147C7A : avail ? 0xB86A38 : 0x443E6A;
        int middle = done ? 0x1F5670 : avail ? 0x33203F : 0x1C1438;
        int edge = done ? 0x123450 : avail ? 0x1C1130 : 0x110B26;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        double k = (double) NODE / size, radius = big ? 13 : 10.8;
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                double x = (px + 0.5) * k - 16, y = (py + 0.5) * k - 16, d = Math.hypot(x, y);
                double lit = d == 0 ? 0 : -(x + y) / (d * Math.sqrt(2)); // 1 towards the top left
                boolean ray = (done || big) && ray(x, y, radius, big ? 16 : radius + 2.6, big ? 0.85 : 0.45, size);
                if (big && !ray) ray = ray((x + y) / Math.sqrt(2), (x - y) / Math.sqrt(2), radius, 16.4, 0.6, size);
                int argb = 0;
                if (d <= radius) {
                    if (d > radius - 2) {
                        int c = lit > 0.45 ? light : lit < -0.45 ? shade : rim;
                        if (size == 64 && d > radius - 0.5) c = shade;
                        argb = 0xFF000000 | c;
                    } else {
                        argb = 0xFF000000 | blend(middle, edge, Math.pow(d / radius, 2));
                        if (size == 64 && Math.abs(d - (radius - 3.25)) < 0.3) argb = 0xFF000000 | blend(middle, rim, done || avail ? 0.45 : 0.3);
                        if (size == 64 && done && d > radius - 3.6 && lit > 0.82 && d < radius - 2.6) argb = 0xFF000000 | light;
                    }
                } else if (ray) {
                    argb = 0xFF000000 | (d < radius + 1.5 ? light : rim);
                } else if ((done || avail) && d < radius + 3.5) {
                    double fall = 1 - (d - radius) / 3.5;
                    argb = (int) ((done ? 140 : 110) * fall) << 24 | rim;
                }
                img.setRGB(px, py, argb);
            }
        }
        return img;
    }

    /** A spike along either axis, from the rim out to {@code reach}. */
    static boolean ray(double x, double y, double radius, double reach, double width, int size) {
        double along = Math.max(Math.abs(x), Math.abs(y)), across = Math.min(Math.abs(x), Math.abs(y));
        return along > radius - 1 && along < reach && across < (reach - along) * width + (size == 16 ? 0.6 : 0.2);
    }

    static int blend(int a, int b, double t) {
        t = Math.max(0, Math.min(1, t));
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            out |= (int) ((a >> shift & 255) * (1 - t) + (b >> shift & 255) * t) << shift;
        }
        return out;
    }

    static void nodeSheet() throws IOException {
        String[] heads = {"lit", "open", "locked", "milestone", "locked milestone"};
        String[] states = {"done", "avail", "locked", "done", "locked"};
        String[] icons = {"ss:item/wooden_crook", "ss:block/stone_sapling", "ss:item/pebble", "ss:block/star_sapling", "sieve"};
        int left = 130, top = 40, cell = 230, cellH = 300;
        BufferedImage img = new BufferedImage(left + cell * heads.length, top + cellH * 3, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0x1C1440));
        g.fillRect(0, 0, img.getWidth(), img.getHeight());
        for (int col = 0; col < heads.length; col++) {
            heading(g, heads[col], left + col * cell + (cell - textWidth(heads[col]) * 2) / 2, 12);
        }
        for (int row = 0; row < SIZES.length; row++) {
            int y = top + row * cellH;
            g.setColor(new Color(0x4A4368));
            g.fillRect(8, y, img.getWidth() - 16, 2);
            heading(g, SIZES[row] + " x " + SIZES[row], 14, y + 90);
            heading(g, "in game:", 14, y + 240);
            for (int col = 0; col < heads.length; col++) {
                BufferedImage art = node(SIZES[row], states[col], col >= 3);
                int x = left + col * cell;
                g.drawImage(art, x + (cell - 192) / 2, y + 10, 192, 192, null);
                g.drawImage(art, x + (cell - 64) / 2, y + 218, 64, 64, null);
                BufferedImage icon = icon(icons[col]);
                g.drawImage(states[col].equals("locked") ? dim(icon) : icon, x + (cell - 32) / 2, y + 234, 32, 32, null);
            }
        }
        g.dispose();
        ImageIO.write(img, "png", new File(OUT, "star-nodes.png"));
    }

    static void heading(Graphics2D g, String text, int x, int y) {
        Graphics2D scaled = (Graphics2D) g.create();
        scaled.translate(x, y);
        scaled.scale(2, 2);
        draw(scaled, text, 0, 0, WHITE);
        scaled.dispose();
    }

    static BufferedImage modTexture(String path) throws IOException {
        return ImageIO.read(new File("src/main/resources/assets/starseed_skies/textures/" + path + ".png"));
    }

    /** A block as it shows in a slot: from above and turned, 32 pixels square. */
    static BufferedImage block(BufferedImage top, BufferedImage south, BufferedImage east, double[][] boxes) {
        double pitch = Math.toRadians(30), flat = Math.cos(pitch) / Math.sqrt(2), s = Math.sqrt(0.5), scale = 1.25;
        double[] forward = {-flat, -Math.sin(pitch), -flat};
        double[] right = {s, 0, -s};
        double[] up = {-s * Math.sin(pitch), Math.cos(pitch), -s * Math.sin(pitch)};
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int j = 0; j < 32; j++) {
            for (int i = 0; i < 32; i++) {
                double dx = (i + 0.5 - 16) / scale, dy = (16 - j - 0.5) / scale;
                double[] o = new double[3];
                for (int a = 0; a < 3; a++) o[a] = 8 + right[a] * dx + up[a] * dy - forward[a] * 60;
                double best = 1e9;
                for (double[] box : boxes) {
                    double enter = -1e9, exit = 1e9;
                    int face = 0;
                    for (int a = 0; a < 3; a++) {
                        double near = (box[a + 3] - o[a]) / forward[a], far = (box[a] - o[a]) / forward[a];
                        if (near > enter) {
                            enter = near;
                            face = a;
                        }
                        exit = Math.min(exit, far);
                    }
                    if (enter > exit || enter >= best) continue;
                    double x = o[0] + forward[0] * enter, y = o[1] + forward[1] * enter, z = o[2] + forward[2] * enter;
                    BufferedImage art = face == 1 ? top : face == 2 ? south : east;
                    double u = face == 1 ? x : face == 2 ? x : 16 - z, v = face == 1 ? z : 16 - y;
                    int argb = art.getRGB(Math.max(0, Math.min(art.getWidth() - 1, (int) (u * art.getWidth() / 16))),
                            Math.max(0, Math.min(art.getWidth() - 1, (int) (v * art.getWidth() / 16))));
                    if ((argb >>> 24) == 0) continue;
                    double f = face == 1 ? 1 : face == 2 ? 0.8 : 0.6;
                    best = enter;
                    img.setRGB(i, j, 0xFF000000 | (int) ((argb >> 16 & 255) * f) << 16 | (int) ((argb >> 8 & 255) * f) << 8
                            | (int) ((argb & 255) * f));
                }
            }
        }
        return img;
    }

    // ---------------------------------------------------------------- shared

    static void glow(Graphics2D g, int x, int y, int radius, Color c, int alpha) {
        g.setPaint(new RadialGradientPaint(new Point2D.Float(x, y), radius, new float[] {0, 1},
                new Color[] {new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha), new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)}));
        g.fillOval(x - radius, y - radius, 2 * radius, 2 * radius);
    }

    static void panel(Graphics2D g, int x, int y, int w, int h) {
        g.setColor(new Color(16, 10, 38, 225));
        g.fillRect(x, y, w, h);
        g.setColor(new Color(0x6B5AA8));
        g.drawRect(x, y, w - 1, h - 1);
    }

    static int glyphWidth(char c) {
        if (c == ' ') return 3;
        int width = 0;
        for (int x = 0; x < 8; x++) {
            for (int y = 0; y < 8; y++) {
                if ((font.getRGB(c % 16 * 8 + x, c / 16 * 8 + y) >>> 24) != 0) width = x + 1;
            }
        }
        return width;
    }

    static int textWidth(String text) {
        int w = 0;
        for (char c : text.toCharArray()) w += glyphWidth(c) + 1;
        return w;
    }

    /** Text in Minecraft's own font, with its drop shadow. */
    static void draw(Graphics2D g, String text, int x, int y, Color color) {
        for (int pass = 0; pass < 2; pass++) {
            int cx = x + (pass == 0 ? 1 : 0), cy = y + (pass == 0 ? 1 : 0);
            g.setColor(pass == 0 ? new Color(0, 0, 0, 170) : color);
            for (char c : text.toCharArray()) {
                for (int gx = 0; gx < 8; gx++) {
                    for (int gy = 0; gy < 8; gy++) {
                        if (c != ' ' && (font.getRGB(c % 16 * 8 + gx, c / 16 * 8 + gy) >>> 24) != 0) g.fillRect(cx + gx, cy + gy, 1, 1);
                    }
                }
                cx += glyphWidth(c) + 1;
            }
        }
    }

    static BufferedImage icon(String spec) throws IOException {
        if (spec.equals("sieve")) {
            BufferedImage top = modTexture("block/sieve_frame_top"), side = modTexture("block/sieve_frame_side");
            return block(top, side, side, new double[][] {{0, 0, 0, 2, 10, 2}, {14, 0, 0, 16, 10, 2}, {0, 0, 14, 2, 10, 16},
                    {14, 0, 14, 16, 10, 16}, {0, 10, 0, 16, 12, 2}, {0, 10, 14, 16, 12, 16}, {0, 10, 2, 2, 12, 14}, {14, 10, 2, 16, 12, 14}});
        }
        if (spec.startsWith("cube:")) {
            String[] faces = spec.substring(5).split(",");
            BufferedImage top = icon(faces[0]), south = icon(faces[Math.min(1, faces.length - 1)]), east = icon(faces[faces.length - 1]);
            return block(top, south, east, new double[][] {{0, 0, 0, 16, 16, 16}});
        }
        String kind = spec.substring(0, spec.indexOf(':')), name = spec.substring(spec.indexOf(':') + 1);
        if (kind.equals("ss")) return modTexture(name);
        BufferedImage img = kind.equals("mc") ? read(minecraft, "assets/minecraft/textures/" + name + ".png")
                : read(nexium, "assets/nexium/textures/" + name + ".png");
        return img.getSubimage(0, 0, img.getWidth(), img.getWidth()); // first frame of an animated texture
    }
    static BufferedImage dim(BufferedImage in) {
        BufferedImage out = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < in.getHeight(); y++) {
            for (int x = 0; x < in.getWidth(); x++) {
                int argb = in.getRGB(x, y);
                int grey = (((argb >> 16) & 255) + ((argb >> 8) & 255) + (argb & 255)) / 7;
                out.setRGB(x, y, (argb & 0xFF000000) | grey << 16 | grey << 8 | Math.min(255, grey + 24));
            }
        }
        return out;
    }

    static BufferedImage read(ZipFile zip, String path) throws IOException {
        var entry = zip.getEntry(path);
        if (entry == null) throw new IOException("missing " + path);
        try (InputStream in = zip.getInputStream(entry)) {
            return ImageIO.read(in);
        }
    }

    /** Twice the size with hard pixel edges, as the game would show it at GUI scale 2. */
    static void save(BufferedImage img, String name) throws IOException {
        BufferedImage big = new BufferedImage(img.getWidth() * 2, img.getHeight() * 2, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = big.createGraphics();
        g.drawImage(img, 0, 0, big.getWidth(), big.getHeight(), null);
        g.dispose();
        ImageIO.write(big, "png", new File(OUT, name));
    }
}
