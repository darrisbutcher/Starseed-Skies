import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

/**
 * Art and star map for chapter II (Ember), drawn into docs/previews/ember. The approved 16 by 16 art is also written into the mod.
 * The 16 by 16 versions are drawn by hand here; 32 and 64 use GenHiResPreviews' shapes, on its 64 by 64 grid.
 * Run: java tools/GenEmberPreviews.java &lt;minecraft-client.jar&gt; &lt;nexium.jar&gt;
 */
public class GenEmberPreviews {
    static final File OUT = new File("docs/previews/ember");
    static final int[] SIZES = {16, 32, 64};

    // Each palette runs from its outline colour to its highlight, as in GenHiResPreviews
    static final int[] IRON = {0x23262F, 0x5D6472, 0x8A92A0, 0xB4BCC8, 0xD8DEE6, 0xFFFFFF};
    static final int[] COPPER = {0x3A1A12, 0x8A4630, 0xB4633F, 0xD9825A, 0xF0A87C, 0xFFD9B8};
    static final int[] GILT = {0x4A3408, 0x9A6E10, 0xC7961C, 0xE8BC30, 0xFFDD5C, 0xFFF6BE};
    static final int[] IRONLEAF = {0x14202C, 0x2E4256, 0x42596F, 0x58728A, 0x748FA6, 0xA2B9CC};
    static final int[] COPPERLEAF = {0x2A100C, 0x5E2A1E, 0x80402A, 0xA25736, 0xC27248, 0xE09A6C};
    static final int[] GOLDLEAF = {0x2C2404, 0x5C4E0C, 0x7E6C12, 0xA08A1C, 0xC2AA2C, 0xE6D056};
    static final int[] WATER = {0x0A2350, 0x1B4A8C, 0x2B66B8, 0x3F86DA, 0x6AAEF2, 0xC2E4FF};
    static final int[] FIRE = {0x3A0C08, 0x9A2410, 0xD94A12, 0xF77F1E, 0xFFB43A, 0xFFF0A8};
    static final int[] SLATE = {0x141019, 0x2C2636, 0x3D364A, 0x504860, 0x686078, 0x8C839C};
    static final int[] BRONZE = {0x241208, 0x5A3418, 0x7C4C22, 0xA06A30, 0xC28E48, 0xE8BE74};

    static final String[] ITEMS = {"ironbloom_seed", "copperbloom_seed", "goldbloom_seed", "ember_relic"};
    static final String[] BLOCKS = {"ironbloom_leaves", "copperbloom_leaves", "goldbloom_leaves"};
    static final String[] MACHINES = {"dew_barrel_side", "dew_barrel_top", "crucible_side", "crucible_top"};

    static ZipFile minecraft, nexium;

    public static void main(String[] args) throws IOException {
        minecraft = new ZipFile(args[0]);
        nexium = new ZipFile(args[1]);
        GenPreviews.minecraft = minecraft;
        GenPreviews.nexium = nexium;
        GenPreviews.font = GenPreviews.read(minecraft, "assets/minecraft/textures/font/ascii.png");
        GenHiResPreviews.font = GenPreviews.font;
        OUT.mkdirs();
        for (String[] group : new String[][] {ITEMS, BLOCKS, MACHINES}) {
            for (String name : group) {
                for (int size : SIZES) {
                    ImageIO.write(size == 16 ? hand(name) : fine(name, size), "png", new File(OUT, name + "_" + size + ".png"));
                }
            }
        }
        sheet("seeds-and-relic.png", ITEMS, 0);
        sheet("leaves.png", BLOCKS, 1);
        machineSheet();
        chart();
        modArt();
    }

    /** The approved size (16), saved under the names the mod uses. */
    static void modArt() throws IOException {
        String textures = "src/main/resources/assets/starseed_skies/textures/";
        for (String[] one : new String[][] {{"ironbloom_seed", "block/iron_sapling"}, {"copperbloom_seed", "block/copper_sapling"},
                {"goldbloom_seed", "block/gold_sapling"}, {"ironbloom_leaves", "block/iron_leaves"},
                {"copperbloom_leaves", "block/copper_leaves"}, {"goldbloom_leaves", "block/gold_leaves"},
                {"dew_barrel_side", "block/dew_barrel_side"}, {"dew_barrel_top", "block/dew_barrel_top"},
                {"crucible_side", "block/crucible_side"}, {"crucible_top", "block/crucible_top"}, {"ember_relic", "item/ember_relic"}}) {
            ImageIO.write(art(one[0], 16), "png", new File(textures + one[1] + ".png"));
        }
    }

    static BufferedImage art(String name, int size) throws IOException {
        return ImageIO.read(new File(OUT, name + "_" + size + ".png"));
    }

    // ---------------------------------------------------------------- 16 by 16, by hand

    /** The stem and leaves every seed shares, under a crown of its own. Keys 3 and 4 are leaf, 5 is stem. */
    static final String[] STEM_16 = {
            ".......5........", "..33...5........", "..433..5..33....", "...4335..334....", "....435.334.....", "......5554......",
            ".......5........", "......555......."};

    static BufferedImage hand(String name) {
        if (name.endsWith("_seed")) {
            int[] metal = name.startsWith("iron") ? IRON : name.startsWith("copper") ? COPPER : GILT;
            String[] crown = name.startsWith("iron") ? new String[] {
                    "................", ".......01.......", "......0112......", "......0112......", "...01.0112.01...", "...012.11.012...",
                    "....12.52.12....", ".......52......."}
                    : name.startsWith("copper") ? new String[] {
                    "................", "......0001......", "....00111112....", "...0111221122...", "...1122222222...", "....22.52.22....",
                    ".......52.......", ".......52......."}
                    : new String[] {
                    ".......0........", "...0..010..0....", "....0.111.0.....", "..0.11001122.0..", "....11001122....", ".....111222.....",
                    "....2..52..2....", ".......52......."};
            String[] rows = new String[16];
            System.arraycopy(crown, 0, rows, 0, 8);
            System.arraycopy(STEM_16, 0, rows, 8, 8);
            return rows("012345", new int[] {metal[5], metal[3], metal[1], 0x2FD6CF, 0x17877F, 0x45405F}, rows);
        }
        if (name.equals("ember_relic")) {
            return rows("0123456", new int[] {0x241208, 0x7C4C22, 0xE8BE74, 0x9A2410, 0xF77F1E, 0xFFB43A, 0xFFF0A8},
                    "................",
                    ".......00.......",
                    "......0210......",
                    ".....021110.....",
                    "....02133110....",
                    "...0213443110...",
                    "..021345544310..",
                    "..021456654310..",
                    "..011456654310..",
                    "..011345544310..",
                    "...0113443110...",
                    "....01133110....",
                    ".....011110.....",
                    "......0110......",
                    ".......00.......",
                    "................");
        }
        if (name.endsWith("_leaves")) return leaves16(name);
        if (name.equals("dew_barrel_side")) {
            return rows("012345", new int[] {0x4A2430, 0xA86765, 0xC98576, 0xE6A88C, 0x5D6472, 0xB4BCC8},
                    "3330333033303330",
                    "4444444444444444",
                    "5555555555555555",
                    "2210221022102210",
                    "3210321032103210",
                    "2210221022102210",
                    "2210221022102210",
                    "3210321032103210",
                    "2210221022102210",
                    "2210221022102210",
                    "3210321032103210",
                    "2210221022102210",
                    "4444444444444444",
                    "5555555555555555",
                    "2210221022102210",
                    "1100110011001100");
        }
        if (name.equals("dew_barrel_top")) {
            return rows("0123456", new int[] {0x4A2430, 0xA86765, 0xE6A88C, 0x1B4A8C, 0x2B66B8, 0x3F86DA, 0xC2E4FF},
                    "0000000000000000",
                    "0222222222222220",
                    "0211111111111120",
                    "0213333333333120",
                    "0213444444443120",
                    "0213446444443120",
                    "0213465544443120",
                    "0213445544443120",
                    "0213444444543120",
                    "0213444445543120",
                    "0213444444463120",
                    "0213444444443120",
                    "0213333333333120",
                    "0211111111111120",
                    "0222222222222220",
                    "0000000000000000");
        }
        if (name.equals("crucible_side")) {
            return rows("012345", new int[] {0x141019, 0x3D364A, 0x504860, 0x8C839C, 0xF77F1E, 0xFFB43A},
                    "3333333333333333",
                    "2222222222222222",
                    "0111111111111110",
                    "0121222212222110",
                    "0122222222222110",
                    "0121222222212110",
                    "0124222224222110",
                    "0125422225422110",
                    "0121222222222110",
                    "0122212222122110",
                    "0121222222222110",
                    "0111111111111110",
                    "0000000000000000",
                    "0110..........11",
                    "0110..........11",
                    "000............0");
        }
        return rows("0123456", new int[] {0x141019, 0x504860, 0x8C839C, 0x9A2410, 0xF77F1E, 0xFFB43A, 0xFFF0A8},
                "0000000000000000",
                "0222222222222220",
                "0211111111111120",
                "0213333333333120",
                "0213344443333120",
                "0213445544333120",
                "0213345654443120",
                "0213344444454120",
                "0213334443465120",
                "0214333333444120",
                "0214543333333120",
                "0213443344333120",
                "0213333333333120",
                "0211111111111120",
                "0222222222222220",
                "0000000000000000");
    }

    /** Leaves in the manner of Stonebloom's: a speckled block with four nuggets of its metal. */
    static BufferedImage leaves16(String name) {
        int[] leaf = name.startsWith("iron") ? IRONLEAF : name.startsWith("copper") ? COPPERLEAF : GOLDLEAF;
        int[] metal = name.startsWith("iron") ? IRON : name.startsWith("copper") ? COPPER : GILT;
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Random r = new Random(name.startsWith("iron") ? 11 : name.startsWith("copper") ? 23 : 37);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                if (r.nextInt(9) == 0) continue; // holes
                img.setRGB(x, y, 0xFF000000 | leaf[1 + r.nextInt(4)]);
            }
        }
        for (int[] p : new int[][] {{3, 4}, {10, 3}, {6, 10}, {12, 11}}) {
            img.setRGB(p[0], p[1], 0xFF000000 | metal[5]);
            img.setRGB(p[0] + 1, p[1], 0xFF000000 | metal[3]);
            img.setRGB(p[0], p[1] + 1, 0xFF000000 | metal[3]);
            img.setRGB(p[0] + 1, p[1] + 1, 0xFF000000 | metal[1]);
        }
        return img;
    }

    static BufferedImage rows(String keys, int[] palette, String... rows) {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            if (rows[y].length() != 16) throw new IllegalStateException("row " + y + " is " + rows[y].length() + " wide");
            for (int x = 0; x < 16; x++) {
                int k = keys.indexOf(rows[y].charAt(x));
                if (k >= 0) img.setRGB(x, y, 0xFF000000 | palette[k]);
            }
        }
        return img;
    }

    // ---------------------------------------------------------------- 32 and 64

    static BufferedImage fine(String name, int size) {
        GenHiResPreviews.size = size;
        GenHiResPreviews.material = new int[size][size][];
        GenHiResPreviews.light = new double[size][size];
        GenHiResPreviews.edged = new boolean[size][size];
        int[] metal = name.startsWith("iron") ? IRON : name.startsWith("copper") ? COPPER : GILT;
        switch (name) {
            case "ironbloom_seed" -> {
                GenHiResPreviews.plant();
                ingot(32, 4, 30, 8, IRON);
                ingot(18, 15, 31, 5, IRON);
                ingot(46, 15, 31, 5, IRON);
                GenHiResPreviews.star(49, 7, 4, GenHiResPreviews.STRING);
            }
            case "copperbloom_seed" -> {
                GenHiResPreviews.plant();
                cap(32, 27, 22, 20, COPPER);
                GenHiResPreviews.disc(32, 30, 4, COPPER);
                GenHiResPreviews.star(13, 8, 4, GenHiResPreviews.STRING);
            }
            case "goldbloom_seed" -> {
                GenHiResPreviews.plant();
                for (int i = 0; i < 6; i++) {
                    double a = i * Math.PI / 3 - Math.PI / 2;
                    GenHiResPreviews.disc(32 + Math.cos(a) * 13, 18 + Math.sin(a) * 13, 7, GILT);
                }
                GenHiResPreviews.disc(32, 18, 8, GILT);
                GenHiResPreviews.star(32, 18, 7, GILT);
                for (double[] s : new double[][] {{9, 8, 4}, {55, 12, 4}, {53, 33, 3}}) GenHiResPreviews.star(s[0], s[1], s[2], GILT);
            }
            case "ember_relic" -> relic();
            case "ironbloom_leaves" -> nuggetLeaves(IRONLEAF, metal, 63);
            case "copperbloom_leaves" -> nuggetLeaves(COPPERLEAF, metal, 71);
            case "goldbloom_leaves" -> nuggetLeaves(GOLDLEAF, metal, 83);
            case "dew_barrel_side" -> barrelSide();
            case "dew_barrel_top" -> barrelTop();
            case "crucible_side" -> crucibleSide();
            default -> crucibleTop();
        }
        return GenHiResPreviews.render();
    }

    static void nuggetLeaves(int[] leaf, int[] metal, int seed) {
        GenHiResPreviews.foliage(leaf, seed);
        for (double[] p : new double[][] {{14, 17}, {45, 11}, {27, 43}, {52, 47}, {7, 54}}) nugget(p[0], p[1], 5, metal);
    }

    /** Paints every pixel whose place on the 64 grid the tone accepts; a tone below zero leaves the pixel alone. */
    interface Tone {
        double at(double x, double y);
    }

    static void paint(int[] palette, boolean outline, Tone tone) {
        for (int py = 0; py < GenHiResPreviews.size; py++) {
            for (int px = 0; px < GenHiResPreviews.size; px++) {
                double t = tone.at(GenHiResPreviews.at(px), GenHiResPreviews.at(py));
                if (t >= 0) GenHiResPreviews.put(px, py, palette, t, outline);
            }
        }
    }

    /** A faceted lump, bright towards the top left. */
    static void nugget(double cx, double cy, double r, int[] palette) {
        paint(palette, true, (x, y) -> {
            double dx = x - cx, dy = y - cy;
            if (Math.abs(dx) + Math.abs(dy) * 1.15 > r * 1.3 || Math.abs(dx) > r || Math.abs(dy) > r * 0.85) return -1;
            double t = 0.6 - (dx + dy) / r * 0.3;
            return Math.abs(dx - dy * 0.4) < 0.7 ? t + 0.25 : Math.max(0.05, t);
        });
    }

    /** An upright bar with bevelled edges, the iron plant's buds. */
    static void ingot(double cx, double top, double bottom, double half, int[] palette) {
        paint(palette, true, (x, y) -> {
            double dx = x - cx, cut = Math.min(y - top, bottom - y);
            if (cut < 0 || Math.abs(dx) > half || Math.abs(dx) - cut > half - 3) return -1;
            double t = dx < -half * 0.35 ? 0.9 : dx < half * 0.35 ? 0.66 : 0.34;
            if (y - top < 3) t = Math.min(1, t + 0.15);
            return t;
        });
    }

    /** A domed cap, the copper plant's flower. */
    static void cap(double cx, double base, double rx, double ry, int[] palette) {
        paint(palette, true, (x, y) -> {
            double dx = (x - cx) / rx, dy = (y - base) / ry;
            if (y > base || dx * dx + dy * dy > 1) return -1;
            if (base - y < 3) return 0.2;
            double t = 0.62 - 0.35 * (dx + dy * 0.6) + (GenHiResPreviews.noise((int) (x / 3), (int) (y / 3), 31) - 0.5) * 0.18;
            for (double[] spot : new double[][] {{-9, -12, 3.2}, {7, -15, 2.6}, {13, -6, 2.4}, {-2, -5, 2}}) {
                if (Math.hypot(x - cx - spot[0], y - base - spot[1]) < spot[2]) t = 1;
            }
            return t;
        });
    }

    static void relic() {
        // A bronze setting, a diamond on its point, round a coal that still burns
        paint(BRONZE, true, (x, y) -> {
            double d = Math.abs(x - 32) / 25 + Math.abs(y - 32) / 29;
            if (d > 1) return -1;
            double t = 0.55 - ((x - 32) + (y - 32)) / 70;
            if (d > 0.88) t += (x - 32) + (y - 32) < 0 ? 0.3 : -0.3;
            if (d < 0.72) t -= 0.22;
            return Math.max(0, t);
        });
        paint(FIRE, true, (x, y) -> {
            double d = Math.abs(x - 32) / 16 + Math.abs(y - 32) / 19;
            if (d > 1) return -1;
            double flicker = (GenHiResPreviews.noise((int) (x / 4), (int) (y / 3), 44) - 0.5) * 0.28;
            return Math.max(0, Math.min(1, 1.05 - d * 0.9 + flicker));
        });
        for (double[] s : new double[][] {{32, 7, 4}, {32, 57, 4}, {11, 32, 4}, {53, 32, 4}}) GenHiResPreviews.disc(s[0], s[1], 2.6, GILT);
        GenHiResPreviews.star(29, 27, 7, FIRE);
        GenHiResPreviews.star(51, 11, 4, GILT);
    }

    static void barrelSide() {
        // Starwood staves held by two iron hoops
        paint(GenHiResPreviews.HEART, false, (x, y) -> {
            double stave = x % 16, t = 0.66 - stave / 40 + (GenHiResPreviews.noise((int) (x / 2), (int) (y / 7), 51) - 0.5) * 0.22;
            t += 0.07 * Math.sin(y * 0.3 + (int) (x / 16) * 2.1 + Math.sin(x * 0.5));
            if (stave > 14) t = 0.05;
            else if (stave < 1.6) t += 0.2;
            if (y < 3) t += 0.2;
            if (y > 60) t -= 0.25;
            return Math.max(0, t);
        });
        for (double top : new double[] {5, 47}) {
            paint(IRON, false, (x, y) -> {
                if (y < top || y > top + 8) return -1;
                double t = y - top < 2.4 ? 0.8 : y - top > 5.6 ? 0.2 : 0.52;
                return t + (GenHiResPreviews.noise((int) x, (int) y, 52) - 0.5) * 0.14;
            });
            for (int i = 0; i < 4; i++) GenHiResPreviews.dot(8 + i * 16, top + 4, 1.7, IRON, 1);
        }
    }

    static void barrelTop() {
        paint(GenHiResPreviews.HEART, false, (x, y) -> {
            double edge = Math.min(Math.min(x, 64 - x), Math.min(y, 64 - y));
            if (edge >= 10) return -1;
            double t = edge < 3 ? 0.12 : edge < 6 ? 0.9 : 0.55 + (GenHiResPreviews.noise((int) (x / 3), (int) (y / 3), 53) - 0.5) * 0.2;
            return Math.abs(Math.abs(x - 32) - Math.abs(y - 32)) < 1.1 ? 0.15 : t;
        });
        paint(WATER, false, (x, y) -> {
            double edge = Math.min(Math.min(x, 64 - x), Math.min(y, 64 - y));
            if (edge < 10) return -1;
            if (edge < 13) return 0.1;
            double t = 0.46 + 0.14 * Math.sin((x + y) * 0.22 + Math.sin(y * 0.17) * 2);
            for (double[] ring : new double[][] {{25, 26, 7}, {42, 43, 10}}) {
                if (Math.abs(Math.hypot(x - ring[0], y - ring[1]) - ring[2]) < 1) t = 0.78;
            }
            return t;
        });
        for (double[] s : new double[][] {{25, 26, 5}, {45, 19, 3.5}, {19, 45, 3}}) GenHiResPreviews.star(s[0], s[1], s[2], WATER);
    }

    static void crucibleSide() {
        // A stone bowl on two feet, with heat showing through its cracks
        paint(SLATE, false, (x, y) -> {
            boolean leg = y >= 52 && (x < 10 || x >= 54);
            if (y >= 52 && !leg) return -1;
            double t = 0.55 + (GenHiResPreviews.noise((int) (x / 4), (int) (y / 4), 61) - 0.5) * 0.34
                    + (GenHiResPreviews.noise((int) x, (int) y, 62) - 0.5) * 0.12;
            if (y < 8) t = y < 3 ? 1 : 0.8;
            else if (y < 11) t = 0.15;
            if (x < 3 && !leg) t += 0.2;
            if (x > 60) t -= 0.25;
            if (y > 47 && y < 52) t -= 0.25;
            return Math.max(0, Math.min(1, t));
        });
        paint(FIRE, false, (x, y) -> {
            for (double[][] crack : new double[][][] {{{13, 24}, {18, 33}, {16, 42}}, {{40, 30}, {47, 37}, {45, 46}}, {{30, 14}, {33, 20}}}) {
                for (int i = 1; i < crack.length; i++) {
                    double[] a = crack[i - 1], b = crack[i];
                    double dx = b[0] - a[0], dy = b[1] - a[1];
                    double t = Math.max(0, Math.min(1, ((x - a[0]) * dx + (y - a[1]) * dy) / (dx * dx + dy * dy)));
                    double d = Math.hypot(x - a[0] - dx * t, y - a[1] - dy * t);
                    if (d < 1.6) return d < 0.7 ? 0.85 : 0.45;
                }
            }
            return -1;
        });
    }

    static void crucibleTop() {
        paint(SLATE, false, (x, y) -> {
            double edge = Math.min(Math.min(x, 64 - x), Math.min(y, 64 - y));
            if (edge >= 10) return -1;
            double t = edge < 3 ? 0.15 : edge < 6 ? 0.95 : 0.55 + (GenHiResPreviews.noise((int) (x / 3), (int) (y / 3), 63) - 0.5) * 0.3;
            return t;
        });
        paint(FIRE, false, (x, y) -> {
            double edge = Math.min(Math.min(x, 64 - x), Math.min(y, 64 - y));
            if (edge < 10) return -1;
            if (edge < 13) return 0.05;
            double flow = Math.sin(x * 0.19 + Math.sin(y * 0.23) * 2.2) + Math.sin(y * 0.16 - x * 0.07);
            return Math.max(0.15, Math.min(1, 0.45 + flow * 0.22 + (GenHiResPreviews.noise((int) (x / 3), (int) (y / 3), 64) - 0.5) * 0.18));
        });
        GenHiResPreviews.disc(42, 40, 3.5, FIRE);
        GenHiResPreviews.disc(23, 24, 2.5, FIRE);
    }

    // ---------------------------------------------------------------- the choosing sheets

    /** One column per visual and one row per size. kind 0 is an item (with its slot), 1 a block shown two by two. */
    static void sheet(String file, String[] names, int kind) throws IOException {
        int left = 110, top = 40, cellW = 280, cellH = kind == 1 ? 272 : 350;
        BufferedImage img = new BufferedImage(left + cellW * names.length, top + cellH * 3, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0x2B2640));
        g.fillRect(0, 0, img.getWidth(), img.getHeight());
        for (int col = 0; col < names.length; col++) title(g, names[col], left + col * cellW, cellW);
        for (int row = 0; row < SIZES.length; row++) {
            int y = top + row * cellH;
            rule(g, img.getWidth(), y, SIZES[row], 120);
            for (int col = 0; col < names.length; col++) {
                BufferedImage picture = art(names[col], SIZES[row]);
                int x = left + col * cellW + 12;
                if (kind == 1) {
                    for (int i = 0; i < 4; i++) g.drawImage(picture, x + i % 2 * 128, y + 10 + i / 2 * 128, 128, 128, null);
                } else {
                    g.drawImage(picture, x, y + 8, 256, 256, null);
                    slot(g, picture, x + 92, y + 270);
                }
            }
        }
        g.dispose();
        ImageIO.write(img, "png", new File(OUT, file));
    }

    /** The two machines at each size: their two faces flat, and the block as it sits in a slot. */
    static void machineSheet() throws IOException {
        String[] names = {"dew_barrel", "crucible"};
        int left = 110, top = 40, cellW = 600, cellH = 240;
        BufferedImage img = new BufferedImage(left + cellW * names.length, top + cellH * 3, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0x2B2640));
        g.fillRect(0, 0, img.getWidth(), img.getHeight());
        for (int col = 0; col < names.length; col++) title(g, names[col], left + col * cellW, cellW);
        for (int row = 0; row < SIZES.length; row++) {
            int y = top + row * cellH;
            rule(g, img.getWidth(), y, SIZES[row], 110);
            for (int col = 0; col < names.length; col++) {
                int x = left + col * cellW + 12;
                BufferedImage side = art(names[col] + "_side", SIZES[row]), over = art(names[col] + "_top", SIZES[row]);
                g.drawImage(side, x, y + 20, 192, 192, null);
                g.drawImage(over, x + 208, y + 20, 192, 192, null);
                BufferedImage cube = GenPreviews.block(over, side, side, new double[][] {{0, 0, 0, 16, 16, 16}});
                g.drawImage(cube, x + 420, y + 36, 160, 160, null);
            }
        }
        g.dispose();
        ImageIO.write(img, "png", new File(OUT, "machines.png"));
    }

    static void title(Graphics2D g, String name, int x, int width) {
        String words = name.replace('_', ' ');
        GenHiResPreviews.text(g, words, x + (width - GenHiResPreviews.width(words) * 2) / 2, 14, Color.WHITE);
    }

    static void rule(Graphics2D g, int width, int y, int size, int down) {
        g.setColor(new Color(0x4A4368));
        g.fillRect(8, y, width - 16, 2);
        GenHiResPreviews.text(g, size + " x " + size, 10, y + down, new Color(0x45D9D0));
    }

    static void slot(Graphics2D g, BufferedImage picture, int x, int y) {
        g.setColor(new Color(0x373737));
        g.fillRect(x, y, 72, 72);
        g.setColor(new Color(0x8B8B8B));
        g.fillRect(x + 4, y + 4, 64, 64);
        g.drawImage(picture, x + 4, y + 4, 64, 64, null);
    }

    // ---------------------------------------------------------------- the star map

    record Star(String id, double x, double y, boolean big, String parent, String icon, String title, String needs, String reward) {}

    /** id, column, row, size, the star before it, icon, name, what it takes, what it gives. */
    static final String STARS = """
            relic|0|0|big|-|ours:ember_relic|The Ember Relic|1 Ember Relic|8 bone meal
            bucket|1|0|.|relic|mc:item/bucket|Carry It|1 bucket|8 bread
            barrel|2|0|.|bucket|cube:dew_barrel|Dew Barrel|1 Dew Barrel|8 bone meal
            water|3|0|.|barrel|mc:item/water_bucket|First Water|1 water bucket|1 bucket
            crucible|4|0|.|water|cube:crucible|Crucible|1 Crucible|8 torches
            lava|5|0|big|crucible|mc:item/lava_bucket|First Fire|1 lava bucket|1 bucket
            quarry|6|0|.|lava|mc:block/cobblestone!|Endless Stone|64 cobblestone|8 coal
            stone|7|0|.|quarry|mc:block/stone!|Smelted|16 stone|8 coal
            blast|8|0|.|stone|mc:block/blast_furnace_top,mc:block/blast_furnace_front,mc:block/blast_furnace_side!|Hotter|1 blast furnace|2 iron ingots
            generator|9|0|big|blast|nx:block/combustion_generator|First Power|1 Combustion Generator|16 coal
            nexus|10|0|big|generator|nx:block/nexus_furnace|The Nexus Furnace|1 Nexus Furnace|8 redstone
            embergate|10|-2.2|big|nexus|mc:item/nether_star|The Ember Gate|4 gold ingots|1 diamond
            ironbloom|1|-1.6|.|relic|ours:ironbloom_seed|A Metal Tree|1 Ironbloom Seed|8 bone meal
            ironharvest|2|-1.6|.|ironbloom|mc:item/iron_nugget|Iron Harvest|32 iron nuggets|2 iron ingots
            copperbloom|3|-1.6|.|ironharvest|ours:copperbloom_seed|A Red Tree|1 Copperbloom Seed|8 bone meal
            copperblock|4|-1.6|.|copperbloom|mc:block/copper_block!|Block by Block|1 copper block|4 copper ingots
            goldbloom|5|-1.6|.|copperblock|ours:goldbloom_seed|A Bright Tree|1 Goldbloom Seed|8 bone meal
            goldharvest|6|-1.6|.|goldbloom|mc:item/gold_nugget|Gold Harvest|16 gold nuggets|8 redstone
            hopper|3|-3|.|ironharvest|mc:item/hopper|Funnel|1 hopper|2 chests
            aiot|4|-3|big|hopper|nx:item/iron_aiot|One Tool|1 Iron AIOT|4 iron ingots
            compacting|5|-3|.|aiot|nx:block/compacting_drawer|Packed Away|1 compacting drawer|8 iron nuggets
            charcoal|7|1.6|.|stone|mc:item/charcoal|Fuel|8 charcoal|4 torches
            smoker|8|1.6|.|charcoal|mc:block/smoker_top,mc:block/smoker_front,mc:block/smoker_side!|Smoke|1 smoker|8 bread
            redstone|9|1.6|.|smoker|mc:item/redstone|Red Dust|4 redstone|4 iron ingots
            pressed|10|1.6|.|redstone|nx:block/compressed_cobblestone|Pressed Stone|4 compressed cobblestone|4 redstone""";

    static List<Star> stars() {
        List<Star> out = new ArrayList<>();
        for (String line : STARS.split("\n")) {
            String[] p = line.strip().split("\\|");
            out.add(new Star(p[0], Double.parseDouble(p[1]), Double.parseDouble(p[2]), p[3].equals("big"), p[4], p[5], p[6], p[7], p[8]));
        }
        return out;
    }

    static BufferedImage icon(String spec) throws IOException {
        if (spec.startsWith("ours:")) return art(spec.substring(5), 16);
        if (spec.startsWith("cube:mc:") || spec.startsWith("cube:ss:")) return GenPreviews.icon(spec);
        if (spec.startsWith("cube:")) {
            BufferedImage top = art(spec.substring(5) + "_top", 16), side = art(spec.substring(5) + "_side", 16);
            return GenPreviews.block(top, side, side, new double[][] {{0, 0, 0, 16, 16, 16}});
        }
        if (spec.endsWith("!")) { // a vanilla block: one texture, or top, front and side
            String bare = spec.substring(0, spec.length() - 1);
            return GenPreviews.icon("cube:" + (bare.contains(",") ? bare : bare + "," + bare));
        }
        if (spec.equals("nx:block/compacting_drawer")) return compactingDrawer();
        if (spec.startsWith("nx:block/")) return nexiumBlock(spec.substring("nx:block/".length()));
        return GenPreviews.icon(spec);
    }

    /** Nexium builds this one from vanilla textures: smooth stone in an iron frame. */
    static BufferedImage compactingDrawer() throws IOException {
        BufferedImage stone = GenPreviews.icon("mc:block/smooth_stone"), iron = GenPreviews.icon("mc:block/iron_block");
        BufferedImage face = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                boolean trim = x < 2 || y < 2 || x > 13 || y > 13;
                face.setRGB(x, y, (trim ? iron : stone).getRGB(x, y));
            }
        }
        return GenPreviews.block(face, face, face, new double[][] {{0, 0, 0, 16, 16, 16}});
    }

    /** A Nexium machine as a cube, from whichever of its textures exist. */
    static BufferedImage nexiumBlock(String name) throws IOException {
        List<String> all = new ArrayList<>();
        var entries = nexium.entries();
        while (entries.hasMoreElements()) {
            String path = entries.nextElement().getName();
            if (path.startsWith("assets/nexium/textures/block/" + name) && path.endsWith(".png")) all.add(path);
        }
        if (all.isEmpty()) throw new IOException("no texture for " + name);
        all.sort(null);
        String front = pick(all, name + "_front", pick(all, name + "_side", all.get(0)));
        String top = pick(all, name + "_top", front), side = pick(all, name + "_side", front);
        return GenPreviews.block(frame(top), frame(front), frame(side), new double[][] {{0, 0, 0, 16, 16, 16}});
    }

    static String pick(List<String> all, String name, String otherwise) {
        String path = "assets/nexium/textures/block/" + name + ".png";
        return all.contains(path) ? path : otherwise;
    }

    static BufferedImage frame(String path) throws IOException {
        BufferedImage img = GenPreviews.read(nexium, path);
        return img.getSubimage(0, 0, img.getWidth(), img.getWidth());
    }

    /** The chart as the game shows it at GUI scale 2, with the first stars of the chapter lit. */
    static void chart() throws IOException {
        List<Star> stars = stars();
        Map<String, Star> byId = new LinkedHashMap<>();
        for (Star s : stars) byId.put(s.id(), s);
        List<String> lit = List.of("relic", "bucket", "barrel", "ironbloom");

        BufferedImage sky = ImageIO.read(new File("src/main/resources/assets/starseed_skies/textures/gui/chart/sky.png"));
        BufferedImage screen = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_ARGB);
        Graphics2D big = screen.createGraphics();
        big.drawImage(sky, 0, 0, 1280, 720, null);

        // The map's own box, as ChartScreen measures it, centred between the chapters and the details
        double minX = 0, maxX = 0, minY = 0, maxY = 0;
        for (Star s : stars) {
            minX = Math.min(minX, s.x() * 44 - 19);
            maxX = Math.max(maxX, s.x() * 44 + 19);
            minY = Math.min(minY, s.y() * 36 - 19);
            maxY = Math.max(maxY, s.y() * 36 + 19);
        }
        int originX = (int) ((138 + 638 - minX - maxX) / 2), originY = (int) ((36 + 260 - minY - maxY) / 2);
        if (maxX - minX > 500 || maxY - minY > 224) {
            throw new IllegalStateException("the map is " + (maxX - minX) + " by " + (maxY - minY) + " and would need dragging");
        }

        BufferedImage lines = new BufferedImage(640, 360, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = lines.createGraphics();
        for (Star s : stars) {
            if (s.parent().equals("-")) continue;
            Star p = byId.get(s.parent());
            boolean done = lit.contains(s.id()), next = !done && lit.contains(p.id());
            g.setColor(done ? GenPreviews.TEAL : next ? GenPreviews.PEACH : new Color(138, 132, 168, 120));
            g.setStroke(next ? new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] {3, 3}, 0)
                    : new BasicStroke(done ? 2 : 1));
            g.drawLine(x(originX, p), y(originY, p), x(originX, s), y(originY, s));
        }
        g.dispose();
        big.drawImage(lines, 0, 0, 1280, 720, null);

        BufferedImage reward = ImageIO.read(new File("src/main/resources/assets/starseed_skies/textures/gui/chart/reward_marker.png"));
        for (Star s : stars) {
            boolean done = lit.contains(s.id()), open = !done && (s.parent().equals("-") || lit.contains(s.parent()));
            String state = done ? "lit" : open ? "open" : "locked";
            BufferedImage node = ImageIO.read(new File("src/main/resources/assets/starseed_skies/textures/gui/chart/node_"
                    + (s.big() ? "big_" : "") + state + ".png"));
            int cx = x(originX, s) * 2, cy = y(originY, s) * 2;
            big.drawImage(node, cx - 32, cy - 32, 64, 64, null);
            BufferedImage icon = icon(s.icon());
            big.drawImage(done || open ? icon : GenPreviews.dim(icon), cx - 16, cy - 16, 32, 32, null);
            if (s.id().equals("barrel")) big.drawImage(reward, cx + 6, cy - 38, 32, 32, null);
        }

        BufferedImage over = new BufferedImage(640, 360, BufferedImage.TYPE_INT_ARGB);
        g = over.createGraphics();
        Star hover = byId.get("water");
        g.setColor(GenPreviews.WHITE);
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                int hx = x(originX, hover), hy = y(originY, hover);
                g.fillRect(hx + (sx < 0 ? -17 : 11), hy + (sy < 0 ? -17 : 16), 6, 1);
                g.fillRect(hx + (sx < 0 ? -17 : 16), hy + (sy < 0 ? -17 : 11), 1, 6);
            }
        }
        GenPreviews.panel(g, 4, 4, 132, 352);
        GenPreviews.draw(g, "STAR CHART", 14, 12, GenPreviews.PEACH);
        String[][] rows = {{"Story", null}, {"I. Driftwood", "27/27"}, {"II. Ember", lit.size() + "/" + stars.size()}, {"III. Current", ""},
                {"IV. Void", ""}, {"V. Supernova", ""}, {"Growth", null}, {"Star Trees", ""}, {"Production", null}, {"Sieving", ""},
                {"Storage & Power", null}, {"Nexium", ""}, {"Challenges", null}, {"Trophies", ""}};
        int y = 30;
        for (String[] row : rows) {
            if (row[1] == null) {
                y += 4;
                GenPreviews.draw(g, row[0], 12, y, GenPreviews.TEAL);
            } else {
                if (row[0].equals("II. Ember")) {
                    g.setColor(new Color(47, 214, 207, 60));
                    g.fillRect(9, y - 3, 122, 14);
                }
                GenPreviews.draw(g, row[0], 18, y, row[1].isEmpty() ? GenPreviews.GREY : GenPreviews.WHITE);
                if (!row[1].isEmpty()) GenPreviews.draw(g, row[1], 128 - GenPreviews.textWidth(row[1]), y, GenPreviews.GREY);
            }
            y += 16;
        }
        GenPreviews.draw(g, "II. Ember", 150, 12, GenPreviews.WHITE);
        GenPreviews.draw(g, lit.size() + " of " + stars.size() + " stars lit", 150, 24, GenPreviews.GREY);
        g.setColor(new Color(0x2A2350));
        g.fillRect(470, 16, 156, 6);
        g.setColor(GenPreviews.TEAL);
        g.fillRect(470, 16, 156 * lit.size() / stars.size(), 6);
        GenPreviews.panel(g, 142, 262, 494, 94);
        GenPreviews.draw(g, hover.title(), 190, 272, GenPreviews.PEACH);
        GenPreviews.draw(g, "A Dew Barrel fills itself. Use an empty bucket on it once it is", 190, 286, GenPreviews.WHITE);
        GenPreviews.draw(g, "full, and bring the water here.", 190, 298, GenPreviews.WHITE);
        GenPreviews.draw(g, "Needs", 190, 318, GenPreviews.GREY);
        GenPreviews.draw(g, "x1", 246, 318, GenPreviews.WHITE);
        GenPreviews.draw(g, "Reward", 290, 318, GenPreviews.GREY);
        GenPreviews.draw(g, "x1", 352, 318, GenPreviews.WHITE);
        GenPreviews.draw(g, "Right-click a star to pin it", 190, 340, GenPreviews.GREY);
        g.dispose();
        big.drawImage(over, 0, 0, 1280, 720, null);
        big.drawImage(icon(hover.icon()), 300, 544, 64, 64, null);
        big.drawImage(icon("mc:item/water_bucket"), 452, 627, 32, 32, null);
        big.drawImage(icon("mc:item/bucket"), 664, 627, 32, 32, null);
        big.dispose();
        ImageIO.write(screen, "png", new File(OUT, "star-chart-ember.png"));
    }

    static int x(int origin, Star s) {
        return origin + (int) Math.round(s.x() * 44);
    }

    static int y(int origin, Star s) {
        return origin + (int) Math.round(s.y() * 36);
    }
}
