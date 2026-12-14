import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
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
 * Sketches of the star titan and what goes with it, drawn into docs/previews/titan: the titan at three texture sizes, its attacks,
 * the altar that calls it, its arena and its trophy. All of it is our own design. Nothing here is part of the mod yet.
 * Run: java tools/GenTitanPreviews.java &lt;minecraft-client.jar&gt; &lt;nexium.jar&gt;
 */
public class GenTitanPreviews {
    static final File OUT = new File("docs/previews/titan");
    static final int[] SIZES = {16, 32, 64};

    static final int ROCK = 0, CRYSTAL = 1, CORE = 2, EYE = 3, PLAIN = 4, RUNE = 5, DARK = 6, GOLD = 7, PICTURE = 8, BEAM = 9, SHINE = 10;
    static final int IDLE = 0, WALK = 1, SLAM = 2, THROW = 3;

    static final int[] STONE = {0x0E0A1E, 0x1D1738, 0x2D2450, 0x40346C, 0x55478A, 0x7262A6};
    static final int[] DEEP = {0x07050F, 0x100C22, 0x191335, 0x231B48, 0x2F255C, 0x3F3270};
    static final int[] TEALS = {0x0B5D5A, 0x17877F, 0x2FD6CF, 0x8FF5EE, 0xE8FFFD};
    static final int[] GOLDS = {0x8A5A08, 0xB07A10, 0xE8B42A, 0xFFE06A, 0xFFFBE0};
    static final int[] EMBERS = {0x7A140C, 0xB02A14, 0xE84A1C, 0xFF8A38, 0xFFD890};

    static BufferedImage heartArt, nexiumArt, starArt, groundArt;

    public static void main(String[] args) throws IOException {
        ZipFile minecraft = new ZipFile(args[0]), nexium = new ZipFile(args[1]);
        GenHiResPreviews.font = GenPreviews.read(minecraft, "assets/minecraft/textures/font/ascii.png");
        starArt = GenPreviews.read(minecraft, "assets/minecraft/textures/item/nether_star.png");
        nexiumArt = GenPreviews.read(nexium, "assets/nexium/textures/block/nexium_block.png");
        heartArt = GenPreviews.modTexture("block/supernova_heart");
        BufferedImage bricks = GenPreviews.read(minecraft, "assets/minecraft/textures/block/stone_bricks.png");
        groundArt = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < 16; i++) {
            for (int j = 0; j < 16; j++) groundArt.setRGB(i, j, lit(shade(bricks.getRGB(i, j) & 0xFFFFFF, 0.62)));
        }
        OUT.mkdirs();
        titanSheet();
        attackSheet();
        altarSheet();
        arenaSheet();
        arenaBlockSheet();
        starSheet();
        trophySheet();
    }

    // ---------------------------------------------------------------- the model

    /** One box of a model, in blocks, turned about a point: around x, then y, then z. */
    static class Box {
        final double[] from, to;
        final int mat;
        double[] pivot = {0, 0, 0};
        double rx, ry, rz, grain = 1;
        double veins = 0.62; // how rare the veins of light are: at 1 there are none
        double tone = 1; // brighter or darker than the light alone would make it
        int color = 0xA9A4BC;
        BufferedImage picture;

        Box(int mat, double x0, double y0, double z0, double x1, double y1, double z1) {
            this.mat = mat;
            from = new double[] {Math.min(x0, x1), Math.min(y0, y1), Math.min(z0, z1)};
            to = new double[] {Math.max(x0, x1), Math.max(y0, y1), Math.max(z0, z1)};
        }

        Box turn(double[] about, double x, double y, double z) {
            pivot = about;
            rx = x;
            ry = y;
            rz = z;
            return this;
        }
    }

    static Box box(int mat, double x0, double y0, double z0, double x1, double y1, double z1) {
        return new Box(mat, x0, y0, z0, x1, y1, z1);
    }

    static double[] spin(double[] v, int axis, double angle) {
        double c = Math.cos(angle), s = Math.sin(angle), x = v[0], y = v[1], z = v[2];
        if (axis == 0) return new double[] {x, y * c - z * s, y * s + z * c};
        if (axis == 1) return new double[] {x * c + z * s, y, -x * s + z * c};
        return new double[] {x * c - y * s, x * s + y * c, z};
    }

    static double[] turned(double[] v, Box b) {
        return spin(spin(spin(v, 0, b.rx), 1, b.ry), 2, b.rz);
    }

    static double[] unturned(double[] v, Box b) {
        return spin(spin(spin(v, 2, -b.rz), 1, -b.ry), 0, -b.rx);
    }

    /** Where a point of a box ends up in the world. */
    static double[] placed(Box b, double x, double y, double z) {
        double[] v = turned(new double[] {x - b.pivot[0], y - b.pivot[1], z - b.pivot[2]}, b);
        return new double[] {v[0] + b.pivot[0], v[1] + b.pivot[1], v[2] + b.pivot[2]};
    }

    /** The titan: a hunched giant of nebula rock with a star for a heart, about six blocks tall. It faces +z. */
    static List<Box> titan(int pose) {
        List<Box> list = new ArrayList<>();
        for (int s = -1; s <= 1; s += 2) {
            double stride = pose == WALK ? s * 0.36 : 0;
            double[] hip = {s * 0.75, 1.75, 0};
            list.add(box(ROCK, s * 0.36, 0.5, -0.5, s * 1.14, 1.8, 0.45).turn(hip, stride, 0, 0));
            list.add(box(ROCK, s * 0.28, 0, -0.66, s * 1.36, 0.55, 0.85).turn(hip, stride, 0, 0));
            list.add(box(DARK, s * 0.42, 0.8, 0.45, s * 1.08, 1.3, 0.64).turn(hip, stride, 0, 0));
        }
        list.add(box(DARK, -0.92, 1.55, -0.62, 0.92, 2.3, 0.55));
        list.add(box(ROCK, -1.05, 2.25, -0.75, 1.05, 3.05, 0.66));
        list.add(box(ROCK, -1.75, 3.0, -1.0, 1.75, 4.45, 0.82));
        list.add(box(DARK, -1.35, 4.35, -1.18, 1.35, 4.95, 0.1));
        for (int s = -1; s <= 1; s += 2) list.add(box(ROCK, s * 0.56, 3.2, 0.8, s * 1.66, 4.32, 1.1));
        // the star in its chest, in a dark hollow
        list.add(box(DARK, -0.56, 3.02, 0.8, 0.56, 4.3, 0.85));
        list.add(box(CORE, -0.26, 3.36, 0.86, 0.26, 3.88, 1.08).turn(new double[] {0, 3.62, 0.97}, 0, 0, Math.PI / 4));
        list.add(box(CORE, -0.075, 2.92, 0.86, 0.075, 4.36, 0.99));
        list.add(box(CORE, -0.7, 3.545, 0.86, 0.7, 3.695, 0.99));
        // head, between the shoulders
        list.add(box(ROCK, -0.62, 4.42, 0.3, 0.62, 5.45, 1.32));
        list.add(box(DARK, -0.76, 5.12, 1.1, 0.76, 5.38, 1.54));
        list.add(box(DARK, -0.5, 4.3, 1.0, 0.5, 4.68, 1.52));
        for (int s = -1; s <= 1; s += 2) {
            list.add(box(EYE, s * 0.14, 4.86, 1.3, s * 0.48, 5.08, 1.37));
            list.add(box(DARK, s * 0.34, 5.42, 0.55, s * 0.58, 5.9, 0.8).turn(new double[] {s * 0.46, 5.42, 0.68}, 0, 0, -s * 0.35));
        }
        // crystals on its back and shoulders
        list.add(box(CRYSTAL, -0.4, 4.85, -1.08, 0.04, 6.3, -0.66).turn(new double[] {-0.18, 4.85, -0.87}, -0.3, 0, 0.12));
        list.add(box(CRYSTAL, 0.5, 4.85, -1.12, 0.83, 5.85, -0.8).turn(new double[] {0.65, 4.85, -0.96}, -0.35, 0, -0.3));
        list.add(box(CRYSTAL, -1.18, 4.8, -0.95, -0.9, 5.55, -0.68).turn(new double[] {-1.04, 4.8, -0.8}, -0.2, 0, 0.45));
        list.add(box(CRYSTAL, 2.35, 5.2, -0.45, 2.7, 6.2, -0.1).turn(new double[] {2.52, 5.2, -0.27}, 0, 0, -0.28));
        list.add(box(CRYSTAL, 2.8, 5.0, 0.08, 3.05, 5.7, 0.34).turn(new double[] {2.92, 5.0, 0.2}, 0, 0, -0.55));
        list.add(box(CRYSTAL, -2.7, 5.2, -0.28, -2.4, 5.95, 0.0).turn(new double[] {-2.55, 5.2, -0.14}, 0, 0, 0.32));
        for (int s = -1; s <= 1; s += 2) {
            double swing = pose == WALK ? -s * 0.42 : pose == SLAM ? -2.36 : pose == THROW ? (s > 0 ? 2.8 : -1.2) : 0;
            double spread = s * (pose == SLAM ? -0.06 : 0.13);
            double[] shoulder = {s * 2.6, 4.15, 0};
            list.add(box(ROCK, s * 1.85, 3.62, -0.85, s * 3.22, 5.02, 0.8));
            list.add(box(DARK, s * 2.12, 4.97, -0.6, s * 2.98, 5.32, 0.5));
            list.add(box(DARK, s * 2.34, 2.3, -0.4, s * 3.0, 3.7, 0.4).turn(shoulder, swing, 0, spread));
            list.add(box(ROCK, s * 2.14, 0.95, -0.56, s * 3.3, 2.42, 0.64).turn(shoulder, swing, 0, spread));
            list.add(box(ROCK, s * 2.04, 0.15, -0.52, s * 3.44, 1.15, 0.95).turn(shoulder, swing, 0, spread));
            for (double knuckle : new double[] {2.2, 2.8}) {
                list.add(box(DARK, s * knuckle, 0.3, 0.9, s * (knuckle + 0.46), 0.75, 1.1).turn(shoulder, swing, 0, spread));
            }
            if (pose == THROW && s > 0) {
                Box fist = box(ROCK, 2, 0, 0, 3, 1, 1).turn(shoulder, swing, 0, spread);
                double[] hand = placed(fist, 2.72, -1.25, 0.2);
                for (int lump = 0; lump < 3; lump++) { // a boulder, paler than the titan, held over its head
                    double r = 1.05 - lump * 0.09;
                    Box rock = box(ROCK, hand[0] - r, hand[1] - r, hand[2] - r, hand[0] + r, hand[1] + r, hand[2] + r)
                            .turn(hand, 0.3 + lump * 0.55, lump * 0.8, 0.2 + lump * 0.5);
                    rock.veins = 0.5;
                    rock.tone = 1.45;
                    list.add(rock);
                }
            }
        }
        // rocks that circle it
        double[][] shards = {{4.1, 4.6, 0.3, 0.19}, {-4.15, 3.2, 0.5, 0.24}, {-3.45, 6.0, -0.2, 0.16}, {3.55, 6.25, -0.4, 0.13}};
        for (int i = 0; i < shards.length; i++) {
            double[] at = shards[i];
            list.add(box(i % 2 == 0 ? ROCK : DARK, at[0] - at[3], at[1] - at[3], at[2] - at[3], at[0] + at[3], at[1] + at[3], at[2] + at[3])
                    .turn(new double[] {at[0], at[1], at[2]}, 0.5 + i, 0.7 * i, 0.4));
        }
        return list;
    }

    /** A plain figure the size of a player, to show how big things are. */
    static List<Box> person(double x, double z) {
        List<Box> list = new ArrayList<>();
        list.add(box(PLAIN, x - 0.24, 0, z - 0.12, x - 0.02, 0.72, z + 0.12));
        list.add(box(PLAIN, x + 0.02, 0, z - 0.12, x + 0.24, 0.72, z + 0.12));
        list.add(box(PLAIN, x - 0.25, 0.72, z - 0.13, x + 0.25, 1.38, z + 0.13));
        list.add(box(PLAIN, x - 0.47, 0.72, z - 0.11, x - 0.27, 1.38, z + 0.11));
        list.add(box(PLAIN, x + 0.27, 0.72, z - 0.11, x + 0.47, 1.38, z + 0.11));
        list.add(box(PLAIN, x - 0.23, 1.4, z - 0.23, x + 0.23, 1.86, z + 0.23));
        return list;
    }

    // ---------------------------------------------------------------- the textures

    static double hash(int x, int y, int z, int seed) {
        int h = x * 374761393 + y * 668265263 + z * 1440662683 + seed * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0x7fffffff) / (double) 0x7fffffff;
    }

    static double noise(double x, double y, double z, int seed) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y), iz = (int) Math.floor(z);
        double fx = x - ix, fy = y - iy, fz = z - iz;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        fz = fz * fz * (3 - 2 * fz);
        double sum = 0;
        for (int i = 0; i < 8; i++) {
            int dx = i & 1, dy = i >> 1 & 1, dz = i >> 2 & 1;
            sum += hash(ix + dx, iy + dy, iz + dz, seed) * (dx == 1 ? fx : 1 - fx) * (dy == 1 ? fy : 1 - fy) * (dz == 1 ? fz : 1 - fz);
        }
        return sum;
    }

    /** Among scattered points: the distance to the nearest and to the next, a number for the nearest, and whether it is above. */
    static double[] cells(double x, double y, double z, int seed) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y), iz = (int) Math.floor(z);
        double first = 9, second = 9, id = 0, above = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    int cx = ix + dx, cy = iy + dy, cz = iz + dz;
                    double px = cx + hash(cx, cy, cz, seed), py = cy + hash(cx, cy, cz, seed + 1), pz = cz + hash(cx, cy, cz, seed + 2);
                    double d = Math.sqrt((px - x) * (px - x) + (py - y) * (py - y) + (pz - z) * (pz - z));
                    if (d < first) {
                        second = first;
                        first = d;
                        id = hash(cx, cy, cz, seed + 3);
                        above = py - y;
                    } else if (d < second) {
                        second = d;
                    }
                }
            }
        }
        return new double[] {first, second, id, above};
    }

    static int mix(int a, int b, double t) {
        t = Math.max(0, Math.min(1, t));
        int r = (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t), g = (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t);
        return r << 16 | g << 8 | (int) ((a & 255) * (1 - t) + (b & 255) * t);
    }

    static int shade(int rgb, double f) {
        return Math.min(255, (int) ((rgb >> 16 & 255) * f)) << 16 | Math.min(255, (int) ((rgb >> 8 & 255) * f)) << 8
                | Math.min(255, (int) ((rgb & 255) * f));
    }

    static int lit(int rgb) {
        return 0xFF000000 | rgb;
    }

    /** A colour that shines by itself: it is not shaded, and it throws a glow. */
    static int glows(int rgb) {
        return 0xFE000000 | rgb;
    }

    static int ramp(int[] ramp, double level) {
        return ramp[(int) Math.max(0, Math.min(ramp.length - 1, Math.round(level)))];
    }

    /** Nebula rock: plates with dark seams, veins of light and pin-prick stars. {@code d} is pixels to a block. */
    static int rock(double x, double y, double z, double d, int[] ramp, boolean angry, double veins) {
        double tone = noise(x * 0.9, y * 0.9, z * 0.9, 1) * 0.5 + noise(x * 2.3, y * 2.3, z * 2.3, 2) * 0.3
                + noise(x * 6, y * 6, z * 6, 3) * (d >= 32 ? 0.2 : 0.1);
        if (d >= 48) tone += (noise(x * 19, y * 19, z * 19, 4) - 0.5) * 0.16;
        double[] plate = cells(x / 0.72, y / 0.72, z / 0.72, 5);
        double seam = (plate[1] - plate[0]) * 0.72;
        double level = 0.5 + tone * 4.4 + (plate[2] - 0.5) * 1.5;
        if (seam < 0.9 / d) {
            level = 0;
        } else if (seam < 2.4 / d) {
            level += plate[3] < 0 ? 1.3 : -0.9; // lit along its top, shaded underneath
        } else if (d >= 32) {
            double[] chip = cells(x / 0.23, y / 0.23, z / 0.23, 9);
            if ((chip[1] - chip[0]) * 0.23 < 0.8 / d && noise(x * 3, y * 3, z * 3, 8) > 0.5) level -= 1.3;
        }
        int colour = ramp(ramp, level);
        if (noise(x * 0.75, y * 0.75, z * 0.75, 11) > (angry ? 0.36 : veins)) {
            double[] vein = cells(x / 1.15, y / 1.15, z / 1.15, 13);
            double near = (vein[1] - vein[0]) * 1.15, half = Math.max(0.9 / d, angry ? 0.05 : 0.032);
            double along = noise(x * 3, y * 3, z * 3, 14);
            if (near < half) return glows(mix(angry ? 0xFF3A28 : 0xC44A8A, angry ? 0xFFD36B : 0xFFB38A, along * 1.6 - 0.3));
            if (near < half * 3 && d >= 32) colour = mix(colour, angry ? 0xA8201C : 0x8A2A7A, 0.5);
        }
        int px = (int) Math.floor(x * d), py = (int) Math.floor(y * d), pz = (int) Math.floor(z * d);
        double chance = veins >= 1 ? 0 : 1.5 / (d * d);
        boolean star = hash(px, py, pz, 21) < chance;
        if (d >= 48) {
            for (int i = 0; i < 6 && !star; i++) {
                int step = i % 2 == 0 ? 1 : -1;
                star = hash(px + (i / 2 == 0 ? step : 0), py + (i / 2 == 1 ? step : 0), pz + (i / 2 == 2 ? step : 0), 21) < chance;
            }
        }
        if (star) return glows(hash(px, py, pz, 22) < 0.5 ? 0xFFFFFF : 0x8FF5EE);
        return lit(colour);
    }

    /** The colour of a box at a point of its face, the point given before the box is turned. */
    static int colour(Box b, double[] p, int axis, int d, boolean angry) {
        if (b.mat == PICTURE) {
            double u = axis == 0 ? (b.to[2] - p[2]) / (b.to[2] - b.from[2]) : (p[0] - b.from[0]) / (b.to[0] - b.from[0]);
            double v = axis == 1 ? (p[2] - b.from[2]) / (b.to[2] - b.from[2]) : (b.to[1] - p[1]) / (b.to[1] - b.from[1]);
            int w = b.picture.getWidth();
            return lit(b.picture.getRGB((int) Math.max(0, Math.min(w - 1, u * w)), (int) Math.max(0, Math.min(w - 1, v * w))) & 0xFFFFFF);
        }
        double x = (Math.floor(p[0] * d) + 0.5) / d, y = (Math.floor(p[1] * d) + 0.5) / d, z = (Math.floor(p[2] * d) + 0.5) / d;
        double g = b.grain;
        return switch (b.mat) {
            case ROCK -> rock(x * g, y * g, z * g, d / g, STONE, angry, b.veins);
            case DARK -> rock(x * g + 7, y * g + 3, z * g + 5, d / g, DEEP, angry, b.veins);
            case SHINE -> glows(b.color);
            case CRYSTAL -> {
                double level = 0.6 + noise(x * 11 * g, y * 3 * g, z * 11 * g, 31) * 3.2;
                double facet = (x + z) * 3 * g + y * 1.4 * g;
                if (facet - Math.floor(facet) < 0.18) level += 1.2;
                yield glows(ramp(angry ? EMBERS : TEALS, level));
            }
            case CORE -> {
                double off = Math.hypot(x, y - 3.62);
                double level = 4.7 - off * 4.6 + (noise(x * 8 * g, y * 8 * g, z * 8 * g, 41) - 0.5) * 0.7;
                yield glows(angry ? mix(ramp(GOLDS, level), 0xFF7A4A, off) : ramp(GOLDS, level));
            }
            case EYE -> glows(angry ? (Math.abs(p[0]) < 0.3 ? 0xFFE0A0 : 0xFF5A3A) : (Math.abs(p[0]) < 0.3 ? 0xE8FFFD : 0x2FD6CF));
            case RUNE -> glows(mix(0x2FD6CF, 0x8FF5EE, noise(x * 9, y * 9, z * 9, 51)));
            case BEAM -> glows(mix(0x8FF5EE, 0xFFFFFF, noise(x * 9, y * 9, z * 9, 52)));
            case GOLD -> lit(ramp(GOLDS, 0.3 + noise(x * 9, y * 9, z * 9, 61) * 2.4));
            default -> lit(b.color);
        };
    }

    // ---------------------------------------------------------------- the camera

    /** A view without perspective: {@code yaw} turns it from the south towards the east, {@code pitch} looks down. */
    record View(double[] forward, double[] right, double[] up, double[] target, double scale, double cx, double cy) {
        static View of(double yaw, double pitch, double[] target, double scale, double cx, double cy) {
            double a = Math.toRadians(yaw), b = Math.toRadians(pitch);
            double[] forward = {-Math.sin(a) * Math.cos(b), -Math.sin(b), -Math.cos(a) * Math.cos(b)};
            double[] right = {Math.cos(a), 0, -Math.sin(a)};
            double[] up = {-Math.sin(a) * Math.sin(b), Math.cos(b), -Math.cos(a) * Math.sin(b)};
            return new View(forward, right, up, target, scale, cx, cy);
        }

        double[] screen(double x, double y, double z) {
            double[] v = {x - target[0], y - target[1], z - target[2]};
            return new double[] {cx + dot(v, right) * scale, cy - dot(v, up) * scale};
        }

        double depth(double x, double y, double z) {
            return dot(new double[] {x, y, z}, forward);
        }
    }

    static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    /** Casts a ray through every pixel. The picture is clear where nothing is, but for the glow around what shines. */
    static BufferedImage render(List<Box> boxes, View view, int w, int h, int d, boolean angry) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        double[][] rects = new double[boxes.size()][];
        for (int k = 0; k < boxes.size(); k++) {
            Box b = boxes.get(k);
            double[] rect = {1e9, 1e9, -1e9, -1e9};
            for (int i = 0; i < 8; i++) {
                double[] corner = placed(b, (i & 1) == 0 ? b.from[0] : b.to[0], (i & 2) == 0 ? b.from[1] : b.to[1],
                        (i & 4) == 0 ? b.from[2] : b.to[2]);
                double[] at = view.screen(corner[0], corner[1], corner[2]);
                rect = new double[] {Math.min(rect[0], at[0]), Math.min(rect[1], at[1]), Math.max(rect[2], at[0]),
                        Math.max(rect[3], at[1])};
            }
            rects[k] = rect;
        }
        double[][] depth = new double[w][h];
        int[][] ids = new int[w][h];
        boolean[][] shines = new boolean[w][h];
        for (int i = 0; i < w; i++) {
            for (int j = 0; j < h; j++) {
                double dx = (i + 0.5 - view.cx) / view.scale, dy = (view.cy - j - 0.5) / view.scale;
                double[] origin = new double[3];
                for (int a = 0; a < 3; a++) {
                    origin[a] = view.target[a] + view.right[a] * dx + view.up[a] * dy - view.forward[a] * 80;
                }
                double best = 1e9;
                for (int k = 0; k < boxes.size(); k++) {
                    double[] rect = rects[k];
                    if (i + 1 < rect[0] || i > rect[2] || j + 1 < rect[1] || j > rect[3]) continue;
                    Box b = boxes.get(k);
                    double[] o = unturned(new double[] {origin[0] - b.pivot[0], origin[1] - b.pivot[1], origin[2] - b.pivot[2]}, b);
                    for (int a = 0; a < 3; a++) o[a] += b.pivot[a];
                    double[] ray = unturned(view.forward, b);
                    double enter = -1e9, exit = 1e9;
                    int axis = 0;
                    for (int a = 0; a < 3; a++) {
                        double one = (b.from[a] - o[a]) / ray[a], two = (b.to[a] - o[a]) / ray[a];
                        if (Math.min(one, two) > enter) {
                            enter = Math.min(one, two);
                            axis = a;
                        }
                        exit = Math.min(exit, Math.max(one, two));
                    }
                    if (enter > exit || enter >= best) continue;
                    double[] normal = new double[3];
                    normal[axis] = ray[axis] > 0 ? -1 : 1;
                    double[] p = new double[3];
                    for (int a = 0; a < 3; a++) p[a] = o[a] + ray[a] * enter - normal[a] * 0.001;
                    int argb = colour(b, p, axis, d, angry);
                    best = enter;
                    ids[i][j] = k;
                    boolean shining = argb >>> 24 == 0xFE;
                    int rgb = argb & 0xFFFFFF;
                    if (!shining) {
                        double[] n = turned(normal, b);
                        double light = Math.max(n[1], 0) + Math.max(n[2], 0) * 0.82 + Math.max(n[0], 0) * 0.62 + Math.max(-n[0], 0) * 0.6
                                + Math.max(-n[2], 0) * 0.55 + Math.max(-n[1], 0) * 0.42;
                        rgb = shade(rgb, b.tone * light / (Math.abs(n[0]) + Math.abs(n[1]) + Math.abs(n[2])));
                    }
                    img.setRGB(i, j, 0xFF000000 | rgb);
                    shines[i][j] = shining;
                }
                depth[i][j] = best;
            }
        }
        outline(img, depth, ids, shines);
        glow(img, shines);
        return img;
    }

    /** Darkens the near side of where one box stands off another, so that arms and rocks stay apart from what is behind them. */
    static void outline(BufferedImage img, double[][] depth, int[][] ids, boolean[][] shines) {
        int w = img.getWidth(), h = img.getHeight();
        int[][] beside = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}, {-2, 0}, {2, 0}, {0, -2}, {0, 2}};
        for (int i = 2; i < w - 2; i++) {
            for (int j = 2; j < h - 2; j++) {
                if (depth[i][j] > 1e8 || shines[i][j]) continue;
                double f = 1;
                for (int n = 0; n < beside.length; n++) {
                    int x = i + beside[n][0], y = j + beside[n][1];
                    double step = depth[x][y] - depth[i][j];
                    if (step > 0.35) f = Math.min(f, 0.38);
                    else if (n < 4 && ids[x][y] != ids[i][j] && step > 0.012) f = Math.min(f, 0.62);
                }
                if (f < 1) img.setRGB(i, j, 0xFF000000 | shade(img.getRGB(i, j) & 0xFFFFFF, f));
            }
        }
    }

    static void glow(BufferedImage img, boolean[][] shines) {
        int w = img.getWidth(), h = img.getHeight(), k = 4, sw = w / k + 1, sh = h / k + 1;
        double[][][] low = new double[3][sw][sh];
        for (int i = 0; i < w; i++) {
            for (int j = 0; j < h; j++) {
                if (!shines[i][j]) continue;
                int rgb = img.getRGB(i, j);
                for (int c = 0; c < 3; c++) low[c][i / k][j / k] += (rgb >> (16 - c * 8) & 255) / (double) (k * k);
            }
        }
        for (int c = 0; c < 3; c++) {
            for (int pass = 0; pass < 3; pass++) low[c] = blur(low[c], 3);
        }
        for (int i = 0; i < w; i++) {
            for (int j = 0; j < h; j++) {
                double fx = Math.max(0, (i + 0.5) / k - 0.5), fy = Math.max(0, (j + 0.5) / k - 0.5);
                int x = (int) fx, y = (int) fy;
                double[] add = new double[3];
                for (int c = 0; c < 3; c++) {
                    double top = low[c][x][y] * (1 - fx + x) + low[c][Math.min(sw - 1, x + 1)][y] * (fx - x);
                    double under = low[c][x][Math.min(sh - 1, y + 1)] * (1 - fx + x)
                            + low[c][Math.min(sw - 1, x + 1)][Math.min(sh - 1, y + 1)] * (fx - x);
                    add[c] = (top * (1 - fy + y) + under * (fy - y)) * 1.1;
                }
                double most = Math.max(add[0], Math.max(add[1], add[2]));
                if (most < 3) continue;
                int argb = img.getRGB(i, j);
                if (argb >>> 24 == 0) {
                    int alpha = (int) Math.min(200, most * 1.6);
                    img.setRGB(i, j, alpha << 24 | shade((int) add[0] << 16 | (int) add[1] << 8 | (int) add[2], 255 / most));
                } else if (!shines[i][j]) {
                    int out = 0;
                    for (int c = 0; c < 3; c++) out |= (int) Math.min(255, (argb >> (16 - c * 8) & 255) + add[c] * 0.55) << (16 - c * 8);
                    img.setRGB(i, j, 0xFF000000 | out);
                }
            }
        }
    }

    static double[][] blur(double[][] in, int r) {
        int w = in.length, h = in[0].length;
        double[][] across = new double[w][h], out = new double[w][h];
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                for (int d = -r; d <= r; d++) across[x][y] += in[Math.max(0, Math.min(w - 1, x + d))][y] / (2 * r + 1);
            }
        }
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                for (int d = -r; d <= r; d++) out[x][y] += across[x][Math.max(0, Math.min(h - 1, y + d))] / (2 * r + 1);
            }
        }
        return out;
    }

    // ---------------------------------------------------------------- the sheets

    static BufferedImage sky(int w, int h, long seed) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0x130C2E));
        g.fillRect(0, 0, w, h);
        Random r = new Random(seed);
        int[] clouds = {0x5A1A5A, 0x8A2A7A, 0x2A2470, 0x3A1E6A, 0x123E5A, 0x7A3A50};
        for (int i = 0; i < w * h / 26000; i++) {
            int x = r.nextInt(w), y = r.nextInt(h), radius = 70 + r.nextInt(190);
            Color c = new Color(clouds[r.nextInt(clouds.length)]);
            g.setPaint(new RadialGradientPaint(new Point2D.Float(x, y), radius, new float[] {0, 1},
                    new Color[] {new Color(c.getRed(), c.getGreen(), c.getBlue(), 55), new Color(c.getRed(), c.getGreen(), c.getBlue(), 0)}));
            g.fillOval(x - radius, y - radius, 2 * radius, 2 * radius);
        }
        for (int i = 0; i < w * h / 1800; i++) {
            int size = r.nextInt(14) == 0 ? 2 : 1;
            g.setColor(new Color(255, 255, 255, 50 + r.nextInt(150)));
            g.fillRect(r.nextInt(w), r.nextInt(h), size, size);
        }
        g.dispose();
        return img;
    }

    static void caption(Graphics2D g, String words, int x, int width, int y, Color colour) {
        int wide = GenHiResPreviews.width(words) * 2, left = x + (width - wide) / 2;
        g.setColor(new Color(16, 10, 38, 215));
        g.fillRect(left - 8, y - 6, wide + 14, 28);
        GenHiResPreviews.text(g, words, left, y, colour);
    }

    static void save(BufferedImage img, String name) throws IOException {
        ImageIO.write(img, "png", new File(OUT, name));
    }

    static void titanSheet() throws IOException {
        int cell = 560, full = 560, close = 400;
        BufferedImage img = sky(cell * 3, full + close, 3);
        Graphics2D g = img.createGraphics();
        List<Box> model = titan(IDLE);
        model.addAll(person(-4.5, 1.6));
        for (int i = 0; i < SIZES.length; i++) {
            int d = SIZES[i];
            View whole = View.of(24, 13, new double[] {0, 3.0, 0}, 53, cell / 2.0 + 18, full / 2.0 + 24);
            g.drawImage(render(model, whole, cell, full, d, false), i * cell, 0, null);
            View near = View.of(20, 10, new double[] {0.3, 4.3, 0.6}, 135, cell / 2.0, close / 2.0);
            g.drawImage(render(titan(IDLE), near, cell - 8, close - 8, d, false), i * cell + 4, full + 4, null);
            caption(g, "textures " + d + " x " + d, i * cell, cell, 14, Color.WHITE);
            caption(g, "close up", i * cell, cell, full + 14, new Color(0x8FF5EE));
        }
        g.setColor(new Color(0x6B5AA8));
        g.fillRect(8, full, cell * 3 - 16, 2);
        for (int i = 1; i < 3; i++) g.fillRect(i * cell, 8, 2, full + close - 16);
        g.dispose();
        save(img, "titan.png");
    }

    static void attackSheet() throws IOException {
        int cellW = 700, cellH = 600;
        BufferedImage img = sky(cellW * 2, cellH * 2, 8);
        Graphics2D g = img.createGraphics();
        String[] names = {"walking", "throwing a boulder", "slamming the ground", "second half: angry"};
        int[] poses = {WALK, THROW, SLAM, IDLE};
        for (int n = 0; n < 4; n++) {
            boolean angry = n == 3;
            List<Box> model = titan(poses[n]);
            if (poses[n] == SLAM) {
                Random r = new Random(5);
                for (int i = 0; i < 64; i++) { // the ring of light that runs out along the ground
                    double turn = i * Math.PI * 2 / 64;
                    model.add(box(RUNE, -0.2, 0, 4.25, 0.2, 0.08, 4.45).turn(new double[] {0, 0, 0}, 0, turn, 0));
                }
                for (int i = 0; i < 26; i++) {
                    double turn = r.nextDouble() * Math.PI * 2, out = 3.6 + r.nextDouble() * 1.1, size = 0.08 + r.nextDouble() * 0.16;
                    double x = Math.sin(turn) * out, z = Math.cos(turn) * out, y = r.nextDouble() * 0.9;
                    model.add(box(ROCK, x - size, y, z - size, x + size, y + size * 2, z + size)
                            .turn(new double[] {x, y + size, z}, r.nextDouble(), r.nextDouble(), r.nextDouble()));
                }
            }
            if (angry) {
                Random r = new Random(12);
                for (int i = 0; i < 9; i++) { // rocks falling around it
                    double x = -4.6 + r.nextDouble() * 9.2, y = 2.4 + r.nextDouble() * 4.6, z = -1 + r.nextDouble() * 3, size = 0.12;
                    if (Math.abs(x) < 3.3 && z < 1.6) x = x < 0 ? x - 2.2 : x + 2.2;
                    model.add(box(ROCK, x - size, y - size, z - size, x + size, y + size, z + size)
                            .turn(new double[] {x, y, z}, r.nextDouble(), r.nextDouble(), r.nextDouble()));
                    model.add(box(CORE, x - 0.04, y + size, z - 0.04, x + 0.04, y + 0.7, z + 0.04));
                }
            }
            double scale = poses[n] == THROW ? 46 : poses[n] == SLAM ? 55 : 62;
            double[] target = {0, poses[n] == THROW ? 4.6 : poses[n] == SLAM ? 3.6 : 3.1, 0};
            View view = View.of(n == 1 ? 42 : 30, n == 2 ? 24 : 16, target, scale, cellW / 2.0, cellH / 2.0 + 16);
            int x = n % 2 * cellW, y = n / 2 * cellH;
            g.drawImage(render(model, view, cellW - 8, cellH - 8, 32, angry), x + 4, y + 4, null);
            caption(g, names[n], x, cellW, y + 14, angry ? new Color(0xFFB38A) : Color.WHITE);
        }
        g.setColor(new Color(0x6B5AA8));
        g.fillRect(8, cellH, cellW * 2 - 16, 2);
        g.fillRect(cellW, 8, 2, cellH * 2 - 16);
        g.dispose();
        save(img, "titan-attacks.png");
    }

    /** The altar in the middle: a star is set into its top, and the Supernova Heart goes on it. */
    static List<Box> altar(double x, double z) {
        List<Box> list = new ArrayList<>();
        list.add(box(DARK, x - 0.46, 0, z - 0.46, x + 0.46, 0.22, z + 0.46));
        list.add(box(DARK, x - 0.28, 0.22, z - 0.28, x + 0.28, 0.66, z + 0.28));
        list.add(box(ROCK, x - 0.42, 0.66, z - 0.42, x + 0.42, 0.9, z + 0.42));
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                list.add(box(GOLD, x + sx * 0.3, 0.9, z + sz * 0.3, x + sx * 0.42, 1.02, z + sz * 0.42));
            }
        }
        list.add(box(RUNE, x - 0.07, 0.9, z - 0.3, x + 0.07, 0.92, z + 0.3));
        list.add(box(RUNE, x - 0.3, 0.9, z - 0.07, x + 0.3, 0.92, z + 0.07));
        list.add(box(RUNE, x - 0.04, 0.3, z + 0.28, x + 0.04, 0.6, z + 0.3));
        list.add(box(RUNE, x + 0.28, 0.3, z - 0.04, x + 0.3, 0.6, z + 0.04));
        return list;
    }

    static List<Box> pedestal(double x, double z) {
        List<Box> list = new ArrayList<>();
        list.add(box(DARK, x - 0.32, 0, z - 0.32, x + 0.32, 0.16, z + 0.32));
        list.add(box(ROCK, x - 0.15, 0.16, z - 0.15, x + 0.15, 0.7, z + 0.15));
        list.add(box(DARK, x - 0.27, 0.7, z - 0.27, x + 0.27, 0.86, z + 0.27));
        list.add(box(RUNE, x - 0.14, 0.86, z - 0.14, x + 0.14, 0.875, z + 0.14));
        return list;
    }

    /** Where the pedestals stand: eight in a ring for the nether stars and Nexium blocks, five further out for the chapter stars. */
    static final double[][] PLACES = {{0, -3}, {2, -2}, {3, 0}, {2, 2}, {0, 3}, {-2, 2}, {-3, 0}, {-2, -2},
            {0, -5}, {5, -2}, {3, 4}, {-3, 4}, {-5, -2}};

    static final String[] CHAPTERS = {"Driftwood Star", "Ember Star", "Current Star", "Void Star", "Nova Star"};
    static final int[][] RIMS = {
            {0x2A1A0E, 0x5A3B1E, 0x8A6033, 0xB88A4E, 0xE0BC7A}, {0x2A0805, 0x6E140C, 0xB0301A, 0xE8601C, 0xFFA03A},
            {0x141821, 0x4A5264, 0x8A94A8, 0xBCC6D6, 0xEEF3FA}, {0x0A0612, 0x24123F, 0x46257A, 0x6E3FB0, 0xA77BE0},
            {0x3A2002, 0x8A5A08, 0xC8901A, 0xFFD24A, 0xFFF2B0}};
    static final int[][] HEARTS = {
            {0x12402A, 0x1F7A46, 0x3FB968, 0x8BE59A, 0xE6FFE0}, {0x5A0E04, 0x9A2408, 0xFF7A18, 0xFFC845, 0xFFF6C8},
            {0x0A1430, 0x122A52, 0x17877F, 0x2FD6CF, 0xE8FFFD}, {0x07040F, 0x1C0F36, 0x2FD6CF, 0x8FF5EE, 0xFFFFFF},
            {0x5A1A5A, 0xB0387A, 0xFF9A8A, 0xFFE0C0, 0xFFFFFF}};

    static boolean inside(double[][] shape, double x, double y) {
        boolean in = false;
        for (int i = 0, j = shape.length - 1; i < shape.length; j = i++) {
            if (shape[i][1] > y != shape[j][1] > y
                    && x < (shape[j][0] - shape[i][0]) * (y - shape[i][1]) / (shape[j][1] - shape[i][1]) + shape[i][0]) {
                in = !in;
            }
        }
        return in;
    }

    /** The mark at the heart of a chapter's star, {@code u} and {@code v} running from -1 to 1 across it. */
    static boolean mark(int chapter, double u, double v) {
        return switch (chapter) {
            case 0 -> { // a sprout
                boolean leaf = false;
                for (int s = -1; s <= 1; s += 2) {
                    double a = -s * 0.7, du = u - s * 0.38, dv = v + 0.3;
                    double along = du * Math.cos(a) + dv * Math.sin(a), across = -du * Math.sin(a) + dv * Math.cos(a);
                    leaf |= along * along / 0.2 + across * across / 0.04 < 1;
                }
                yield leaf || Math.abs(u) < 0.11 && v > -0.1 && v < 0.82;
            }
            case 1 -> u * u + (v - 0.22) * (v - 0.22) < 0.27 // a flame
                    || inside(new double[][] {{-0.5, 0.1}, {0.12, -0.9}, {0.5, 0.15}}, u, v);
            case 2 -> inside(new double[][] {{0.3, -0.92}, {-0.5, 0.14}, {-0.04, 0.14}, {-0.3, 0.92}, {0.52, -0.18}, {0.05, -0.18}}, u,
                    v);
            case 3 -> Math.abs(Math.hypot(u, v) - 0.62) < 0.13 // a ring round a spark
                    || Math.pow(Math.abs(u), 0.6) + Math.pow(Math.abs(v), 0.6) < 0.62;
            default -> Math.pow(Math.abs(u), 0.55) + Math.pow(Math.abs(v), 0.55) < 1.0; // a burst
        };
    }

    /** At 16 x 16 the star is placed pixel by pixel: shrinking the large shape loses its points. */
    static final String[] SMALL_STAR = {
            "................",
            ".......##.......",
            "......#LD#......",
            "......#LD#......",
            ".....#LLDD#.....",
            "######LLDD######",
            "#LLLLLLLDDDDDDD#",
            ".#LLLLLLDDDDDD#.",
            "..#LLLLLDDDDD#..",
            "...#LLLLDDDD#...",
            "...#LLLLDDDD#...",
            "..#LLLL##DDDD#..",
            "..#LLL#..#DDD#..",
            ".#LL##....##DD#.",
            ".###........###.",
            "................"};

    static final String[][] SMALL_MARKS = {
            {"o....o", "oo..oo", ".oooo.", "..oo..", "..oo..", "..oo.."},
            {"...o..", "..oo..", "..ooo.", ".ooooo", ".ooooo", "..ooo."},
            {"...oo.", "..oo..", ".oooo.", "..oo..", ".oo...", ".o...."},
            {"..oo..", ".o..o.", "o.oo.o", "o.oo.o", ".o..o.", "..oo.."},
            {"o....o", "..oo..", ".oooo.", ".oooo.", "..oo..", "o....o"}};

    static BufferedImage smallStar(int chapter) {
        int[] rim = RIMS[chapter], heart = HEARTS[chapter];
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < 16; i++) {
            for (int j = 0; j < 16; j++) {
                char c = SMALL_STAR[j].charAt(i);
                if (c == '.') continue;
                int colour = rim[0];
                if (c != '#') {
                    colour = rim[c == 'L' ? 3 : 2];
                    if (c == 'L' && SMALL_STAR[j - 1].charAt(i) == '#') colour = rim[4];
                    if (c == 'D' && SMALL_STAR[j + 1].charAt(i) == '#') colour = rim[1];
                }
                boolean acrossCore = i >= 5 && i <= 10, downCore = j >= 5 && j <= 10;
                if (acrossCore && downCore) {
                    colour = heart[SMALL_MARKS[chapter][j - 5].charAt(i - 5) == 'o' ? 4 : chapter == 1 || chapter == 4 ? 2 : 1];
                } else if (acrossCore && (j == 4 || j == 11) || downCore && (i == 4 || i == 11)) {
                    colour = rim[0];
                }
                img.setRGB(i, j, lit(colour));
            }
        }
        return img;
    }

    /** A chapter's star as an item: five points, bevelled, with the chapter's mark set in it. */
    static BufferedImage chapterStar(int chapter, int n) {
        if (n == 16) return smallStar(chapter);
        double drop = 0.09, deep = 0.41;
        double[][] shape = new double[10][];
        for (int k = 0; k < 10; k++) {
            double a = Math.toRadians(-90 + k * 36), r = k % 2 == 0 ? 1.0 : 0.56;
            shape[k] = new double[] {Math.cos(a) * r, Math.sin(a) * r + drop};
        }
        int[] rim = RIMS[chapter], heart = HEARTS[chapter];
        BufferedImage img = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB);
        double pixel = 2.0 / n, line = Math.max(1, n / 32) * pixel;
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                double x = (i + 0.5) * pixel - 1, y = (j + 0.5) * pixel - 1;
                if (!inside(shape, x, y)) continue;
                double near = 9, facing = 0;
                for (int k = 0; k < 10; k++) {
                    double[] a = shape[k], b = shape[(k + 1) % 10];
                    double ex = b[0] - a[0], ey = b[1] - a[1], t = Math.max(0, Math.min(1, ((x - a[0]) * ex + (y - a[1]) * ey)
                            / (ex * ex + ey * ey)));
                    double d = Math.hypot(x - a[0] - ex * t, y - a[1] - ey * t);
                    if (d < near) {
                        near = d;
                        facing = (ey * -0.6 - ex * -0.8) / Math.hypot(ex, ey); // how far the edge faces the light
                    }
                }
                double r = Math.hypot(x, y - drop);
                int colour;
                if (near < line * 0.9) {
                    colour = rim[0];
                } else if (r < deep) {
                    double u = x / deep, v = (y - drop) / deep;
                    if (mark(chapter, u, v)) {
                        colour = heart[!mark(chapter, u * 1.22, v * 1.22) ? 3 : 4];
                    } else {
                        colour = heart[r < deep * 0.6 ? 1 : 0];
                        if (chapter == 1 || chapter == 4) colour = heart[r < deep * 0.6 ? 2 : 1];
                    }
                } else if (r < deep + line) {
                    colour = rim[0];
                } else {
                    double turn = (Math.toDegrees(Math.atan2(y - drop, x)) + 450) % 360;
                    boolean sunny = (int) (turn / 36) % 2 == 0;
                    double level = 2.2 + (sunny ? 0.85 : -0.55) + (near < 0.13 ? facing * 1.3 : 0);
                    if (n >= 32) level += (noise(x * n / 5.0, y * n / 5.0, chapter, 91) - 0.5) * (n >= 64 ? 1.0 : 0.6);
                    colour = rim[(int) Math.max(1, Math.min(4, Math.round(level)))];
                }
                img.setRGB(i, j, lit(colour));
            }
        }
        return img;
    }

    static void starSheet() throws IOException {
        int left = 130, cell = 220, top = 50;
        BufferedImage img = sky(left + cell * 5, top + cell * 3, 37);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        for (int c = 0; c < 5; c++) {
            caption(g, CHAPTERS[c], left + c * cell, cell, 14, Color.WHITE);
            for (int i = 0; i < SIZES.length; i++) {
                g.drawImage(chapterStar(c, SIZES[i]), left + c * cell + 14, top + i * cell + 14, 192, 192, null);
            }
        }
        for (int i = 0; i < SIZES.length; i++) {
            caption(g, SIZES[i] + " x " + SIZES[i], 0, left, top + i * cell + cell / 2 - 7, new Color(0x8FF5EE));
        }
        g.dispose();
        save(img, "chapter-stars.png");
    }

    static void altarSheet() throws IOException {
        int cellW = 700, top = 560, third = 466, bottom = 420;
        BufferedImage img = sky(cellW * 2, top + bottom, 15);
        Graphics2D g = img.createGraphics();
        for (int side = 0; side < 2; side++) {
            boolean called = side == 1;
            List<Box> model = new ArrayList<>();
            for (int x = -6; x <= 6; x++) {
                for (int z = -6; z <= 6; z++) {
                    if (Math.hypot(x, z) > 6.3) continue;
                    Box ground = box(PICTURE, x - 0.5, -0.5, z - 0.5, x + 0.5, -0.02, z + 0.5);
                    ground.picture = groundArt;
                    model.add(ground);
                }
            }
            model.addAll(altar(0, 0));
            for (double[] place : PLACES) model.addAll(pedestal(place[0], place[1]));
            double lift = called ? 0.45 : 0;
            Box heart = box(PICTURE, -0.24, 1.12 + lift, -0.24, 0.24, 1.6 + lift, 0.24).turn(new double[] {0, 1.36, 0}, 0, 0.5, 0);
            heart.picture = heartArt;
            model.add(heart);
            for (int i = 1; i < 8; i += 2) { // Nexium blocks on the corners, nether stars between them
                Box block = box(PICTURE, PLACES[i][0] - 0.19, 0.95 + lift / 2, PLACES[i][1] - 0.19, PLACES[i][0] + 0.19, 1.33 + lift / 2,
                        PLACES[i][1] + 0.19).turn(new double[] {PLACES[i][0], 1, PLACES[i][1]}, 0, 0.6, 0);
                block.picture = nexiumArt;
                model.add(block);
            }
            if (called) {
                for (int i = 0; i < PLACES.length; i++) {
                    double long_ = Math.hypot(PLACES[i][0], PLACES[i][1]);
                    double turn = -Math.atan2(PLACES[i][1], PLACES[i][0]);
                    model.add(box(BEAM, 0.5, 0.0, -0.04, long_ - 0.36, 0.04, 0.04).turn(new double[] {0, 0, 0}, 0, turn, 0));
                }
                model.add(box(BEAM, -0.06, 2.1, -0.06, 0.06, 5.0, 0.06));
            }
            View view = View.of(12, 36, new double[] {0, 0.6, 0}, 50, cellW / 2.0, top / 2.0 + 30);
            BufferedImage picture = render(model, view, cellW - 8, top - 8, 32, false);
            Graphics2D p = picture.createGraphics();
            p.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            for (int i = 0; i < 8; i += 2) {
                double[] at = view.screen(PLACES[i][0], 1.22 + lift / 2, PLACES[i][1]);
                p.drawImage(starArt, (int) at[0] - 16, (int) at[1] - 16, 32, 32, null);
            }
            for (int i = 8; i < PLACES.length; i++) {
                double[] at = view.screen(PLACES[i][0], 1.3 + lift / 2, PLACES[i][1]);
                p.drawImage(chapterStar(i - 8, 16), (int) at[0] - 24, (int) at[1] - 24, 48, 48, null);
            }
            p.dispose();
            g.drawImage(picture, side * cellW + 4, 4, null);
            caption(g, called ? "lit: the titan is called" : "the offerings set out", side * cellW, cellW, 14, Color.WHITE);
        }
        for (int i = 0; i < SIZES.length; i++) {
            int d = SIZES[i];
            View altarView = View.of(30, 30, new double[] {0, 0.5, 0}, 210, third / 2.0 - 90, bottom / 2.0 + 20);
            g.drawImage(render(altar(0, 0), altarView, third - 8, bottom - 8, d, false), i * third + 4, top + 4, null);
            View postView = View.of(30, 30, new double[] {0, 0.45, 0}, 210, third / 2.0 + 120, bottom / 2.0 + 25);
            g.drawImage(render(pedestal(0, 0), postView, third - 8, bottom - 8, d, false), i * third + 4, top + 4, null);
            caption(g, "altar and pedestal " + d + " x " + d, i * third, third, top + 14, Color.WHITE);
        }
        g.setColor(new Color(0x6B5AA8));
        g.fillRect(8, top, cellW * 2 - 16, 2);
        g.fillRect(cellW, 8, 2, top - 16);
        g.fillRect(third, top + 8, 2, bottom - 16);
        g.fillRect(third * 2, top + 8, 2, bottom - 16);
        g.dispose();
        save(img, "altar.png");
    }

    // ---------------------------------------------------------------- the arena

    static final int FLOOR = 0, PALE = 1, SIGN = 2, WALL = 3, SPIKE = 4;

    static long key(int x, int y, int z) {
        return (long) (x + 128) << 16 | (long) (y + 128) << 8 | (z + 128);
    }

    static Map<Long, int[]> arena() {
        Map<Long, int[]> cubes = new LinkedHashMap<>();
        Random r = new Random(41);
        int radius = 17;
        for (int x = -radius - 1; x <= radius; x++) {
            for (int z = -radius - 1; z <= radius; z++) {
                double cx = x + 0.5, cz = z + 0.5, out = Math.hypot(cx, cz), turn = Math.atan2(cz, cx);
                if (out > radius + noise(turn * 4, 0, 0, 71) * 1.4 - 0.7) continue;
                int mat = noise(x * 0.3, 0, z * 0.3, 72) > 0.55 ? PALE : FLOOR;
                boolean ring = Math.abs(out - 6) < 0.55 || Math.abs(out - 11.5) < 0.55 && Math.floorMod((int) Math.floor(turn * 8), 3) != 0;
                boolean spoke = out > 6 && out < 8.6 && Math.abs(Math.sin(turn * 4)) * out < 0.6;
                if (ring || spoke) mat = SIGN;
                put(cubes, x, -1, z, mat, r);
                int under = 1 + (int) ((radius - out) * 0.5 * (0.35 + noise(x * 0.25, 0, z * 0.25, 73)));
                for (int y = 2; y <= under + 1; y++) put(cubes, x, -y, z, FLOOR, r);
                if (out > radius - 2.1) { // a broken wall around the edge
                    int high = (int) Math.max(0, noise(x * 0.45, 0, z * 0.45, 74) * 6 - 1.6);
                    for (int y = 0; y < high; y++) put(cubes, x, y, z, WALL, r);
                }
            }
        }
        for (int sx = -1; sx <= 1; sx += 2) { // four standing stones to hide behind
            for (int sz = -1; sz <= 1; sz += 2) {
                int px = sx * 8 - 1, pz = sz * 8 - 1, high = sx == sz ? 5 : 4;
                for (int x = px; x < px + 2; x++) {
                    for (int z = pz; z < pz + 2; z++) {
                        for (int y = 0; y < high - (x == px && z == pz ? 1 : 0); y++) put(cubes, x, y, z, WALL, r);
                    }
                }
                put(cubes, px + 1, high, pz + 1, SPIKE, r);
                put(cubes, px + 1, high + 1, pz + 1, SPIKE, r);
            }
        }
        double[][] drifting = {{-20, 3, 4, 2.4}, {-17, -2, 15, 1.5}, {3, 5, -23, 2.0}, {16, 2, -14, 1.6}, {22, -3, 2, 2.2},
                {-19, 2, -6, 1.4}, {13, -2, 14, 1.8}};
        for (double[] rock : drifting) {
            int size = (int) Math.ceil(rock[3]);
            for (int x = -size; x <= size; x++) {
                for (int y = -size; y <= size; y++) {
                    for (int z = -size; z <= size; z++) {
                        if (Math.sqrt(x * x + y * y * 1.8 + z * z) > rock[3] * (0.6 + hash(x, y, z, 75) * 0.6)) continue;
                        put(cubes, (int) rock[0] + x, (int) rock[1] + y, (int) rock[2] + z, hash(x, y, z, 76) < 0.06 ? SPIKE : WALL, r);
                    }
                }
            }
        }
        return cubes;
    }

    static void put(Map<Long, int[]> cubes, int x, int y, int z, int mat, Random r) {
        cubes.put(key(x, y, z), new int[] {x, y, z, mat, r.nextInt(4)});
    }

    static BufferedImage tile(int mat, int variant, double light) {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < 16; i++) {
            for (int j = 0; j < 16; j++) {
                double x = variant * 5 + mat * 11 + (i + 0.5) / 16, y = variant * 3 + (j + 0.5) / 16;
                int argb = rock(x, y, 0.5, 16, mat == FLOOR || mat == SIGN ? DEEP : STONE, false, mat == WALL ? 0.72 : 1);
                if (mat == PALE) argb = rock(x, y, 0.5, 16, new int[] {DEEP[1], DEEP[2], DEEP[3], DEEP[4], DEEP[5], STONE[3]}, false, 1);
                if (mat == SPIKE) argb = glows(ramp(TEALS, noise(x * 9, y * 3, 0, 31) * 3.4));
                double middle = Math.max(Math.abs(i - 7.5), Math.abs(j - 7.5));
                if (mat == SIGN && middle < 6) argb = glows(middle < 3 ? 0x2FD6CF : 0x14655F);
                img.setRGB(i, j, 0xFF000000 | (argb >>> 24 == 0xFE ? argb & 0xFFFFFF : shade(argb & 0xFFFFFF, light)));
            }
        }
        return img;
    }

    /** The voxels of the arena, painted from the farthest to the nearest. */
    static void cubes(Graphics2D g, View view, List<int[]> list, Map<Long, int[]> all, Map<String, BufferedImage> tiles) {
        list.sort((a, b) -> Double.compare(view.depth(b[0], b[1], b[2]), view.depth(a[0], a[1], a[2])));
        for (int[] c : list) {
            int x = c[0], y = c[1], z = c[2];
            for (int face = 0; face < 3; face++) {
                if (all.containsKey(key(x + (face == 2 ? 1 : 0), y + (face == 0 ? 1 : 0), z + (face == 1 ? 1 : 0)))) continue;
                double light = face == 0 ? 1 : face == 1 ? 0.78 : 0.55;
                BufferedImage art = tiles.computeIfAbsent(c[3] + ":" + c[4] + ":" + face, k -> tile(c[3], c[4], light));
                double[] origin = face == 0 ? view.screen(x, y + 1, z) : face == 1 ? view.screen(x, y + 1, z + 1)
                        : view.screen(x + 1, y + 1, z + 1);
                double[] across = face == 0 || face == 1 ? view.screen(x + 1, y + 1, face == 0 ? z : z + 1) : view.screen(x + 1, y + 1, z);
                double[] down = face == 0 ? view.screen(x, y + 1, z + 1) : face == 1 ? view.screen(x, y, z + 1) : view.screen(x + 1, y, z + 1);
                g.drawImage(art, new AffineTransform((across[0] - origin[0]) * 1.03 / 16, (across[1] - origin[1]) * 1.03 / 16,
                        (down[0] - origin[0]) * 1.03 / 16, (down[1] - origin[1]) * 1.03 / 16, origin[0], origin[1]), null);
            }
        }
    }

    static void arenaSheet() throws IOException {
        int w = 1500, h = 960;
        BufferedImage img = sky(w, h, 23);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        View view = View.of(45, 34, new double[] {0, 0, 0}, 31, w / 2.0, h / 2.0 - 10);
        Map<Long, int[]> all = arena();
        Map<String, BufferedImage> tiles = new LinkedHashMap<>();
        List<int[]> far = new ArrayList<>(), under = new ArrayList<>(), behind = new ArrayList<>(), before = new ArrayList<>();
        for (int[] c : all.values()) {
            boolean platform = Math.hypot(c[0] + 0.5, c[2] + 0.5) < 19.5;
            boolean back = view.depth(c[0] + 0.5, 0, c[2] + 0.5) > 0;
            (!platform ? (back ? far : before) : c[1] < 0 ? under : back ? behind : before).add(c);
        }
        cubes(g, view, far, all, tiles);
        cubes(g, view, under, all, tiles);
        cubes(g, view, behind, all, tiles);
        // the titan is turned a little more towards us than the arena is
        View facing = View.of(18, 34, new double[] {0, 0, 0}, 31, w / 2.0, h / 2.0 - 10);
        g.drawImage(render(titan(IDLE), facing, w, h, 16, false), 0, 0, null);
        g.drawImage(render(person(5.5, 8.5), view, w, h, 16, false), 0, 0, null);
        cubes(g, view, before, all, tiles);
        caption(g, "the arena: a ring of rock on its own, with the titan in the middle", 0, w, 18, Color.WHITE);
        g.dispose();
        save(img, "arena.png");
    }

    static List<Box> arenaBlock(int n) {
        List<Box> list = new ArrayList<>();
        Box cube = box(n == 3 ? CRYSTAL : n == 1 ? ROCK : DARK, 0, 0, 0, 1, 1, 1);
        cube.veins = n == 1 ? 0.4 : 1;
        list.add(cube);
        if (n == 2) { // a piece of the ring of light
            Box rim = box(SHINE, 0.125, 1, 0.125, 0.875, 1.004, 0.875);
            rim.color = 0x14655F;
            Box middle = box(SHINE, 0.3125, 1.004, 0.3125, 0.6875, 1.008, 0.6875);
            middle.color = 0x2FD6CF;
            list.add(rim);
            list.add(middle);
        }
        return list;
    }

    /** The four blocks the arena is built of: floor, wall, a piece of the ring and the crystal on the standing stones. */
    static void arenaBlockSheet() throws IOException {
        int cell = 460, high = 500;
        BufferedImage img = sky(cell * 3, high, 27);
        Graphics2D g = img.createGraphics();
        for (int i = 0; i < SIZES.length; i++) {
            for (int n = 0; n < 4; n++) {
                View view = View.of(30, 30, new double[] {0.5, 0.5, 0.5}, 110, cell / 2.0 + (n % 2 == 0 ? -104 : 104),
                        high / 2.0 - 70 + (n / 2) * 200);
                g.drawImage(render(arenaBlock(n), view, cell - 8, high - 8, SIZES[i], false), i * cell + 4, 4, null);
            }
            caption(g, "arena blocks " + SIZES[i] + " x " + SIZES[i], i * cell, cell, 14, Color.WHITE);
        }
        g.setColor(new Color(0x6B5AA8));
        for (int i = 1; i < 3; i++) g.fillRect(i * cell, 8, 2, high - 16);
        g.dispose();
        save(img, "arena-blocks.png");
    }

    // ---------------------------------------------------------------- the trophy

    /** The titan in little, on a plinth: one block. */
    static List<Box> trophy() {
        List<Box> list = new ArrayList<>();
        double u = 1 / 16.0;
        list.add(box(DARK, 2 * u, 0, 2 * u, 14 * u, 3 * u, 14 * u));
        list.add(box(GOLD, 4.5 * u, 0.7 * u, 14 * u, 11.5 * u, 2.3 * u, 14.4 * u));
        for (int s = -1; s <= 1; s += 2) {
            double m = 8 * u;
            list.add(box(ROCK, m + s * u, 3 * u, 6.5 * u, m + s * 3 * u, 6 * u, 9.5 * u));
            list.add(box(GOLD, m + s * 4.6 * u, 3 * u, 12.6 * u, m + s * 6 * u, 3.8 * u, 14 * u));
            list.add(box(ROCK, m + s * 3.5 * u, 8.5 * u, 6 * u, m + s * 6 * u, 11.5 * u, 10 * u));
            list.add(box(DARK, m + s * 4 * u, 6.5 * u, 7 * u, m + s * 5.5 * u, 8.5 * u, 9 * u));
            list.add(box(ROCK, m + s * 3.5 * u, 3 * u, 6.5 * u, m + s * 6 * u, 6.5 * u, 10 * u));
            list.add(box(EYE, m + s * 0.4 * u, 12.2 * u, 10.9 * u, m + s * 1.3 * u, 12.8 * u, 11.1 * u));
            list.add(box(CRYSTAL, m + s * 4.2 * u, 11.5 * u, 7 * u, m + s * 5.2 * u, 14 * u, 8 * u));
        }
        list.add(box(DARK, 6 * u, 5.5 * u, 6.5 * u, 10 * u, 7 * u, 9.5 * u));
        list.add(box(ROCK, 4.5 * u, 7 * u, 6 * u, 11.5 * u, 11 * u, 10 * u));
        Box heart = box(SHINE, 7 * u, 8 * u, 10 * u, 9 * u, 10 * u, 10.5 * u);
        Box rays = box(SHINE, 7.6 * u, 7.1 * u, 10 * u, 8.4 * u, 10.9 * u, 10.3 * u);
        heart.color = 0xFFF2B0;
        rays.color = 0xFFD24A;
        list.add(heart);
        list.add(rays);
        list.add(box(ROCK, 6.25 * u, 11 * u, 7.5 * u, 9.75 * u, 14 * u, 11 * u));
        list.add(box(CRYSTAL, 7.3 * u, 11 * u, 5 * u, 8.4 * u, 15.5 * u, 6.2 * u));
        for (Box b : list) {
            b.grain = 3;
            b.veins = 0.78;
            if (b.mat == ROCK) b.tone = 1.5;
            if (b.mat == DARK && b.from[1] > 0) b.tone = 1.25;
        }
        return list;
    }

    static void trophySheet() throws IOException {
        int cell = 420, high = 480;
        BufferedImage img = sky(cell * 3, high, 31);
        Graphics2D g = img.createGraphics();
        for (int i = 0; i < SIZES.length; i++) {
            View view = View.of(30, 26, new double[] {0.5, 0.48, 0.5}, 290, cell / 2.0, high / 2.0 + 20);
            g.drawImage(render(trophy(), view, cell - 8, high - 8, SIZES[i], false), i * cell + 4, 4, null);
            caption(g, "trophy " + SIZES[i] + " x " + SIZES[i], i * cell, cell, 14, Color.WHITE);
        }
        g.setColor(new Color(0x6B5AA8));
        for (int i = 1; i < 3; i++) g.fillRect(i * cell, 8, 2, high - 16);
        g.dispose();
        save(img, "trophy.png");
    }
}
