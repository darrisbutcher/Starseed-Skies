import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

/**
 * Sketches of a wood set of Starwood's own: every new picture at 16, 32 and 64, the pieces built from them, and two colours, in
 * docs/previews/starwood. The owner picked rose at 16, so it also writes that art into the mod, with oak's blockstates, models and
 * item definitions under Starwood's names. The shapes that must fit the game's own models (signs, boats) take only which pixels are
 * used from its oak pictures; what is drawn on them is ours.
 * {@code java tools\GenStarwoodPreviews.java <minecraft-client.jar> <nexium.jar>}
 */
public class GenStarwoodPreviews {
    static final File OUT = new File("docs/previews/starwood");

    /** A wood: light to dark, the seam between boards, and the fleck of star light in it. */
    record Colours(int light, int body, int shade, int deep, int seam, int fleck) {}

    static final Colours ROSE = new Colours(0xF2C4A4, 0xE6A88C, 0xD29480, 0xB9796F, 0x74465C, 0xFFE9A8);
    static final Colours INDIGO = new Colours(0x7565BA, 0x5F4FA2, 0x4F408E, 0x3F3178, 0x231944, 0x2FD6CF);
    static final int[] BARK = {0x2A2050, 0x342862, 0x403274, 0x1F173E};
    static final int TEAL = 0x2FD6CF, STAR = 0xFFE9A8, BRASS = 0x9C95C4;
    static final int[] SIZES = {16, 32, 64};

    static ZipFile minecraft;
    static BufferedImage logArt, logTopArt, leafArt;

    public static void main(String[] args) throws IOException {
        minecraft = new ZipFile(args[0]);
        GenHiResPreviews.font = GenPreviews.read(minecraft, "assets/minecraft/textures/font/ascii.png");
        logArt = GenPreviews.modTexture("block/star_log");
        logTopArt = GenPreviews.modTexture("block/star_log_top");
        leafArt = GenPreviews.modTexture("block/star_leaves");
        OUT.mkdirs();
        setSheet();
        colourSheet();
        sizeSheet();
        textureSheet();
        writeArt();
        writeShapes();
    }

    // ---------------------------------------------------------------- into the mod

    static final File ASSETS = new File("src/main/resources/assets/starseed_skies");

    static void writeArt() throws IOException {
        Art a = art(ROSE, 16);
        Object[][] textures = {{"block/star_planks", a.planks()}, {"block/stripped_star_log", a.stripped()},
                {"block/stripped_star_log_top", a.strippedTop()}, {"block/star_door_top", a.doorTop()},
                {"block/star_door_bottom", a.doorBottom()}, {"block/star_trapdoor", a.trapdoor()}, {"block/star_shelf", a.shelf()},
                {"block/star_sign", a.sign()}, {"block/star_hanging_sign", a.hanging()}, {"item/star_door", a.doorItem()},
                {"item/star_sign", a.signItem()}, {"item/star_hanging_sign", a.hangingItem()}, {"item/star_boat", a.boatItem()},
                {"item/star_chest_boat", a.chestBoatItem()}, {"gui/signs/starwood", a.signScreen()},
                {"gui/hanging_signs/starwood", a.hangingScreen()}, {"entity/boat/starwood", a.boatSkin()},
                {"entity/chest_boat/starwood", a.chestBoatSkin()}};
        for (Object[] texture : textures) {
            File file = new File(ASSETS, "textures/" + texture[0] + ".png");
            file.getParentFile().mkdirs();
            ImageIO.write((BufferedImage) texture[1], "png", file);
        }
    }

    /** Which of the game's oak files have a Starwood twin: the folder, and the names in it. */
    static final String[][] SHAPES = {
            {"blockstates", "oak_(planks|stairs|slab|fence|fence_gate|door|trapdoor|pressure_plate|button|sign|wall_sign|hanging_sign"
                    + "|wall_hanging_sign|shelf|wood)|stripped_oak_(log|wood)"},
            {"models/block", "oak_(planks|stairs.*|slab.*|fence.*|door.*|trapdoor.*|pressure_plate.*|button.*|sign.*|wall_sign"
                    + "|hanging_sign.*|wall_hanging_sign|shelf.*|wood)|stripped_oak_(log|log_horizontal|wood)"},
            {"items", "oak_(planks|stairs|slab|fence|fence_gate|door|trapdoor|pressure_plate|button|sign|hanging_sign|shelf|boat"
                    + "|chest_boat|wood)|stripped_oak_(log|wood)"},
            {"models/item", "oak_(door|sign|hanging_sign|boat|chest_boat)"}};

    static void writeShapes() throws IOException {
        for (String[] shape : SHAPES) {
            for (var entry : minecraft.stream().toList()) {
                String head = "assets/minecraft/" + shape[0] + "/", path = entry.getName();
                if (!path.startsWith(head) || !path.endsWith(".json")) continue;
                String name = path.substring(head.length(), path.length() - 5);
                if (!name.matches(shape[1])) continue;
                String json = new String(minecraft.getInputStream(entry).readAllBytes(), StandardCharsets.UTF_8)
                        .replaceAll("minecraft:(block|item)/(stripped_)?oak_", "starseed_skies:$1/$2star_");
                File file = new File(ASSETS, shape[0] + "/" + name.replace("oak_", "star_") + ".json");
                file.getParentFile().mkdirs();
                Files.writeString(file.toPath(), json.strip().replace("\r\n", "\n") + "\n", StandardCharsets.UTF_8);
            }
        }
    }

    // ---------------------------------------------------------------- drawing

    interface Shader {
        int at(double x, double y);
    }

    /** A picture {@code w} by {@code h} at the plain size, drawn {@code k} times finer; the shader is asked in plain pixels. */
    static BufferedImage paint(int w, int h, int k, Shader shader) {
        BufferedImage img = new BufferedImage(w * k, h * k, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < w * k; i++) {
            for (int j = 0; j < h * k; j++) img.setRGB(i, j, shader.at((i + 0.5) / k, (j + 0.5) / k));
        }
        return img;
    }

    static int lit(int rgb) {
        return 0xFF000000 | rgb;
    }

    static double noise(double x, double y, int seed) {
        return GenTitanPreviews.noise(x, y, 0.5, seed);
    }

    static int tone(Colours c, double v) {
        return v < 0.33 ? c.deep() : v < 0.45 ? c.shade() : v < 0.64 ? c.body() : c.light();
    }

    /** A four-point star of light: a single pixel at the plain size. */
    static boolean star(double dx, double dy, int k) {
        if (k == 1) return Math.abs(dx) < 0.5 && Math.abs(dy) < 0.5;
        return Math.pow(Math.abs(dx), 0.6) + Math.pow(Math.abs(dy), 0.6) < (k == 2 ? 1.05 : 1.2);
    }

    /** How far a point is into a four-point star: under 1 is inside. */
    static double reach(double dx, double dy, double wide, double high) {
        return Math.pow(Math.abs(dx) / wide, 0.62) + Math.pow(Math.abs(dy) / high, 0.62);
    }

    static Shader planks(Colours c, int k) {
        return (x, y) -> {
            int board = (int) (y / 4) & 3;
            double in = y - (int) (y / 4) * 4;
            double joint = new double[] {11, 4, 13, 6}[board];
            if (in >= 3) return lit(k > 1 && in < 3.5 ? c.deep() : c.seam());
            if (x >= joint && x < joint + 1) return lit(k > 1 && x >= joint + 0.5 ? c.light() : c.seam());
            for (int[] f : new int[][] {{2, 1}, {8, 9}}) {
                if (star(x - f[0] - 0.5, y - f[1] - 0.5, k)) return lit(c.fleck());
            }
            double v = noise(x / 5.0 + board * 17, y * 1.3, 7);
            if (k > 1) v += (noise(x / 1.6 + board * 5, y * 2.9, 11) - 0.5) * 0.35;
            if (k > 2) v += (noise(x * 1.4, y * 5.5, 13) - 0.5) * 0.22;
            if (k > 1 && in < 0.5) v += 0.18;
            return lit(tone(c, v));
        };
    }

    static Shader stripped(Colours c, int k) {
        return (x, y) -> {
            for (int[] f : new int[][] {{4, 11}, {11, 3}}) {
                if (star(x - f[0] - 0.5, y - f[1] - 0.5, k)) return lit(c.fleck());
            }
            double v = noise(x * 0.9, y / 6.0, 21);
            if (k > 1) v += (noise(x * 2.1, y / 2.5, 23) - 0.5) * 0.3;
            if (k > 2) v += (noise(x * 4.3, y / 1.2, 29) - 0.5) * 0.2;
            return lit(tone(c, v + 0.05));
        };
    }

    static Shader strippedTop(Colours c, int k) {
        return (x, y) -> {
            double ring = Math.max(Math.abs(x - 8), Math.abs(y - 8));
            if (k == 1 ? ring < 1 : reach(x - 8, y - 8, 2.2, 2.2) < 1) return lit(STAR);
            if (ring > 7) return lit(c.deep());
            if (k > 1) ring += (noise(x, y, 31) - 0.5) * 0.7;
            return lit((int) ring % 2 == 0 ? c.body() : c.shade());
        };
    }

    static Shader bark(int k) {
        return (x, y) -> {
            if (noise(x * 1.9, y * 1.9, 37) > 0.8) return lit(TEAL);
            if ((int) x % 4 == 0) return lit(BARK[3]);
            double v = noise(x * 1.1, y / 3.0, 39) + (k > 1 ? (noise(x * 2.5, y, 43) - 0.5) * 0.4 : 0);
            return lit(BARK[v < 0.42 ? 0 : v < 0.6 ? 1 : 2]);
        };
    }

    static int upright(Colours c, double x, double y, int k, int seed) {
        double v = noise(x * 0.8, y / 5.0, seed) + (k > 1 ? (noise(x * 2.0, y / 2.0, seed + 1) - 0.5) * 0.3 : 0);
        return lit(tone(c, v));
    }

    static boolean hinge(double x, double y) {
        return x < 1.5 && (y > 3 && y < 6 || y > 11 && y < 14);
    }

    static Shader doorTop(Colours c, int k) {
        return (x, y) -> {
            if (hinge(x, y)) return lit(BRASS);
            double r = reach(x - 8, y - 9, 4.6, 5.6);
            if (r < 1) return 0; // a window the shape of a star
            if (r < 1.3) return lit(c.seam());
            if (x < 1 || x >= 15 || y < 1) return lit(c.seam());
            if (x < 3 || x >= 13 || y < 3) return lit(x < 2 || y < 2 ? c.light() : c.deep());
            return upright(c, x, y, k, 41);
        };
    }

    static Shader doorBottom(Colours c, int k) {
        return (x, y) -> {
            if (hinge(x, y)) return lit(BRASS);
            if (Math.hypot(x - 12, y - 2.5) < (k == 1 ? 0.8 : 1.2)) return lit(TEAL);
            if (x < 1 || x >= 15 || y >= 15) return lit(c.seam());
            if (x < 3 || x >= 13 || y < 4 || y >= 13) return lit(x < 2 ? c.light() : c.deep());
            if (x < 4 || y < 5) return lit(c.seam());
            if (x >= 12 || y >= 12) return lit(c.light());
            if (reach(x - 8, y - 8.5, 2.6, 2.6) < 1) return lit(c.light());
            return upright(c, x, y, k, 47);
        };
    }

    static Shader trapdoor(Colours c, int k) {
        return (x, y) -> {
            if (x < 1 || x >= 15 || y < 1 || y >= 15) return lit(c.seam());
            if (x < 3 || x >= 13 || y < 3 || y >= 13) return lit(x < 2 || y < 2 ? c.light() : c.deep());
            double r = reach(x - 8, y - 8, 3.8, 3.8);
            if (r < 1) return 0;
            if (r < 1.35) return lit(c.seam());
            if (Math.abs(Math.abs(x - 8) - 3.5) < 0.8 && Math.abs(Math.abs(y - 8) - 3.5) < 0.8) return 0;
            return planks(c, k).at(x, y);
        };
    }

    static boolean within(double v, double from, double to) {
        return v >= from && v < to;
    }

    /** The sign as a block wears it: 32 pixels square, its parts where the game's sign model looks for them. */
    /** The same wood in shadow, for a post and for the back of a shelf. */
    static Colours dim(Colours c) {
        return new Colours(c.shade(), c.deep(), c.seam(), c.seam(), c.seam(), c.shade());
    }

    static Shader sign(Colours c, int k) {
        Shader boards = planks(c, k), post = stripped(dim(c), k);
        return (x, y) -> {
            double u = x / 2, v = y / 2;
            if (u >= 14) return post.at(x, y);
            if (u < 12 && (within(v, 1, 7) || within(v, 8, 14))) {
                double top = v < 7.5 ? 1 : 8;
                if (u < 0.5 || u >= 11.5 || v < top + 0.5 || v >= top + 5.5) return lit(c.seam());
                return boards.at(x * 2 / 3, (v - top) * 2);
            }
            if (u < 13 && (within(v, 1, 7) || within(v, 8, 14)) || u < 12 && (within(v, 0, 1) || within(v, 14, 15))) return lit(c.deep());
            return 0;
        };
    }

    static Shader shelf(Colours c, int k) {
        Shader boards = planks(c, k), wood = stripped(c, k);
        Shader behind = planks(dim(c), k);
        return (x, y) -> {
            double u = x / 2, v = y / 2;
            if (u < 8 && (v < 2 || within(v, 6, 8))) {
                double in = v < 2 ? v : v - 6;
                return lit(in < 0.5 ? c.light() : in >= 1.5 ? c.seam() : boards.at(x, in * 2) & 0xFFFFFF);
            }
            if (u < 8 && within(v, 2, 6)) return behind.at(x, y);
            return wood.at(x / 2, y / 2);
        };
    }

    static boolean clear(BufferedImage img, int x, int y) {
        return x < 0 || y < 0 || x >= img.getWidth() || y >= img.getHeight() || img.getRGB(x, y) >>> 24 == 0;
    }

    /** Ours drawn over the pixels the game's oak picture uses: chains where it has metal, wood with a dark rim elsewhere. */
    static BufferedImage shaped(String oakName, Colours c, int k, Shader wood) throws IOException {
        BufferedImage oak = GenPreviews.read(minecraft, "assets/minecraft/textures/" + oakName + ".png");
        return paint(oak.getWidth(), oak.getHeight(), k, (x, y) -> {
            int i = (int) x, j = (int) y, argb = oak.getRGB(i, j);
            if (argb >>> 24 == 0) return 0;
            int r = argb >> 16 & 255, b = argb & 255;
            if (b > r + 8) return lit(b > 80 ? 0x7A72A8 : 0x40385E);
            if (clear(oak, i - 1, j) || clear(oak, i + 1, j) || clear(oak, i, j - 1) || clear(oak, i, j + 1)) return lit(c.seam());
            return wood.at(x, y);
        });
    }

    // the things in the hand: what each point is made of, then a dark rim round the whole
    enum Stuff { NONE, BOARDS, BARK, STRIPPED, CHAIN, TEAL, DARK }

    interface Outline {
        Stuff at(double x, double y);
    }

    static BufferedImage thing(Colours c, int k, Outline shape) {
        Shader boards = planks(c, k), post = bark(k), wood = stripped(c, k);
        BufferedImage img = paint(16, 16, k, (x, y) -> switch (shape.at(x, y)) {
            case NONE -> 0;
            case BOARDS -> boards.at(x, y);
            case BARK -> post.at(x, y);
            case STRIPPED -> wood.at(x, y);
            case CHAIN -> lit(BRASS);
            case TEAL -> lit(TEAL);
            case DARK -> lit(c.seam());
        });
        int n = img.getWidth(), line = Math.max(1, k / 2);
        BufferedImage out = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (img.getRGB(i, j) >>> 24 == 0) continue;
                boolean rim = clear(img, i - line, j) || clear(img, i + line, j) || clear(img, i, j - line) || clear(img, i, j + line);
                out.setRGB(i, j, rim ? lit(c.seam()) : img.getRGB(i, j));
            }
        }
        return out;
    }

    static Stuff doorThing(double x, double y) {
        if (!within(x, 3, 13) || !within(y, 0, 16)) return Stuff.NONE;
        if (reach(x - 8, y - 5, 3.9, 4.6) < 1) return Stuff.DARK; // the star window
        if (within(x, 10, 12) && within(y, 8, 10)) return Stuff.TEAL;
        if (within(x, 5, 11) && (within(y, 10, 11) || within(y, 13, 14)) || (within(x, 5, 6) || within(x, 10, 11)) && within(y, 10, 14)) {
            return Stuff.DARK;
        }
        return Stuff.STRIPPED;
    }

    static Stuff signThing(double x, double y) {
        if (within(x, 1, 15) && within(y, 2, 11)) return Stuff.BOARDS;
        if (within(x, 6.5, 9.5) && within(y, 11, 16)) return Stuff.DARK;
        return Stuff.NONE;
    }

    static Stuff hangingThing(double x, double y) {
        if (within(x, 1, 15) && within(y, 0, 3)) return Stuff.BARK;
        if ((within(x, 3, 5) || within(x, 11, 13)) && within(y, 3, 7)) return Stuff.CHAIN;
        if (within(x, 1, 15) && within(y, 7, 15)) return Stuff.STRIPPED;
        return Stuff.NONE;
    }

    /** A boat seen a little from above: the dark inside, the rim round it and the hull narrowing to the keel. */
    static Stuff boatThing(double x, double y) {
        double opening = Math.pow((x - 8) / 8.0, 2) + Math.pow((y - 8.5) / 2.6, 2);
        if (opening < 1) {
            if (Math.pow((x - 8) / 6.2, 2) + Math.pow((y - 8.2) / 1.2, 2) < 1) return Stuff.DARK;
            return Stuff.STRIPPED;
        }
        if (within(y, 8.5, 13) && Math.abs(x - 8) < 8 - (y - 8.5) * 0.9) return Stuff.BOARDS;
        return Stuff.NONE;
    }

    static Stuff chestBoatThing(double x, double y) {
        if (within(x, 4, 12) && within(y, 1, 8)) {
            if (within(x, 7, 9) && within(y, 3, 6)) return Stuff.TEAL;
            if (within(y, 3, 4) || within(y, 7, 8) || x < 5 || x >= 11 || y < 2) return Stuff.DARK;
            return Stuff.STRIPPED;
        }
        return boatThing(x, y);
    }

    /** Every new picture for one size and colour. */
    record Art(BufferedImage planks, BufferedImage stripped, BufferedImage strippedTop, BufferedImage doorTop,
            BufferedImage doorBottom, BufferedImage trapdoor, BufferedImage shelf, BufferedImage sign, BufferedImage hanging,
            BufferedImage doorItem, BufferedImage signItem, BufferedImage hangingItem, BufferedImage boatItem,
            BufferedImage chestBoatItem, BufferedImage signScreen, BufferedImage hangingScreen, BufferedImage boatSkin,
            BufferedImage chestBoatSkin) {}

    static Art art(Colours c, int size) throws IOException {
        int k = size / 16;
        Shader boards = planks(c, k), wood = stripped(c, k), post = bark(k);
        Shader skin = (x, y) -> x >= 62 && y < 40 ? post.at(x % 16, y % 16) : boards.at(x % 16, y % 16);
        Shader shadowed = stripped(dim(c), k);
        Shader screen = (x, y) -> y < 14 ? boards.at(x * 2 / 3, y % 16) : shadowed.at(x % 16, y % 16);
        return new Art(paint(16, 16, k, boards), paint(16, 16, k, wood), paint(16, 16, k, strippedTop(c, k)),
                paint(16, 16, k, doorTop(c, k)), paint(16, 16, k, doorBottom(c, k)), paint(16, 16, k, trapdoor(c, k)),
                paint(32, 32, k, shelf(c, k)), paint(32, 32, k, sign(c, k)),
                shaped("block/oak_hanging_sign", c, k, (x, y) -> wood.at(x / 2, y / 2)),
                thing(c, k, GenStarwoodPreviews::doorThing), thing(c, k, GenStarwoodPreviews::signThing),
                thing(c, k, GenStarwoodPreviews::hangingThing), thing(c, k, GenStarwoodPreviews::boatThing),
                thing(c, k, GenStarwoodPreviews::chestBoatThing), shaped("gui/signs/oak", c, k, screen),
                shaped("gui/hanging_signs/oak", c, k, wood), shaped("entity/boat/oak", c, k, skin),
                shaped("entity/chest_boat/oak", c, k, skin));
    }

    // ---------------------------------------------------------------- the pieces

    /** A box in sixteenths of a block, with a picture for each face seen and, if not where the face is, where on the picture. */
    static final class Box {
        final double[] from, to;
        BufferedImage top, south, east;
        double[] topAt, southAt, eastAt;

        Box(double x0, double y0, double z0, double x1, double y1, double z1, BufferedImage all) {
            from = new double[] {x0, y0, z0};
            to = new double[] {x1, y1, z1};
            top = south = east = all;
        }

        Box top(BufferedImage art) {
            top = art;
            return this;
        }

        Box at(double[] onTop, double[] onSouth, double[] onEast) {
            topAt = onTop;
            southAt = onSouth;
            eastAt = onEast;
            return this;
        }
    }

    static Box box(double x0, double y0, double z0, double x1, double y1, double z1, BufferedImage all) {
        return new Box(x0, y0, z0, x1, y1, z1, all);
    }

    static double[] uv(double u0, double v0, double u1, double v1) {
        return new double[] {u0, v0, u1, v1};
    }

    record Piece(List<Box> boxes, double middleHeight, double scale) {}

    static Piece piece(double middle, double scale, Box... boxes) {
        return new Piece(List.of(boxes), middle, scale);
    }

    static Map<String, Piece> pieces(Art a) {
        Map<String, Piece> all = new LinkedHashMap<>();
        all.put("Log", piece(8, 6.5, box(0, 0, 0, 16, 16, 16, logArt).top(logTopArt)));
        all.put("Stripped log", piece(8, 6.5, box(0, 0, 0, 16, 16, 16, a.stripped()).top(a.strippedTop())));
        all.put("Wood", piece(8, 6.5, box(0, 0, 0, 16, 16, 16, logArt)));
        all.put("Stripped wood", piece(8, 6.5, box(0, 0, 0, 16, 16, 16, a.stripped())));
        all.put("Planks", piece(8, 6.5, box(0, 0, 0, 16, 16, 16, a.planks())));
        all.put("Stairs", piece(8, 6.5, box(0, 0, 0, 16, 8, 16, a.planks()), box(0, 8, 0, 16, 16, 8, a.planks())));
        all.put("Slab", piece(6, 6.5, box(0, 0, 0, 16, 8, 16, a.planks())));
        all.put("Fence", piece(8, 6.5, box(1, 0, 6, 5, 16, 10, a.planks()), box(11, 0, 6, 15, 16, 10, a.planks()),
                box(5, 12, 7, 11, 15, 9, a.planks()), box(5, 6, 7, 11, 9, 9, a.planks())));
        all.put("Fence gate", piece(10, 6.5, box(0, 5, 7, 2, 16, 9, a.planks()), box(14, 5, 7, 16, 16, 9, a.planks()),
                box(6, 6, 7, 10, 15, 9, a.planks()), box(2, 12, 7, 14, 15, 9, a.planks()), box(2, 6, 7, 14, 9, 9, a.planks())));
        all.put("Door", piece(16, 4.7, box(0, 0, 7, 16, 16, 10, a.planks()).at(null, uv(0, 0, 16, 16), null),
                box(0, 16, 7, 16, 32, 10, a.planks()).at(null, uv(0, 0, 16, 16), null)));
        all.get("Door").boxes().get(0).south = a.doorBottom();
        all.get("Door").boxes().get(1).south = a.doorTop();
        all.put("Trapdoor", piece(3, 6.5, box(0, 0, 0, 16, 3, 16, a.planks()).top(a.trapdoor())));
        all.put("Pressure plate", piece(2, 6.5, box(1, 0, 1, 15, 1, 15, a.planks())));
        all.put("Button", piece(2, 8, box(5, 0, 6, 11, 2, 10, a.planks())));
        all.put("Sign", piece(9, 7, box(7.33, 0, 7.33, 8.67, 9.33, 8.67, a.sign()).at(null, uv(14, 0, 15, 7), uv(15, 0, 16, 7)),
                box(0, 9.33, 7.33, 16, 17.33, 8.67, a.sign()).at(uv(0, 0, 12, 1), uv(0, 1, 12, 7), uv(12, 1, 13, 7))));
        all.put("Hanging sign", piece(9, 6.5,
                box(1, 0, 7, 15, 10, 9, a.hanging()).at(uv(1, 7, 8, 8), uv(1, 8, 8, 13), uv(8, 8, 9, 13)),
                box(3, 10, 7.8, 6, 16, 8.2, a.hanging()).at(null, uv(11, 3.5, 12.5, 6.5), null),
                box(10, 10, 7.8, 13, 16, 8.2, a.hanging()).at(null, uv(11, 3.5, 12.5, 6.5), null),
                box(0, 16, 6, 16, 19, 10, a.planks())));
        all.put("Shelf", piece(8, 6.5,
                box(0, 0, 0, 16, 16, 3, a.shelf()).at(uv(8, 3.5, 16, 5), uv(0, 2, 8, 6), uv(14.5, 0, 16, 8)),
                box(0, 0, 3, 16, 4, 5, a.shelf()).at(uv(8, 3.5, 16, 4.5), uv(0, 6, 8, 8), uv(5.5, 6, 6.5, 8)),
                box(0, 12, 3, 16, 16, 5, a.shelf()).at(uv(8, 5, 16, 6), uv(0, 0, 8, 2), uv(5.5, 0, 6.5, 2))));
        all.put("Boat", new Piece(boat(a), 5, 4.6));
        List<Box> loaded = new ArrayList<>(boat(a));
        loaded.add(box(11, 2, 4, 19, 11, 12, a.stripped()));
        loaded.add(box(19, 6, 7, 19.6, 9, 9, a.stripped()).top(paint(16, 16, 1, (x, y) -> lit(TEAL))));
        loaded.get(loaded.size() - 1).east = paint(16, 16, 1, (x, y) -> lit(TEAL));
        all.put("Chest boat", new Piece(loaded, 5, 4.6));
        all.put("Leaves", piece(8, 6.5, box(0, 0, 0, 16, 16, 16, leafArt)));
        return all;
    }

    /** The boat roughly: a floor, two sides, two ends and a pair of oars. */
    static List<Box> boat(Art a) {
        BufferedImage oar = paint(16, 16, 1, bark(1));
        return List.of(box(-6, 0, 2, 22, 2, 14, a.planks()), box(-6, 2, 2, 22, 8, 4, a.planks()), box(-6, 2, 12, 22, 8, 14, a.planks()),
                box(-6, 2, 4, -4, 8, 12, a.planks()), box(20, 2, 4, 22, 8, 12, a.planks()), box(5, 8, -4, 7, 9, 4, oar),
                box(5, 8, 12, 7, 9, 20, oar), box(4, 5, -7, 8, 9, -3, oar), box(4, 5, 19, 8, 9, 23, oar));
    }

    static BufferedImage render(Piece piece, int w, int h) {
        double pitch = Math.toRadians(30), s = Math.sqrt(0.5), flat = Math.cos(pitch) * s;
        double[] forward = {-flat, -Math.sin(pitch), -flat}, right = {s, 0, -s};
        double[] up = {-s * Math.sin(pitch), Math.cos(pitch), -s * Math.sin(pitch)};
        double[] target = {8, piece.middleHeight(), 8};
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < w; i++) {
            for (int j = 0; j < h; j++) {
                double dx = (i + 0.5 - w / 2.0) / piece.scale(), dy = (h / 2.0 - j - 0.5) / piece.scale();
                double[] o = new double[3];
                for (int a = 0; a < 3; a++) o[a] = target[a] + right[a] * dx + up[a] * dy - forward[a] * 200;
                double best = 1e9;
                for (Box box : piece.boxes()) {
                    double enter = -1e9, exit = 1e9;
                    int axis = 0;
                    for (int a = 0; a < 3; a++) {
                        double near = (box.to[a] - o[a]) / forward[a], far = (box.from[a] - o[a]) / forward[a];
                        if (near > enter) {
                            enter = near;
                            axis = a;
                        }
                        exit = Math.min(exit, far);
                    }
                    if (enter > exit || enter >= best) continue;
                    double[] p = new double[3];
                    for (int a = 0; a < 3; a++) p[a] = o[a] + forward[a] * enter;
                    BufferedImage art = axis == 1 ? box.top : axis == 2 ? box.south : box.east;
                    double[] on = axis == 1 ? box.topAt : axis == 2 ? box.southAt : box.eastAt;
                    double u = axis == 0 ? 16 - p[2] : p[0], v = axis == 1 ? p[2] : 16 - p[1];
                    if (on != null) {
                        double u0 = axis == 0 ? 16 - box.to[2] : box.from[0], u1 = axis == 0 ? 16 - box.from[2] : box.to[0];
                        double v0 = axis == 1 ? box.from[2] : 16 - box.to[1], v1 = axis == 1 ? box.to[2] : 16 - box.from[1];
                        u = on[0] + Math.clamp((u - u0) / (u1 - u0), 0, 0.999) * (on[2] - on[0]);
                        v = on[1] + Math.clamp((v - v0) / (v1 - v0), 0, 0.999) * (on[3] - on[1]);
                    }
                    u = (u % 16 + 16) % 16;
                    v = (v % 16 + 16) % 16;
                    int argb = art.getRGB((int) (u * art.getWidth() / 16), (int) (v * art.getHeight() / 16));
                    if (argb >>> 24 == 0) continue;
                    double f = axis == 1 ? 1 : axis == 2 ? 0.82 : 0.62;
                    best = enter;
                    img.setRGB(i, j, lit((int) ((argb >> 16 & 255) * f) << 16 | (int) ((argb >> 8 & 255) * f) << 8
                            | (int) ((argb & 255) * f)));
                }
            }
        }
        return img;
    }

    // ---------------------------------------------------------------- the sheets

    static void save(BufferedImage img, String name) throws IOException {
        ImageIO.write(img, "png", new File(OUT, name));
    }

    static Graphics2D on(BufferedImage img) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        return g;
    }

    static void label(Graphics2D g, String words, int x, int width, int y) {
        GenTitanPreviews.caption(g, words, x, width, y, Color.WHITE);
    }

    static void setSheet() throws IOException {
        Map<String, Piece> all = pieces(art(ROSE, 16));
        int cell = 240, cols = 5, rows = (all.size() + cols - 1) / cols;
        BufferedImage img = GenTitanPreviews.sky(cell * cols, cell * rows, 11);
        Graphics2D g = on(img);
        int i = 0;
        for (Map.Entry<String, Piece> entry : all.entrySet()) {
            int x = i % cols * cell, y = i / cols * cell;
            g.drawImage(render(entry.getValue(), cell, cell - 30), x, y + 30, null);
            label(g, entry.getKey(), x, cell, y + 10);
            i++;
        }
        g.dispose();
        save(img, "set.png");
    }

    static void colourSheet() throws IOException {
        String[] shown = {"Log", "Planks", "Stairs", "Fence", "Door", "Sign", "Boat"};
        int cell = 210, left = 110;
        BufferedImage img = GenTitanPreviews.sky(left + cell * shown.length, 2 * cell + 40, 23);
        Graphics2D g = on(img);
        Colours[] colours = {ROSE, INDIGO};
        String[] names = {"A. Rose", "B. Indigo"};
        for (int i = 0; i < shown.length; i++) label(g, shown[i], left + i * cell, cell, 10);
        for (int row = 0; row < 2; row++) {
            Map<String, Piece> all = pieces(art(colours[row], 16));
            for (int i = 0; i < shown.length; i++) {
                g.drawImage(render(all.get(shown[i]), cell, cell), left + i * cell, 40 + row * cell, null);
            }
            label(g, names[row], 0, left, 40 + row * cell + cell / 2);
        }
        g.dispose();
        save(img, "colours.png");
    }

    static void sizeSheet() throws IOException {
        String[] shown = {"Planks", "Stripped log", "Stairs", "Door", "Trapdoor", "Sign", "Shelf"};
        int cell = 230, left = 120;
        BufferedImage img = GenTitanPreviews.sky(left + cell * shown.length, 3 * cell + 40, 31);
        Graphics2D g = on(img);
        for (int i = 0; i < shown.length; i++) label(g, shown[i], left + i * cell, cell, 10);
        for (int row = 0; row < 3; row++) {
            Map<String, Piece> all = pieces(art(ROSE, SIZES[row]));
            for (int i = 0; i < shown.length; i++) {
                g.drawImage(render(all.get(shown[i]), cell, cell), left + i * cell, 40 + row * cell, null);
            }
            label(g, SIZES[row] + " x " + SIZES[row], 0, left, 40 + row * cell + cell / 2);
        }
        g.dispose();
        save(img, "sizes.png");
    }

    static void textureSheet() throws IOException {
        String[][] names = {
                {"Planks", "Stripped", "Log end", "Door top", "Door foot", "Trapdoor", "Shelf"},
                {"Sign", "Hanging", "Door item", "Sign item", "Hang item", "Boat item", "Chest item"},
                {"Sign screen", "Hang screen", "Boat skin", "Chest skin"}};
        int cell = 156, left = 120, band = 3 * cell + 40;
        BufferedImage img = GenTitanPreviews.sky(left + cell * 7, band * 3, 41);
        Graphics2D g = on(img);
        for (int row = 0; row < 3; row++) {
            Art a = art(ROSE, SIZES[row]);
            BufferedImage[][] flat = {
                    {a.planks(), a.stripped(), a.strippedTop(), a.doorTop(), a.doorBottom(), a.trapdoor(), a.shelf()},
                    {a.sign(), a.hanging(), a.doorItem(), a.signItem(), a.hangingItem(), a.boatItem(), a.chestBoatItem()},
                    {a.signScreen(), a.hangingScreen(), a.boatSkin(), a.chestBoatSkin()}};
            for (int b = 0; b < 3; b++) {
                for (int i = 0; i < flat[b].length; i++) {
                    BufferedImage art = flat[b][i];
                    double fit = 128.0 / Math.max(art.getWidth(), art.getHeight());
                    g.drawImage(art, left + i * cell + 14, b * band + 40 + row * cell + 14, (int) (art.getWidth() * fit),
                            (int) (art.getHeight() * fit), null);
                }
                label(g, SIZES[row] + " x " + SIZES[row], 0, left, b * band + 40 + row * cell + cell / 2);
            }
        }
        for (int b = 0; b < 3; b++) {
            for (int i = 0; i < names[b].length; i++) label(g, names[b][i], left + i * cell, cell, b * band + 12);
        }
        g.dispose();
        save(img, "textures.png");
    }
}
