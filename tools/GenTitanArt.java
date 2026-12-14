import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import net.starseed.boss.TitanShape;

/**
 * Writes the approved art of the star titan into the mod: the titan and its boulder at 32 pixels to a block, as picked from
 * docs/previews/titan, the blocks of its altar, arena and trophy at 16 x 16, and the five chapter stars at 32 x 32. It paints the model
 * from the same numbers the model is built from, so compile first:
 * {@code .\gradlew.bat compileJava --no-daemon}, then {@code java -cp build\classes\java\main tools\GenTitanArt.java}.
 */
public class GenTitanArt {
    static final File ASSETS = new File("src/main/resources/assets/starseed_skies/textures");

    public static void main(String[] args) throws IOException {
        model(TitanShape.TITAN, "entity/titan", false);
        model(TitanShape.TITAN, "entity/titan_angry", true);
        model(TitanShape.BOULDER, "entity/titan_boulder", false);
        blocks();
        String[] chapters = {"driftwood", "ember", "current", "void", "supernova"};
        for (int i = 0; i < chapters.length; i++) save(GenTitanPreviews.chapterStar(i, 32), "item/" + chapters[i] + "_star");
    }

    // ---------------------------------------------------------------- the titan and the boulder

    /** The game lights a creature more dimly than the sketches were lit, so its rock is painted this much paler to look as drawn. */
    static final double LIFT = 1.3;

    /** A colour of rock made paler, unless it shines by itself. */
    static int lifted(int argb, double by) {
        return argb >>> 24 == 0xFE ? argb : GenTitanPreviews.lit(GenTitanPreviews.shade(argb & 0xFFFFFF, by));
    }

    /** The colour of a point of a box, in blocks with y up: the same rules the sketches were drawn by. */
    static int colour(TitanShape.Stuff stuff, double x, double y, double z, boolean angry) {
        return switch (stuff) {
            case ROCK -> lifted(GenTitanPreviews.rock(x, y, z, 32, GenTitanPreviews.STONE, angry, 0.62), LIFT);
            case DARK -> lifted(GenTitanPreviews.rock(x + 7, y + 3, z + 5, 32, GenTitanPreviews.DEEP, angry, 0.62), LIFT);
            case BOULDER -> lifted(GenTitanPreviews.rock(x, y, z, 32, GenTitanPreviews.STONE, angry, 0.5), 1.45 * LIFT);
            case CRYSTAL -> {
                double level = 0.6 + GenTitanPreviews.noise(x * 11, y * 3, z * 11, 31) * 3.2;
                double facet = (x + z) * 3 + y * 1.4;
                if (facet - Math.floor(facet) < 0.18) level += 1.2;
                yield GenTitanPreviews.glows(GenTitanPreviews.ramp(angry ? GenTitanPreviews.EMBERS : GenTitanPreviews.TEALS, level));
            }
            case CORE -> {
                double off = Math.hypot(x, y - 3.62);
                double level = 4.7 - off * 4.6 + (GenTitanPreviews.noise(x * 8, y * 8, z * 8, 41) - 0.5) * 0.7;
                int gold = GenTitanPreviews.ramp(GenTitanPreviews.GOLDS, level);
                yield GenTitanPreviews.glows(angry ? GenTitanPreviews.mix(gold, 0xFF7A4A, off) : gold);
            }
            case EYE -> GenTitanPreviews.glows(angry ? (Math.abs(x) < 0.3 ? 0xFFE0A0 : 0xFF5A3A)
                    : (Math.abs(x) < 0.3 ? 0xE8FFFD : 0x2FD6CF));
        };
    }

    /** Paints a model's picture and, apart, the parts of it that shine. */
    static void model(TitanShape.Model model, String name, boolean angry) throws IOException {
        int detail = TitanShape.DETAIL;
        BufferedImage skin = new BufferedImage(model.textureWidth() * detail, model.textureHeight() * detail,
                BufferedImage.TYPE_INT_ARGB);
        BufferedImage glow = new BufferedImage(skin.getWidth(), skin.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (TitanShape.Part part : model.parts()) {
            for (TitanShape.Box box : part.boxes) {
                double x0 = part.atX + box.x, y0 = part.atY + box.y, z0 = part.atZ + box.z;
                double x1 = x0 + box.w, y1 = y0 + box.h, z1 = z0 + box.d;
                int u = box.u(), v = box.v(), w = box.w, h = box.h, d = box.d;
                // How Minecraft lays a box's six faces out: each as its corner, its size, and where a point of it is
                face(skin, glow, box.stuff, angry, u + d, v, w, d, (s, t) -> new double[] {x0 + s, y0 + 0.016, z1 - t});
                face(skin, glow, box.stuff, angry, u + d + w, v, w, d, (s, t) -> new double[] {x0 + s, y1 - 0.016, z1 - t});
                face(skin, glow, box.stuff, angry, u, v + d, d, h, (s, t) -> new double[] {x0 + 0.016, y0 + t, z1 - s});
                face(skin, glow, box.stuff, angry, u + d, v + d, w, h, (s, t) -> new double[] {x0 + s, y0 + t, z0 + 0.016});
                face(skin, glow, box.stuff, angry, u + d + w, v + d, d, h, (s, t) -> new double[] {x1 - 0.016, y0 + t, z0 + s});
                face(skin, glow, box.stuff, angry, u + d + w + d, v + d, w, h, (s, t) -> new double[] {x1 - s, y0 + t, z1 - 0.016});
            }
        }
        save(skin, name);
        save(glow, name + "_glow");
    }

    interface Point {
        double[] at(double across, double down);
    }

    static void face(BufferedImage skin, BufferedImage glow, TitanShape.Stuff stuff, boolean angry, int u, int v, int wide, int high,
            Point point) {
        int detail = TitanShape.DETAIL;
        for (int i = 0; i < wide * detail; i++) {
            for (int j = 0; j < high * detail; j++) {
                double[] p = point.at((i + 0.5) / detail, (j + 0.5) / detail);
                // back from model pixels to blocks, and on to the middle of the picture's pixel there
                double x = middle(p[0] / 16), y = middle((24 - p[1]) / 16), z = middle(-p[2] / 16);
                int argb = colour(stuff, x, y, z, angry);
                skin.setRGB(u * detail + i, v * detail + j, 0xFF000000 | argb & 0xFFFFFF);
                if (argb >>> 24 == 0xFE) glow.setRGB(u * detail + i, v * detail + j, 0xFF000000 | argb & 0xFFFFFF);
            }
        }
    }

    static double middle(double blocks) {
        return (Math.floor(blocks * 32) + 0.5) / 32;
    }

    // ---------------------------------------------------------------- the blocks, 16 x 16 and tiling

    static double hash(int x, int y, int seed) {
        return GenTitanPreviews.hash(x, y, 0, seed);
    }

    /** Value noise that repeats every {@code period} cells across the tile. */
    static double noise(double u, double v, int period, int seed) {
        double x = u * period, y = v * period;
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y);
        double fx = x - ix, fy = y - iy;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        double sum = 0;
        for (int i = 0; i < 4; i++) {
            int dx = i & 1, dy = i >> 1;
            sum += hash(Math.floorMod(ix + dx, period), Math.floorMod(iy + dy, period), seed) * (dx == 1 ? fx : 1 - fx)
                    * (dy == 1 ? fy : 1 - fy);
        }
        return sum;
    }

    /** Cells that repeat with the tile: the gap between the two nearest points, a number for the nearest and whether it is above. */
    static double[] cells(double u, double v, int across, int seed) {
        double x = u * across, y = v * across;
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y);
        double first = 9, second = 9, id = 0, above = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                int cx = Math.floorMod(ix + dx, across), cy = Math.floorMod(iy + dy, across);
                double px = ix + dx + 0.15 + 0.7 * hash(cx, cy, seed), py = iy + dy + 0.15 + 0.7 * hash(cx, cy, seed + 1);
                double far = Math.hypot(px - x, py - y);
                if (far < first) {
                    second = first;
                    first = far;
                    id = hash(cx, cy, seed + 2);
                    above = py - y;
                } else if (far < second) {
                    second = far;
                }
            }
        }
        return new double[] {(second - first) / across, id, above};
    }

    /** Plates of rock with dark seams. */
    static int plates(double u, double v, int[] ramp, int seed) {
        double[] plate = cells(u, v, 3, seed);
        double tone = noise(u, v, 4, seed + 5) * 0.6 + noise(u, v, 8, seed + 6) * 0.4;
        double level = 0.7 + tone * 3.6 + (plate[1] - 0.5) * 1.4;
        if (plate[0] < 0.045) level = 0;
        else if (plate[0] < 0.13) level += plate[2] < 0 ? 1.2 : -0.9;
        return GenTitanPreviews.ramp(ramp, level);
    }

    /** The veins of light in a tile, as colour, or -1 where there is none. */
    static int vein(double u, double v) {
        double[] vein = cells(u, v, 2, 77);
        if (vein[0] > 0.04 || noise(u, v, 4, 78) < 0.42) return -1;
        return GenTitanPreviews.mix(0xC44A8A, 0xFFB38A, noise(u, v, 8, 79) * 1.6 - 0.3);
    }

    interface Pixel {
        /** The colour at a pixel, or -1 to leave it clear. */
        int at(int i, int j);
    }

    static void tile(String name, Pixel pixel) throws IOException {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < 16; i++) {
            for (int j = 0; j < 16; j++) {
                int rgb = pixel.at(i, j);
                if (rgb >= 0) img.setRGB(i, j, 0xFF000000 | rgb);
            }
        }
        save(img, "block/" + name);
    }

    static double at(int pixel) {
        return (pixel + 0.5) / 16;
    }

    static void blocks() throws IOException {
        int[] deep = GenTitanPreviews.DEEP, stone = GenTitanPreviews.STONE;
        tile("arena_rock", (i, j) -> plates(at(i), at(j), deep, 3));
        tile("arena_wall", (i, j) -> {
            int light = vein(at(i), at(j));
            return light >= 0 ? light : plates(at(i), at(j), stone, 13);
        });
        tile("arena_wall_glow", (i, j) -> vein(at(i), at(j)));
        tile("arena_ring", (i, j) -> ring(i, j) >= 0 ? ring(i, j) : plates(at(i), at(j), deep, 3));
        tile("arena_ring_glow", GenTitanArt::ring);
        tile("arena_crystal", (i, j) -> {
            double level = 0.8 + noise(at(i), at(j) / 3, 8, 31) * 3.0;
            if ((i + j / 2) % 6 == 0) level += 1.2;
            if (i == 0 || j == 0) level += 0.8;
            return GenTitanPreviews.ramp(GenTitanPreviews.TEALS, level);
        });
        tile("altar_stone", (i, j) -> plates(at(i), at(j), deep, 23));
        tile("altar_top", (i, j) -> plates(at(i), at(j), stone, 33));
        tile("altar_rune", (i, j) -> GenTitanPreviews.mix(0x2FD6CF, 0x8FF5EE, noise(at(i), at(j), 8, 51)));
        tile("titan_shine", (i, j) -> GenTitanPreviews.mix(0xFFD24A, 0xFFF8D0, noise(at(i), at(j), 4, 53) * 1.4 - 0.2));
    }

    /** The square of light set into the top of a ring block: bright in the middle, dim round it. */
    static int ring(int i, int j) {
        double middle = Math.max(Math.abs(i - 7.5), Math.abs(j - 7.5));
        return middle >= 6 ? -1 : middle < 3 ? 0x2FD6CF : 0x14655F;
    }

    static void save(BufferedImage img, String name) throws IOException {
        File file = new File(ASSETS, name + ".png");
        file.getParentFile().mkdirs();
        ImageIO.write(img, "png", file);
    }
}
