import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

/**
 * The title screen at 16, 32 and 64, drawn into docs/previews; the approved size (32) is also saved as the layers the mod draws.
 * It is laid out on 640 by 360 units, and the size sets how many art pixels a unit gets: a half, one or two.
 * The sky, planet, island and logo are separate layers, so the screen can move them apart.
 * Run: java tools/GenTitlePreviews.java &lt;minecraft-client.jar&gt;
 */
public class GenTitlePreviews {
    static final int W = 640, H = 360;
    static final int INK = 0x140D2E, TEAL = 0x2FD6CF, PEACH = 0xFFB38A, MAGENTA = 0xC94FB0, WHITE = 0xF4EFFF, GREY = 0x8A84A8;
    static int size;
    static double k; // art pixels per unit
    static BufferedImage font, log, logTop, leaves;

    public static void main(String[] args) throws IOException {
        try (ZipFile minecraft = new ZipFile(args[0]);
                InputStream in = minecraft.getInputStream(minecraft.getEntry("assets/minecraft/textures/font/ascii.png"))) {
            font = ImageIO.read(in);
        }
        log = modTexture("star_log");
        logTop = modTexture("star_log_top");
        leaves = modTexture("star_leaves");
        for (int s : new int[] {16, 32, 64}) {
            size = s;
            k = s / 32.0;
            BufferedImage out = new BufferedImage(W * 2, H * 2, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = out.createGraphics();
            for (BufferedImage layer : new BufferedImage[] {sky(0, 0), planet(), island(), logo(), words()}) {
                g.drawImage(layer, 0, 0, W * 2, H * 2, null); // hard pixel edges, as the game draws it at GUI scale 2
            }
            g.dispose();
            ImageIO.write(out, "png", new File("docs/previews/title-screen-" + s + ".png"));
        }
        modArt();
    }

    /**
     * The layers the mod's title screen draws. The sky is twice as wide and tall as the layout, so that it still covers a window of an
     * odd shape and has room to drift. The bounds printed here are the ones StarseedTitleScreen keeps clear of the buttons.
     */
    static void modArt() throws IOException {
        size = 32;
        k = 1;
        File out = new File("src/main/resources/assets/starseed_skies/textures/gui/title");
        out.mkdirs();
        ImageIO.write(sky(W / 2.0, H / 2.0), "png", new File(out, "sky.png"));
        String[] names = {"planet", "island", "logo"};
        BufferedImage[] layers = {planet(), island(), logo()};
        for (int n = 0; n < names.length; n++) {
            ImageIO.write(layers[n], "png", new File(out, names[n] + ".png"));
            int left = W, top = H, right = 0, bottom = 0;
            for (int y = 0; y < H; y++) {
                for (int x = 0; x < W; x++) {
                    if ((layers[n].getRGB(x, y) >>> 24) < 200) continue; // soft glows do not count
                    left = Math.min(left, x);
                    top = Math.min(top, y);
                    right = Math.max(right, x + 1);
                    bottom = Math.max(bottom, y + 1);
                }
            }
            System.out.println(names[n] + ": x " + left + " to " + right + ", y " + top + " to " + bottom);
        }
    }

    static BufferedImage modTexture(String name) throws IOException {
        return ImageIO.read(new File("src/main/resources/assets/starseed_skies/textures/block/" + name + ".png"));
    }

    static BufferedImage layer() {
        return new BufferedImage((int) (W * k), (int) (H * k), BufferedImage.TYPE_INT_ARGB);
    }

    // ---------------------------------------------------------------- sky

    /** The nebula over the layout, and {@code mx} by {@code my} units beyond it on every side. */
    static BufferedImage sky(double mx, double my) {
        double[][] clouds = { // x, y, radius, colour, strength
                {60, 250, 190, 0x7A2A8C, 0.75}, {575, 60, 220, 0x2C2A8C, 0.8}, {480, 310, 160, 0xD9557F, 0.55},
                {330, 100, 230, 0x3A2A80, 0.6}, {170, 30, 160, 0x1D6F86, 0.6}, {610, 230, 130, 0x8E3A8C, 0.55},
                {130, 320, 120, 0x1D6F86, 0.5}};
        BufferedImage img = new BufferedImage((int) ((W + 2 * mx) * k), (int) ((H + 2 * my) * k), BufferedImage.TYPE_INT_ARGB);
        for (int j = 0; j < img.getHeight(); j++) {
            for (int i = 0; i < img.getWidth(); i++) {
                double x = (i + 0.5) / k - mx, y = (j + 0.5) / k - my;
                // Pushing each point about by noise turns round glows into wisps
                double wx = x + (fbm(x, y, 70, 1) - 0.5) * 130, wy = y + (fbm(x, y, 70, 2) - 0.5) * 130;
                int colour = 0x0E0824;
                for (double[] c : clouds) {
                    double d = Math.hypot(wx - c[0], wy - c[1]) / c[2];
                    if (d >= 1) continue;
                    double wisp = 0.25 + 1.5 * fbm(wx, wy, 38, 3);
                    colour = mix(colour, (int) c[3], (1 - d) * (1 - d) * c[4] * wisp);
                }
                colour = mix(colour, 0x070414, Math.max(0, fbm(wx, wy, 90, 4) - 0.55) * 2.2); // dark lanes
                img.setRGB(i, j, 0xFF000000 | dither(colour, i, j, 9));
            }
        }
        stars(img, new Random(11), 560, mx, my, -1);
        if (mx > 0) stars(img, new Random(12), 1700, mx, my, 1); // the same spread of stars out beyond the layout
        return img;
    }

    /** Scatters stars over the layout ({@code beyond} below 0) or only outside it. */
    static void stars(BufferedImage img, Random random, int count, double mx, double my, int beyond) {
        for (int n = 0; n < count; n++) {
            double x = random.nextDouble() * (W + (beyond > 0 ? 2 * mx : 0)) - (beyond > 0 ? mx : 0);
            double y = random.nextDouble() * (H + (beyond > 0 ? 2 * my : 0)) - (beyond > 0 ? my : 0);
            double bright = 0.25 + 0.75 * Math.pow(random.nextDouble(), 2);
            int tint = random.nextInt(9) == 0 ? PEACH : random.nextInt(8) == 0 ? TEAL : 0xEBE6FF;
            if (beyond > 0 && x >= 0 && x < W && y >= 0 && y < H) continue;
            int i = (int) ((x + mx) * k), j = (int) ((y + my) * k);
            blend(img, i, j, tint, bright);
            if (n % 17 != 0 || size == 16) continue;
            int arm = (int) Math.round(2 * k);
            for (int a = 1; a <= arm; a++) {
                double fade = 0.75 * (1 - (a - 1.0) / arm);
                for (int[] dir : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) blend(img, i + dir[0] * a, j + dir[1] * a, tint, fade);
            }
        }
    }

    // ---------------------------------------------------------------- planet

    static BufferedImage planet() {
        BufferedImage img = layer();
        double cx = 548, cy = 236, r = 46, tilt = Math.toRadians(-22);
        int[] ramp = {0x2A1650, 0x4E2468, 0x7E3A86, 0xB84F94, 0xE9789B, 0xFFB38A, 0xFFE3C4};
        for (int j = (int) ((cy - 90) * k); j < (cy + 90) * k; j++) {
            for (int i = (int) ((cx - 105) * k); i < Math.min(img.getWidth(), (cx + 105) * k); i++) {
                double dx = (i + 0.5) / k - cx, dy = (j + 0.5) / k - cy, d = Math.hypot(dx, dy);
                double u = dx * Math.cos(tilt) + dy * Math.sin(tilt), v = -dx * Math.sin(tilt) + dy * Math.cos(tilt);
                double e = Math.hypot(u / 88, v / 23);
                if (d > r && d < r * 1.7) blend(img, i, j, MAGENTA, 0.22 * Math.pow(1 - (d - r) / (r * 0.7), 2));
                if (d <= r) {
                    double nz = Math.sqrt(Math.max(0, 1 - d * d / (r * r)));
                    double lit = (-0.55 * dx / r - 0.6 * dy / r + 0.58 * nz);
                    double band = Math.sin(v / r * 11 + fbm(u, v * 3, 22, 7) * 5) * 0.09 + (fbm(u, v * 4, 9, 8) - 0.5) * 0.18;
                    double tone = Math.max(0, Math.min(0.999, 0.18 + 0.72 * Math.max(0, lit) + band));
                    double step = tone * (ramp.length - 1) + bayer(i, j) * 0.8;
                    int colour = ramp[(int) Math.max(0, Math.min(ramp.length - 1, Math.round(step)))];
                    if (d > r - 1.6 && lit < 0.1) colour = mix(colour, TEAL, 0.35); // light off the ring on the dark limb
                    img.setRGB(i, j, 0xFF000000 | colour);
                }
                boolean ring = e > 0.72 && e < 1.05 && !(e > 0.80 && e < 0.83) && !(e > 0.955 && e < 0.975);
                if (!ring || (d <= r && v < 0)) continue; // the far side of the ring is behind the planet
                double grain = fbm(e * 400, 0, 6, 9);
                int colour = mix(0x147C7A, e > 0.83 && e < 0.955 ? 0xB4FBF4 : TEAL, grain);
                blend(img, i, j, colour, e < 0.80 ? 0.55 : 0.9);
            }
        }
        return img;
    }

    // ---------------------------------------------------------------- island

    static final int GRASS = 0, TUFF = 1, DIRT = 2, DEEPSLATE = 3, LOG = 4, LEAVES = 5, CHEST = 6;

    record Box(double x0, double y0, double z0, double x1, double y1, double z1, int kind) {}

    static void cube(List<Box> boxes, int x, int y, int z, int kind) {
        boxes.add(new Box(x, y, z, x + 1, y + 1, z + 1, kind));
    }

    /** The starting island as Island.java builds it, with its chest and a grown Starwood, and a few loose rocks. */
    static List<Box> boxes() {
        List<Box> boxes = new ArrayList<>();
        int[] radius = {3, 3, 2, 1, 0};
        for (int depth = 0; depth < radius.length; depth++) {
            int r = radius[depth];
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    if (x * x + z * z > r * r + 1) continue;
                    int kind = depth == 0 ? x * x + z * z <= 4 ? GRASS : TUFF : depth == 1 ? x * x + z * z <= 2 ? DIRT : TUFF : DEEPSLATE;
                    cube(boxes, x, -depth, z, kind);
                }
            }
        }
        boxes.add(new Box(-1.94, 1, 0.06, -1.06, 1.88, 0.94, CHEST));
        int tx = 1, tz = -1;
        for (int y = 1; y <= 5; y++) cube(boxes, tx, y, tz, LOG);
        for (int y = 4; y <= 7; y++) {
            int r = y <= 5 ? 2 : 1;
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    boolean corner = Math.abs(x) == r && Math.abs(z) == r;
                    boolean front = y == 4 && x + z >= 3; // cut back so the trunk shows
                    if (front || corner && (y >= 6 || (x + z + y) % 3 == 0) || x == 0 && z == 0 && y <= 5) continue;
                    cube(boxes, tx + x, y, tz + z, LEAVES);
                }
            }
        }
        for (double[] rock : new double[][] {{4.9, -2.6, 0.2, 0.7}, {3.4, -3.8, 1.6, 0.4}, {-4.6, -1.4, 1.0, 0.5}, {-3.6, -3.4, 2.4, 0.3}}) {
            boxes.add(new Box(rock[0], rock[1], rock[2], rock[0] + rock[3], rock[1] + rock[3], rock[2] + rock[3], TUFF));
        }
        return boxes;
    }

    static BufferedImage island() {
        BufferedImage img = layer();
        List<Box> boxes = boxes();
        double ox = 106, oy = 262, scale = 14.5, pitch = Math.toRadians(30);
        double flat = Math.cos(pitch) / Math.sqrt(2), s = Math.sqrt(0.5);
        double[] forward = {-flat, -Math.sin(pitch), -flat};
        double[] right = {s, 0, -s};
        double[] up = {-s * Math.sin(pitch), Math.cos(pitch), -s * Math.sin(pitch)};
        double[] centre = {0.5, 1, 0.5};
        for (int j = (int) (120 * k); j < img.getHeight(); j++) {
            for (int i = 0; i < (int) (220 * k); i++) {
                double dx = ((i + 0.5) / k - ox) / scale, dy = (oy - (j + 0.5) / k) / scale;
                double[] o = new double[3];
                for (int a = 0; a < 3; a++) o[a] = centre[a] + right[a] * dx + up[a] * dy - forward[a] * 60;
                double best = 1e9;
                for (Box box : boxes) {
                    double[] lo = {box.x0, box.y0, box.z0}, hi = {box.x1, box.y1, box.z1};
                    double enter = -1e9, exit = 1e9;
                    int face = 0;
                    for (int a = 0; a < 3; a++) {
                        double near = (hi[a] - o[a]) / forward[a], far = (lo[a] - o[a]) / forward[a];
                        if (near > enter) {
                            enter = near;
                            face = a;
                        }
                        exit = Math.min(exit, far);
                    }
                    if (enter > exit || enter >= best) continue;
                    double[] at = new double[3];
                    for (int a = 0; a < 3; a++) at[a] = (o[a] + forward[a] * enter - lo[a]) / (hi[a] - lo[a]);
                    double u = face == 0 ? 1 - at[2] : at[0], v = face == 1 ? at[2] : 1 - at[1];
                    int argb = surface(box, face, Math.max(0, Math.min(0.999, u)), Math.max(0, Math.min(0.999, v)));
                    if ((argb >>> 24) == 0) continue;
                    best = enter;
                    // Top faces catch the light; the sides fall off towards the night colour
                    img.setRGB(i, j, 0xFF000000 | (face == 1 ? argb & 0xFFFFFF : mix(argb & 0xFFFFFF, 0x160C34, face == 2 ? 0.24 : 0.46)));
                }
            }
        }
        outline(img, INK);
        return img;
    }

    /** One face of a block at (u, v). The ground is painted here; the tree wears the mod's own textures. */
    static int surface(Box box, int face, double u, double v) {
        int cells = size / 2; // texture pixels across a block: 8, 16 or 32
        int cu = (int) (u * cells), cv = (int) (v * cells);
        u = (cu + 0.5) / cells;
        v = (cv + 0.5) / cells;
        int seed = (int) (box.x0 * 31 + box.y0 * 17 + box.z0 * 7) + box.kind * 101;
        double n = noise(cu, cv, seed), fine = 32.0 / cells;
        double clump = noise((int) (cu * fine / 4), (int) (cv * fine / 4), seed + 3);
        switch (box.kind) {
            case LOG: {
                BufferedImage art = face == 1 ? logTop : log;
                return art.getRGB((int) (u * art.getWidth()), (int) (v * art.getHeight()));
            }
            case LEAVES:
                return leaves.getRGB((int) (u * leaves.getWidth()), (int) (v * leaves.getHeight()));
            case CHEST: {
                if (face != 1 && face == 2 && Math.abs(u - 0.5) < 0.09 && v > 0.22 && v < 0.52) return 0xFFE0DCEB;
                int wood = shade(0xB07A38, 0.9 + n * 0.2);
                if (u < 0.09 || u > 0.91 || v < 0.09 || v > 0.91) wood = 0x4A2F16;
                if (face != 1 && v > 0.3 && v < 0.4) wood = 0x2E1C0A;
                return 0xFF000000 | wood;
            }
            case GRASS:
                if (face == 1) return 0xFF000000 | shade(0x6DAE4C, 0.84 + n * 0.22 + clump * 0.14);
                if (v < 0.16 + noise(cu, 0, seed + 5) * 0.2) return 0xFF000000 | shade(0x5E9A42, 0.85 + n * 0.3);
                return 0xFF000000 | shade(0x8A5C3C, 0.8 + n * 0.3 + clump * 0.1);
            case DIRT:
                return 0xFF000000 | shade(n > 0.9 ? 0xA8846A : 0x8A5C3C, 0.8 + n * 0.25 + clump * 0.15);
            case TUFF:
                return 0xFF000000 | shade(n > 0.88 ? 0xA3A89A : n < 0.12 ? 0x55594F : 0x7C8076, 0.86 + n * 0.1 + clump * 0.2);
            default: {
                double streak = noise((int) (cu * fine / 6), (int) (cv * fine / 2), seed + 9);
                return 0xFF000000 | shade(0x55535F, 0.7 + streak * 0.45 + n * 0.15);
            }
        }
    }

    // ---------------------------------------------------------------- logo

    static final Map<Character, String[]> LETTERS = Map.of(
            'S', new String[] {".####", "#....", "#....", ".###.", "....#", "....#", "####."},
            'T', new String[] {"#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#.."},
            'A', new String[] {".###.", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"},
            'R', new String[] {"####.", "#...#", "#...#", "####.", "#.#..", "#..#.", "#...#"},
            'E', new String[] {"#####", "#....", "#....", "####.", "#....", "#....", "#####"},
            'D', new String[] {"####.", "#...#", "#...#", "#...#", "#...#", "#...#", "####."},
            'K', new String[] {"#...#", "#..#.", "#.#..", "##...", "#.#..", "#..#.", "#...#"},
            'I', new String[] {"#####", "..#..", "..#..", "..#..", "..#..", "..#..", "#####"});
    static final int CELL = 8, DEPTH = 6;

    static boolean filled(String[] rows, int x, int y) {
        return x >= 0 && x < 5 && y >= 0 && y < 7 && rows[y].charAt(x) == '#';
    }

    /** Whether a point, in letter cells, is part of the letter. Above 16 the corners are rounded and the steps made into slopes. */
    static boolean inLetter(String[] rows, double px, double py) {
        int x = (int) Math.floor(px), y = (int) Math.floor(py);
        boolean in = filled(rows, x, y);
        if (size == 16) return in;
        double fx = px - x, fy = py - y;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                double dx = sx < 0 ? fx : 1 - fx, dy = sy < 0 ? fy : 1 - fy; // distances from that corner's two edges
                boolean side = filled(rows, x + sx, y), end = filled(rows, x, y + sy), across = filled(rows, x + sx, y + sy);
                double round = 0.6;
                if (in && !side && !end && !across && dx < round && dy < round && Math.hypot(round - dx, round - dy) > round) return false;
                if (!in && side && end && !across && dx + dy < 1) return true;
            }
        }
        return in;
    }

    static BufferedImage logo() {
        BufferedImage img = layer();
        word(img, "STARSEED", 30);
        word(img, "SKIES", 98);
        if (size > 16) {
            for (double[] s : new double[][] {{138, 34, 9}, {509, 44, 6}, {205, 102, 6}, {437, 148, 9}}) sparkle(img, s[0], s[1], s[2]);
        }
        return img;
    }

    static void word(BufferedImage img, String word, int top) {
        int w = img.getWidth(), h = img.getHeight();
        double width = word.length() * 6 * CELL - CELL, left = 320 - width / 2;
        boolean[][] face = new boolean[h][w], solid = new boolean[h][w];
        int depth = (int) Math.round(DEPTH * k);
        for (int j = 0; j < h; j++) {
            for (int i = 0; i < w; i++) {
                double x = (i + 0.5) / k - left, y = (j + 0.5) / k - top;
                if (x < 0 || x >= width || y < 0 || y >= 7 * CELL) continue;
                int letter = (int) (x / (6 * CELL));
                face[j][i] = inLetter(LETTERS.get(word.charAt(letter)), x / CELL - letter * 6, y / CELL);
                if (!face[j][i]) continue;
                for (int d = 0; d <= depth && j + d < h; d++) solid[j + d][i] = true;
            }
        }
        int line = Math.max(1, (int) Math.round(1.5 * k)), bevel = Math.max(1, (int) Math.round(1.6 * k));
        for (int j = 0; j < h; j++) {
            for (int i = 0; i < w; i++) {
                if (face[j][i]) {
                    double x = (i + 0.5) / k - left, y = (j + 0.5) / k - top;
                    double t = x / width;
                    int colour = t < 0.5 ? mix(PEACH, MAGENTA, t * 2) : mix(MAGENTA, TEAL, (t - 0.5) * 2);
                    colour = mix(colour, y < 28 ? 0xFFFFFF : 0x2A1650, Math.abs(y - 28) / 28 * 0.22);
                    if (!at(face, i, j - bevel)) colour = mix(colour, 0xFFFFFF, 0.6);
                    else if (!at(face, i - bevel, j)) colour = mix(colour, 0xFFFFFF, 0.3);
                    else if (!at(face, i, j + bevel)) colour = mix(colour, 0x2A1650, 0.34);
                    else if (!at(face, i + bevel, j)) colour = mix(colour, 0x2A1650, 0.22);
                    else if (size == 64 && (!at(face, i, j - bevel - 2) || !at(face, i - bevel - 2, j))) colour = mix(colour, 0x2A1650, 0.14);
                    else if (size == 64 && noise(i, j, 71) > 0.985) colour = mix(colour, 0xFFFFFF, 0.7);
                    img.setRGB(i, j, 0xFF000000 | dither(colour, i, j, 12));
                } else if (solid[j][i]) {
                    int down = 1;
                    while (down < depth && !at(face, i, j - down)) down++;
                    img.setRGB(i, j, 0xFF000000 | (down > depth / 2 ? 0x341A52 : 0x55307A));
                } else {
                    search:
                    for (int oy = -line; oy <= line; oy++) {
                        for (int ox = -line; ox <= line; ox++) {
                            if (ox * ox + oy * oy <= line * line + 1 && at(solid, i + ox, j + oy)) {
                                img.setRGB(i, j, 0xFF000000 | INK);
                                break search;
                            }
                        }
                    }
                }
            }
        }
    }

    static boolean at(boolean[][] grid, int i, int j) {
        return j >= 0 && j < grid.length && i >= 0 && i < grid[0].length && grid[j][i];
    }

    static void sparkle(BufferedImage img, double x, double y, double r) {
        for (int j = (int) ((y - r) * k); j <= (y + r) * k; j++) {
            for (int i = (int) ((x - r) * k); i <= (x + r) * k; i++) {
                double e = Math.sqrt(Math.abs((i + 0.5) / k - x) / r) + Math.sqrt(Math.abs((j + 0.5) / k - y) / r);
                if (e < 1.05) blend(img, i, j, e < 0.7 ? 0xFFFFFF : 0xFFE9A8, e < 0.85 ? 1 : 0.65);
            }
        }
    }

    // ---------------------------------------------------------------- words and buttons, at the game's own size

    static BufferedImage words() {
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        centred(g, "everything grows from one seed", 320, 168, PEACH);
        button(g, 220, 188, 200, "New Starseed World", PEACH);
        button(g, 220, 212, 200, "Singleplayer", 0x6B5AA8);
        button(g, 220, 236, 200, "Multiplayer", 0x6B5AA8);
        button(g, 220, 266, 97, "Options...", 0x6B5AA8);
        button(g, 323, 266, 97, "Quit Game", 0x6B5AA8);
        text(g, "Starseed Skies 0.1.0", 4, 348, GREY);
        String mojang = "Copyright Mojang AB. Do not distribute!";
        text(g, mojang, W - 4 - width(mojang), 348, GREY);
        g.dispose();
        return img;
    }

    static void button(Graphics2D g, int x, int y, int w, String label, int edge) {
        g.setColor(new Color(16, 10, 38, 225));
        g.fillRect(x, y, w, 20);
        g.setColor(new Color(edge));
        g.drawRect(x, y, w - 1, 19);
        g.setColor(new Color(47, 214, 207, 120));
        g.drawLine(x + 2, y + 1, x + w - 3, y + 1);
        centred(g, label, x + w / 2, y + 6, WHITE);
    }

    static int glyph(char c) {
        if (c == ' ') return 3;
        int width = 0;
        for (int x = 0; x < 8; x++) {
            for (int y = 0; y < 8; y++) if ((font.getRGB(c % 16 * 8 + x, c / 16 * 8 + y) >>> 24) != 0) width = x + 1;
        }
        return width;
    }

    static int width(String s) {
        int w = 0;
        for (char c : s.toCharArray()) w += glyph(c) + 1;
        return w;
    }

    static void centred(Graphics2D g, String s, int x, int y, int colour) {
        text(g, s, x - width(s) / 2, y, colour);
    }

    /** Text in Minecraft's own font, with its drop shadow. */
    static void text(Graphics2D g, String s, int x, int y, int colour) {
        for (int pass = 0; pass < 2; pass++) {
            int cx = x + 1 - pass, cy = y + 1 - pass;
            g.setColor(pass == 0 ? new Color(0, 0, 0, 170) : new Color(colour));
            for (char c : s.toCharArray()) {
                for (int gx = 0; gx < 8; gx++) {
                    for (int gy = 0; gy < 8; gy++) {
                        if (c != ' ' && (font.getRGB(c % 16 * 8 + gx, c / 16 * 8 + gy) >>> 24) != 0) g.fillRect(cx + gx, cy + gy, 1, 1);
                    }
                }
                cx += glyph(c) + 1;
            }
        }
    }

    // ---------------------------------------------------------------- colour and noise

    static int mix(int a, int b, double t) {
        t = Math.max(0, Math.min(1, t));
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            out |= (int) ((a >> shift & 255) * (1 - t) + (b >> shift & 255) * t) << shift;
        }
        return out;
    }

    static int shade(int colour, double f) {
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) out |= (int) Math.min(255, (colour >> shift & 255) * f) << shift;
        return out;
    }

    /** Lays a colour over a pixel; over nothing it stays see-through by the same amount. */
    static void blend(BufferedImage img, int i, int j, int colour, double alpha) {
        if (i < 0 || j < 0 || i >= img.getWidth() || j >= img.getHeight()) return;
        int under = img.getRGB(i, j);
        double a = Math.max(0, Math.min(1, alpha)), b = (under >>> 24) / 255.0, out = a + b * (1 - a);
        if (out <= 0) return;
        img.setRGB(i, j, (int) Math.round(out * 255) << 24 | mix(under & 0xFFFFFF, colour, a / out));
    }

    static final int[][] BAYER = {{0, 8, 2, 10}, {12, 4, 14, 6}, {3, 11, 1, 9}, {15, 7, 13, 5}};

    static double bayer(int i, int j) {
        return (BAYER[j & 3][i & 3] + 0.5) / 16 - 0.5;
    }

    /** Snaps a colour to steps, mixing neighbouring steps in a fixed pattern, so gradients look like pixel art. */
    static int dither(int colour, int i, int j, int step) {
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            long v = Math.round((double) (colour >> shift & 255) / step + bayer(i, j)) * step;
            out |= (int) Math.max(0, Math.min(255, v)) << shift;
        }
        return out;
    }

    static void outline(BufferedImage img, int colour) {
        List<int[]> edge = new ArrayList<>();
        for (int j = 0; j < img.getHeight(); j++) {
            for (int i = 0; i < img.getWidth(); i++) {
                if ((img.getRGB(i, j) >>> 24) != 0) continue;
                for (int[] n : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    int x = i + n[0], y = j + n[1];
                    if (x >= 0 && y >= 0 && x < img.getWidth() && y < img.getHeight() && (img.getRGB(x, y) >>> 24) != 0) {
                        edge.add(new int[] {i, j});
                        break;
                    }
                }
            }
        }
        for (int[] p : edge) img.setRGB(p[0], p[1], 0xFF000000 | colour);
    }

    static double noise(int x, int y, int seed) {
        int h = x * 374761393 + y * 668265263 + seed * 1274126177;
        h = (h ^ (h >>> 13)) * 1103515245;
        return ((h ^ (h >>> 16)) & 0xFFFF) / 65536.0;
    }

    /** Smooth noise in units, so every size shows the same shapes. */
    static double smooth(double x, double y, int seed) {
        int x0 = (int) Math.floor(x), y0 = (int) Math.floor(y);
        double fx = x - x0, fy = y - y0;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        double top = noise(x0, y0, seed) * (1 - fx) + noise(x0 + 1, y0, seed) * fx;
        double bottom = noise(x0, y0 + 1, seed) * (1 - fx) + noise(x0 + 1, y0 + 1, seed) * fx;
        return top * (1 - fy) + bottom * fy;
    }

    static double fbm(double x, double y, double scale, int seed) {
        double sum = 0, weight = 0.5;
        for (int octave = 0; octave < 4; octave++) {
            sum += weight * smooth(x / scale, y / scale, seed * 10 + octave);
            scale /= 2;
            weight /= 2;
        }
        return sum / 0.9375;
    }
}
