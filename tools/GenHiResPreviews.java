import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.Random;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

/**
 * Proposed textures at more than one size, drawn into docs/previews/hires for approval. Not part of the mod.
 * Shapes are described on a 64 by 64 grid and sampled at whatever size is asked for.
 * Run: java tools/GenHiResPreviews.java &lt;minecraft-client.jar&gt;
 */
public class GenHiResPreviews {
    static final File OUT = new File("docs/previews/hires");
    static final String[] ITEMS = {"wooden_crook", "stone_crook", "wooden_hammer", "stone_hammer", "string_mesh"};
    static final int[] SIZES = {32, 64};
    static BufferedImage font;

    // Each material runs from its outline colour to its highlight
    static final int[] SHAFT = {0x241509, 0x4A2F16, 0x684321, 0x87592D, 0xA87840, 0xC89A5C};
    static final int[] TIMBER = {0x2E1C0A, 0x5A3A1A, 0x7E552A, 0xA0733E, 0xC29255, 0xE4BA7C};
    static final int[] STONE = {0x1E2233, 0x3F4560, 0x5B627C, 0x7A8199, 0x9DA4BA, 0xC7CEE0};
    static final int[] TEAL = {0x062E33, 0x0E5358, 0x147C7A, 0x20AAA2, 0x45D9D0, 0xB4FBF4};
    static final int[] STRING = {0x4A4668, 0x6E6A8E, 0x9994B6, 0xC3BEDA, 0xE7E3F5, 0xFFFFFF};

    static int size;
    static int[][][] material; // palette of the pixel, or null where nothing was painted
    static double[][] light; // 0 darkest to 1 brightest
    static boolean[][] edged; // whether the pixel gets an outline around it

    public static void main(String[] args) throws IOException {
        try (ZipFile minecraft = new ZipFile(args[0]);
                InputStream in = minecraft.getInputStream(minecraft.getEntry("assets/minecraft/textures/font/ascii.png"))) {
            font = ImageIO.read(in);
        }
        OUT.mkdirs();
        for (int s : SIZES) {
            for (String item : ITEMS) {
                size = s;
                material = new int[s][s][];
                light = new double[s][s];
                edged = new boolean[s][s];
                if (item.endsWith("crook")) crook(item.startsWith("stone"));
                else if (item.endsWith("hammer")) hammer(item.startsWith("stone"));
                else mesh();
                ImageIO.write(render(), "png", new File(OUT, item + "_" + s + ".png"));
            }
        }
        sheet();
        others();
        sieve(args[0]);
        chartArt(args[0]);
    }

    // ---------------------------------------------------------------- the star chart item and the reward marker

    static final String[] CHART_16 = {
        "................",
        ".oo..........oo.",
        "oggooooooooooggo",
        "oggWWWWWWWWWWggo",
        ".ooddddddddddoo.",
        "..onnnnnnnnnno..",
        "..onnnnnnnTnno..",
        "..onnnnnnTGTno..",
        "..onnnnnlnTnno..",
        "..onnTnlnnnnno..",
        "..onTtlnnnnnno..",
        "..onnTnnnnnNno..",
        ".ooWWWWWWWWWWoo.",
        "oggddddddddddggo",
        "oggooooooooooggo",
        ".oo..........oo."};

    static final String[] GIFT_16 = {
        "................",
        "...oo......oo...",
        "..oTTo....oTTo..",
        "..oTtTo..oTtTo..",
        "...oTtTooTtTo...",
        ".oooooottoooooo.",
        ".oGGGGGTtGGGGGo.",
        ".oggggGTtggggAo.",
        ".oooooooooooooo.",
        "..oGggGTtgggAo..",
        "..oGggGTtgggAo..",
        "..oGggGTtgggAo..",
        "..oGggGTtgggAo..",
        "..oAAAAttAAAAo..",
        "..oooooooooooo..",
        "................"};

    static BufferedImage drawn(String[] rows) {
        String keys = "oWdnNtTlgGA";
        int[] colours = {0x1A1030, 0xC29255, 0x5A3A1A, 0x1C1440, 0x3A2E7A, 0x2FD6CF, 0xB4FBF4, 0x1F7C80, 0xFFC977, 0xFFE9A8, 0xB86A38};
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            if (rows[y].length() != 16) throw new IllegalStateException("row " + y + ": " + rows[y]);
            for (int x = 0; x < 16; x++) {
                int key = keys.indexOf(rows[y].charAt(x));
                if (key >= 0) img.setRGB(x, y, 0xFF000000 | colours[key]);
            }
        }
        return img;
    }

    static final int[] NIGHT = {0x0E0822, 0x171036, 0x1C1440, 0x231A50, 0x2C2262, 0x3A2E7A};

    static void box(double x0, double y0, double x1, double y1, int[] palette, double tone) {
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                double x = at(px), y = at(py);
                if (x < x0 || x > x1 || y < y0 || y > y1) continue;
                double shade = tone + (noise(px, py, 91) - 0.5) * 0.12;
                if (x - x0 < 2.5 || y - y0 < 2.5) shade += 0.22;
                if (x1 - x < 2.5 || y1 - y < 2.5) shade -= 0.25;
                put(px, py, palette, shade, true);
            }
        }
    }

    static void starChart() {
        box(12, 13, 52, 51, NIGHT, 0.45);
        double[][] stars = {{20, 43}, {28, 33}, {39, 37}, {43, 23}};
        for (int i = 1; i < stars.length; i++) stroke(new double[][] {stars[i - 1], stars[i]}, 1.0, 1.0, TEAL, Grain.STONE, 5);
        star(20, 43, 6, TEAL);
        star(28, 33, 5, STRING);
        star(39, 37, 5, TEAL);
        star(43, 23, 10, GOLD);
        for (double[] p : new double[][] {{19, 22}, {31, 19}, {47, 44}, {16, 33}}) dot(p[0], p[1], 1.0, STRING, 0.7);
        for (double y : new double[] {11, 53}) {
            stroke(new double[][] {{9, y}, {55, y}}, 4.2, 4.2, TIMBER, Grain.WOOD, 47);
            disc(7, y, 5, GOLD);
            disc(57, y, 5, GOLD);
        }
    }

    static void gift() {
        leaf(21, 16, 0.5, 11, 6.5, TEAL);
        leaf(43, 16, -0.5, 11, 6.5, TEAL);
        box(11, 31, 53, 57, GOLD, 0.55);
        box(7, 21, 57, 32, GOLD, 0.68);
        box(27, 21, 37, 57, TEAL, 0.62);
        disc(32, 20, 4.5, TEAL);
    }

    /** The item big and in a slot, the marker big, and the marker on a star as it would look in a 1280 by 720 window. */
    static void chartArt(String jar) throws IOException {
        BufferedImage map;
        try (ZipFile minecraft = new ZipFile(jar);
                InputStream in = minecraft.getInputStream(minecraft.getEntry("assets/minecraft/textures/item/map.png"))) {
            map = ImageIO.read(in);
        }
        String[] names = {"star_chart", "reward_marker"};
        BufferedImage[][] art = new BufferedImage[3][2];
        art[0][0] = drawn(CHART_16);
        art[0][1] = drawn(GIFT_16);
        for (int i = 0; i < 2; i++) ImageIO.write(art[0][i], "png", new File("docs/previews/textures/" + names[i] + ".png"));
        for (int row = 1; row < 3; row++) {
            for (int i = 0; i < 2; i++) {
                size = SIZES[row - 1];
                material = new int[size][size][];
                light = new double[size][size];
                edged = new boolean[size][size];
                if (i == 0) starChart();
                else gift();
                art[row][i] = render();
                ImageIO.write(art[row][i], "png", new File(OUT, names[i] + "_" + size + ".png"));
            }
        }

        BufferedImage node = ImageIO.read(new File("docs/previews/gui/node_lit.png"));
        BufferedImage crook = ImageIO.read(new File("src/main/resources/assets/starseed_skies/textures/item/wooden_crook.png"));
        int left = 130, top = 40, cell = 300, cellH = 350;
        String[] heads = {"Star Chart item", "reward marker", "on a star, in game"};
        String[] labels = {"now", "16 x 16", "32 x 32", "64 x 64"};
        BufferedImage img = new BufferedImage(left + cell * 3, top + cellH * 4, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0x2B2640));
        g.fillRect(0, 0, img.getWidth(), img.getHeight());
        for (int col = 0; col < 3; col++) text(g, heads[col], left + col * cell + (cell - width(heads[col]) * 2) / 2, 14, Color.WHITE);
        for (int row = 0; row < 4; row++) {
            int y = top + row * cellH;
            g.setColor(new Color(0x4A4368));
            g.fillRect(8, y, img.getWidth() - 16, 2);
            text(g, labels[row], 14, y + 130, new Color(0x45D9D0));
            BufferedImage item = row == 0 ? map : art[row - 1][0];
            g.drawImage(item, left + 22, y + 8, 256, 256, null);
            g.setColor(new Color(0x373737));
            g.fillRect(left + 114, y + 270, 72, 72);
            g.setColor(new Color(0x8B8B8B));
            g.fillRect(left + 118, y + 274, 64, 64);
            g.drawImage(item, left + 118, y + 274, 64, 64, null);

            // Two screen pixels to a unit, as in the game, then enlarged three times
            BufferedImage star = new BufferedImage(96, 96, BufferedImage.TYPE_INT_ARGB);
            Graphics2D s = star.createGraphics();
            s.setColor(new Color(0x1A1236));
            s.fillRect(0, 0, 96, 96);
            s.drawImage(node, 16, 16, 64, 64, null);
            s.drawImage(crook, 32, 32, 32, 32, null);
            if (row == 0) {
                text(s, "!", 68, 20, new Color(0x3F351A));
                text(s, "!", 66, 18, new Color(0xFFD36B));
                text(g, "the ! sign", left + cell + 90, y + 130, Color.WHITE);
            } else {
                g.drawImage(art[row - 1][1], left + cell + 22, y + 8, 256, 256, null);
                s.drawImage(art[row - 1][1], 54, 10, 32, 32, null);
            }
            s.dispose();
            g.drawImage(star, left + cell * 2 + 6, y + 24, 288, 288, null);
        }
        g.dispose();
        ImageIO.write(img, "png", new File(OUT, "star-chart-item-three-sizes.png"));
    }

    // ---------------------------------------------------------------- the sieve block

    static final String[] SIEVE_PARTS = {"sieve_frame_top", "sieve_frame_side", "sieve_mesh"};

    static void sieve(String jar) throws IOException {
        BufferedImage[][] rows = new BufferedImage[4][3]; // Minecraft's stand-ins, then 16, 32 and 64
        try (ZipFile minecraft = new ZipFile(jar)) {
            String[] standIns = {"oak_planks", "oak_planks", "cobweb"};
            for (int i = 0; i < 3; i++) {
                String path = "assets/minecraft/textures/block/" + standIns[i] + ".png";
                try (InputStream in = minecraft.getInputStream(minecraft.getEntry(path))) {
                    rows[0][i] = ImageIO.read(in);
                }
            }
        }
        int[] sizes = {16, 32, 64};
        for (int row = 1; row < 4; row++) {
            for (int part = 0; part < 3; part++) {
                size = sizes[row - 1];
                material = new int[size][size][];
                light = new double[size][size];
                edged = new boolean[size][size];
                if (part == 0) frameTop();
                else if (part == 1) frameSide();
                else blockMesh();
                rows[row][part] = render();
                ImageIO.write(rows[row][part], "png", new File(OUT, SIEVE_PARTS[part] + "_" + size + ".png"));
            }
        }
        sieveSheet(rows);
    }

    /** Wood grain at a pixel, running across or down. Coordinates are in sixteenths of the block. */
    static double grain(double along, double across, int seed) {
        double k = size / 16.0;
        double tone = (noise((int) (along * k / 3), (int) (across * k), seed) - 0.5) * 0.22;
        if (size > 16) tone += 0.09 * Math.sin(across * 4 * 1.9 + Math.sin(along * 0.8 + seed) * 2.5);
        return tone;
    }

    /** The top of the rim: four mitred rails with a teal peg in each corner, like the string mesh item. */
    static void frameTop() {
        double k = size / 16.0;
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                double x = (px + 0.5) / k, y = (py + 0.5) / k;
                double ex = Math.min(x, 16 - x), ey = Math.min(y, 16 - y), outer = Math.min(ex, ey);
                if (outer > 2) { // never seen on the block; only break particles use it
                    put(px, py, TIMBER, 0.45 + grain(x, y, 71), false);
                    continue;
                }
                boolean horizontal = ey <= ex;
                boolean near = horizontal ? y < 8 : x < 8; // the top and left rails catch the light
                double tone = outer < 1 ? (near ? 0.82 : 0.28) : (near ? 0.5 : 0.66);
                if (size == 64 && outer > 0.5 && outer < 1.5) tone = near ? 0.66 : 0.5;
                tone += grain(horizontal ? x : y, horizontal ? y : x, 61);
                if (Math.abs(ex - ey) < 0.5 / k + 0.01) tone -= 0.3; // the mitre
                put(px, py, TIMBER, tone, false);
                if (size == 16) {
                    if (ex < 2 && ey < 2) put(px, py, TEAL, ex < 1 && ey < 1 ? (near ? 0.9 : 0.5) : 0.65, false);
                } else {
                    double dx = x - (x < 8 ? 1 : 15), dy = y - (y < 8 ? 1 : 15), d = Math.hypot(dx, dy);
                    if (d < 0.85) put(px, py, TEAL, d > 0.6 ? 0.1 : 0.65 - (dx + dy) * 0.55, false);
                }
            }
        }
    }

    /** What the sides show: the edge of the rim in rows 4 and 5, and the legs below it at either end. */
    static void frameSide() {
        double k = size / 16.0;
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                double x = (px + 0.5) / k, y = (py + 0.5) / k, ex = Math.min(x, 16 - x);
                if (y >= 4 && y < 6) { // the rim
                    double tone = (y < 5 ? 0.74 : 0.4) + grain(x, y, 63);
                    if (Math.abs(ex - 2) < 0.5 / k + 0.01) tone -= 0.3; // where a leg is jointed in
                    put(px, py, TIMBER, tone, false);
                    double dx = ex - 1, dy = y - 5;
                    if (Math.hypot(dx, dy) < (size == 16 ? 0.75 : 0.7)) {
                        put(px, py, TEAL, size == 16 ? (dy < 0 ? 0.85 : 0.5) : 0.65 - ((x < 8 ? dx : -dx) + dy) * 0.6, false);
                    }
                    continue;
                }
                double in = x < 8 ? x : x - 14; // 0 to 2 across a leg
                double tone = 0.66 - 0.19 * in + grain(y, x, 67);
                put(px, py, TIMBER, tone, false);
                if (ex >= 2 || y < 6) continue;
                if (y < 8.5) { // teal cord under the rim
                    double turn = size == 16 ? 1.0 : 0.9;
                    double phase = (((y + in * 0.4) % turn) + turn) % turn / turn;
                    double cord = 0.78 - 0.22 * in - (phase < (size == 16 ? 0.4 : 0.25) ? 0.4 : 0);
                    put(px, py, TEAL, cord, false);
                } else if (y >= 14.5) { // a stone shoe
                    put(px, py, STONE, 0.7 - 0.18 * in - (y >= 15.5 ? 0.25 : 0) + (noise(px, py, 69) - 0.5) * 0.2, false);
                }
            }
        }
    }

    /** The net the sieve sifts through. Only sixteenths 2 to 14 are seen; the gaps are see-through. */
    static void blockMesh() {
        double k = size / 16.0;
        double[] lines = {3.5, 6.5, 9.5, 12.5};
        double half = size == 16 ? 0.5 : size == 32 ? 0.5 : 0.45;
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                double x = (px + 0.5) / k, y = (py + 0.5) / k;
                if (x < 2 || x > 14 || y < 2 || y > 14) continue;
                int v = nearest(lines, x), h = nearest(lines, y);
                boolean onV = Math.abs(x - lines[v]) <= half, onH = Math.abs(y - lines[h]) <= half;
                // Each strand is tied off where it meets the frame
                boolean tieV = Math.abs(x - lines[v]) <= half + (size == 16 ? 1 : 0.5) && (y < 3 || y > 13);
                boolean tieH = Math.abs(y - lines[h]) <= half + (size == 16 ? 1 : 0.5) && (x < 3 || x > 13);
                if (size > 16 && (tieV || tieH)) {
                    put(px, py, STRING, (tieV ? y < 8 : x < 8) ? 0.58 : 0.42, false);
                }
                if (!onV && !onH) continue;
                boolean vertical = onV && (!onH || (v + h) % 2 == 0);
                double across = vertical ? (x - lines[v]) / half : (y - lines[h]) / half;
                double along = vertical ? y : x;
                double tone = size == 16 ? 0.72 : 0.68 - 0.34 * across;
                int o = nearest(lines, along), here = vertical ? v : h;
                boolean under = ((here + o) % 2 == 0) != vertical; // dips under the strand it crosses
                if (under && Math.abs(along - lines[o]) < half + (size == 16 ? 1.1 : 0.8)) tone -= 0.32;
                if (!under && Math.abs(along - lines[o]) <= half) tone += 0.14;
                if (size == 64 && ((int) (along * 4 + across * 2) % 3 == 0)) tone -= 0.12; // the twist of the string
                put(px, py, STRING, tone, false);
            }
        }
    }

    /** One row per size, with Minecraft's stand-ins first. The last column is the block those textures make. */
    static void sieveSheet(BufferedImage[][] rows) throws IOException {
        String[] heads = {"frame top", "frame sides", "mesh", "on the sieve"};
        String[] labels = {"now", "16 x 16", "32 x 32", "64 x 64"};
        int left = 130, top = 40, cell = 228, cellH = 270, blockW = 320;
        BufferedImage img = new BufferedImage(left + cell * 3 + blockW, top + cellH * 4, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0x2B2640));
        g.fillRect(0, 0, img.getWidth(), img.getHeight());
        for (int col = 0; col < heads.length; col++) {
            int w = col < 3 ? cell : blockW;
            text(g, heads[col], left + col * cell + (w - width(heads[col]) * 2) / 2, 14, Color.WHITE);
        }
        for (int row = 0; row < 4; row++) {
            int y = top + row * cellH;
            g.setColor(new Color(0x4A4368));
            g.fillRect(8, y, img.getWidth() - 16, 2);
            text(g, labels[row], 14, y + 120, new Color(0x45D9D0));
            for (int part = 0; part < 3; part++) {
                BufferedImage art = rows[row][part];
                // Show only the sixteenths the block actually uses
                BufferedImage seen = new BufferedImage(192, 192, BufferedImage.TYPE_INT_ARGB);
                for (int j = 0; j < 192; j++) {
                    for (int i = 0; i < 192; i++) {
                        double u = (i + 0.5) / 12, v = (j + 0.5) / 12, eu = Math.min(u, 16 - u);
                        boolean used = switch (part) {
                            case 0 -> Math.min(eu, Math.min(v, 16 - v)) < 2;
                            case 1 -> (v >= 4 && v < 6) || (v >= 6 && eu < 2);
                            default -> u >= 2 && u < 14 && v >= 2 && v < 14;
                        };
                        if (used) seen.setRGB(i, j, art.getRGB(i * art.getWidth() / 192, j * art.getHeight() / 192));
                    }
                }
                g.drawImage(seen, left + part * cell + (cell - 192) / 2, y + 40, null);
            }
            g.drawImage(isometric(rows[row], blockW, cellH - 4), left + cell * 3, y + 3, null);
        }
        g.dispose();
        ImageIO.write(img, "png", new File(OUT, "sieve-three-sizes.png"));
    }

    /** The sieve's own boxes (see GenData), looked at from the south east and above, shaded as the game shades faces. */
    static BufferedImage isometric(BufferedImage[] art, int w, int h) {
        double[][] boxes = {{0, 0, 0, 2, 10, 2}, {14, 0, 0, 16, 10, 2}, {0, 0, 14, 2, 10, 16}, {14, 0, 14, 16, 10, 16},
                {0, 10, 0, 16, 12, 2}, {0, 10, 14, 16, 12, 16}, {0, 10, 2, 2, 12, 14}, {14, 10, 2, 16, 12, 14}};
        double pitch = Math.toRadians(34), flat = Math.cos(pitch) / Math.sqrt(2), s = Math.sqrt(0.5), scale = 11;
        double[] forward = {-flat, -Math.sin(pitch), -flat};
        double[] right = {s, 0, -s};
        double[] up = {-s * Math.sin(pitch), Math.cos(pitch), -s * Math.sin(pitch)};
        double[] centre = {8, 6, 8};
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int j = 0; j < h; j++) {
            for (int i = 0; i < w; i++) {
                double dx = (i + 0.5 - w / 2.0) / scale, dy = (h / 2.0 - j - 0.5) / scale;
                double[] o = new double[3];
                for (int a = 0; a < 3; a++) o[a] = centre[a] + right[a] * dx + up[a] * dy - forward[a] * 60;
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
                    int argb = face == 1 ? sample(art[0], x, z) : face == 2 ? sample(art[1], x, 16 - y) : sample(art[1], 16 - z, 16 - y);
                    best = enter;
                    img.setRGB(i, j, shade(argb, face == 1 ? 1.0 : face == 2 ? 0.8 : 0.6));
                }
                double t = (10 - o[1]) / forward[1];
                double x = o[0] + forward[0] * t, z = o[2] + forward[2] * t;
                if (t < best && x >= 2 && x <= 14 && z >= 2 && z <= 14) {
                    int argb = sample(art[2], x, z);
                    if ((argb >>> 24) > 20) img.setRGB(i, j, argb);
                }
            }
        }
        return img;
    }

    static int sample(BufferedImage art, double u, double v) {
        int x = Math.max(0, Math.min(art.getWidth() - 1, (int) (u * art.getWidth() / 16)));
        int y = Math.max(0, Math.min(art.getHeight() - 1, (int) (v * art.getHeight() / 16)));
        return art.getRGB(x, y);
    }

    static int shade(int argb, double f) {
        return 0xFF000000 | (int) ((argb >> 16 & 255) * f) << 16 | (int) ((argb >> 8 & 255) * f) << 8 | (int) ((argb & 255) * f);
    }

    // ---------------------------------------------------------------- seeds, stardust, pebble and blocks

    static final int[] BARK = {0x120C28, 0x1F173E, 0x2A2050, 0x342862, 0x403274, 0x5A48A0};
    static final int[] HEART = {0x4A2430, 0x7E444E, 0xA86765, 0xC98576, 0xE6A88C, 0xFFD3B0};
    static final int[] GOLD = {0x4A2414, 0xB86A38, 0xE89A50, 0xFFC977, 0xFFE9A8, 0xFFFFFF};
    static final int[] STEM = {0x150D2A, 0x2E1F4E, 0x45305F, 0x5A3F7C, 0x70539A, 0x9573C0};
    static final int[] PINK = {0x2E0F34, 0x5E2466, 0x8E3A8C, 0xB84FA3, 0xE06FB4, 0xFFC2E4};
    static final int[] SEA = {0x0B2730, 0x1D4B55, 0x2C6B73, 0x3B8A8C, 0x55ABA2, 0x9BDCC8};

    static final String[] SMALL_ITEMS = {"starseed", "stonebloom_seed", "stardust", "pebble"};
    static final String[] BLOCKS = {"starwood_log", "starwood_log_top", "starwood_leaves", "stonebloom_leaves"};

    /** The 16 by 16 versions are the hand drawn ones in docs/previews/textures; 32 and 64 are drawn here. */
    static void others() throws IOException {
        for (int s : SIZES) {
            for (String[] group : new String[][] {SMALL_ITEMS, BLOCKS}) {
                for (String name : group) {
                    size = s;
                    material = new int[s][s][];
                    light = new double[s][s];
                    edged = new boolean[s][s];
                    switch (name) {
                        case "starseed" -> starseed();
                        case "stonebloom_seed" -> stonebloomSeed();
                        case "stardust" -> stardust();
                        case "pebble" -> pebbles();
                        case "starwood_log" -> logSide();
                        case "starwood_log_top" -> logTop();
                        case "starwood_leaves" -> foliage(PINK, 41);
                        default -> {
                            foliage(SEA, 57);
                            for (double[] p : new double[][] {{14, 17}, {45, 11}, {27, 43}, {52, 47}, {7, 54}}) {
                                stone(p[0], p[1], 5.2, 4.2);
                            }
                        }
                    }
                    ImageIO.write(render(), "png", new File(OUT, name + "_" + s + ".png"));
                }
            }
        }
        choiceSheet("items-three-sizes.png", SMALL_ITEMS, false);
        choiceSheet("blocks-three-sizes.png", BLOCKS, true);
    }

    /** How much of the 64 grid one pixel covers. */
    static double step() {
        return 64.0 / size;
    }

    static void plant() {
        stroke(new double[][] {{32, 63}, {31, 50}, {33, 38}, {32, 24}}, 2.8, 1.8, STEM, Grain.WOOD, 3);
        leaf(24, 44, 0.55, 11, 4.6, TEAL);
        leaf(41, 38, -0.6, 11, 4.6, TEAL);
        leaf(23, 56, 0.3, 9, 4, TEAL);
        leaf(41, 52, -0.35, 9, 4, TEAL);
    }

    static void starseed() {
        plant();
        star(32, 19, 18, GOLD);
        star(32, 19, 9, GOLD);
        for (double[] s : new double[][] {{13, 9, 4}, {52, 14, 5}, {49, 29, 3}, {15, 29, 3}}) star(s[0], s[1], s[2], GOLD);
    }

    static void stonebloomSeed() {
        plant();
        shard(26, 29, -0.65, 17, 5);
        shard(39, 29, 0.65, 16, 5);
        shard(32.5, 31, 0.05, 27, 7);
        star(47, 9, 4, STRING);
        star(17, 14, 3, STRING);
    }

    static void stardust() {
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                double x = at(px), y = at(py);
                double height = 24 * Math.exp(-Math.pow((x - 27) / 14.0, 2)) + 15 * Math.exp(-Math.pow((x - 45) / 9.0, 2));
                double up = 59 - y;
                if (height < 3 || up < 0 || up > height) continue;
                double tone = 0.3 + 0.45 * (up / height) - (x - 32) * 0.006 + (noise(px, py, 12) - 0.5) * 0.45;
                put(px, py, TEAL, noise(px, py, 13) > 0.95 ? 1 : tone, true);
            }
        }
        for (double[] s : new double[][] {{21, 17, 8}, {45, 12, 6}, {36, 27, 4}, {52, 30, 3.5}, {10, 37, 3.5}, {33, 6, 3}}) {
            star(s[0], s[1], s[2], TEAL);
        }
    }

    static void pebbles() {
        stone(43, 33, 14, 12);
        stone(21, 41, 16, 13);
        stone(42, 50, 14, 10);
    }

    static void logSide() {
        double[] grooves = {3, 17, 30, 46, 55};
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                double x = at(px) - 0.5, y = at(py) - 0.5, near = 99, offset = 0;
                for (int i = 0; i < grooves.length; i++) {
                    // Waves that repeat every 64 units, so the bark tiles
                    double groove = grooves[i] + 2.2 * Math.sin(y * Math.PI * 2 / 64 * (1 + i % 2) + i * 1.9);
                    double d = ((x - groove + 96) % 64) - 32;
                    if (Math.abs(d) < near) {
                        near = Math.abs(d);
                        offset = d;
                    }
                }
                double tone = 0.55 + (offset > 0 ? 0.22 : -0.14) * Math.exp(-near / 3.5) + (noise(px / 2, py / 4, 4) - 0.5) * 0.3
                        + (noise(px, py, 6) - 0.5) * 0.12;
                if (near < 0.65 * step() + 0.65) tone = 0.04;
                put(px, py, BARK, tone, false);
                for (double[] glow : new double[][] {{10, 12, 7}, {39, 41, 9}, {24, 55, 5}, {59, 24, 6}}) {
                    double along = y - glow[1], across = x - glow[0] - along / 4;
                    if (along < 0 || along > glow[2] || across < 0 || across >= 2 * step()) continue;
                    put(px, py, TEAL, across < step() ? 0.9 : 0.3, false);
                }
            }
        }
    }

    static void logTop() {
        double rings = size == 64 ? 1.25 : 0.85;
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                double dx = at(px) - 32, dy = at(py) - 32, square = Math.max(Math.abs(dx), Math.abs(dy));
                double d = 0.65 * square + 0.35 * Math.hypot(dx, dy) + 0.8 * Math.sin(Math.atan2(dy, dx) * 5);
                if (square > 27) {
                    put(px, py, BARK, 0.45 + (noise(px / 2, py / 2, 15) - 0.5) * 0.6, false);
                } else {
                    double tone = 0.6 + 0.28 * Math.sin(d * rings) + (noise(px, py, 16) - 0.5) * 0.12;
                    if (square > 25) tone = 0.08;
                    put(px, py, HEART, tone, false);
                }
            }
        }
        star(32, 32, 7, GOLD);
    }

    /** Overlapping leaves that wrap round the edges, so the block tiles. Later leaves sit on top and are brighter. */
    static void foliage(int[] palette, int seed) {
        Random random = new Random(seed);
        boolean fine = size == 64;
        int count = fine ? 100 : 60;
        for (int i = 0; i < count; i++) {
            double cx = random.nextDouble() * 64, cy = random.nextDouble() * 64, angle = random.nextDouble() * Math.PI * 2;
            double a = (fine ? 6.5 : 8) + random.nextDouble() * 3, b = (fine ? 3.4 : 4.4) + random.nextDouble() * 1.6;
            double base = 0.22 + 0.5 * i / count;
            for (int py = 0; py < size; py++) {
                for (int px = 0; px < size; px++) {
                    double dx = ((at(px) - cx + 96) % 64) - 32, dy = ((at(py) - cy + 96) % 64) - 32;
                    double u = (dx * Math.cos(angle) + dy * Math.sin(angle)) / a;
                    double v = (-dx * Math.sin(angle) + dy * Math.cos(angle)) / b;
                    double e = Math.pow(Math.abs(u), 1.5) + v * v;
                    if (e > 1) continue;
                    double tone = base - 0.12 * v;
                    if (Math.abs(v) * b < 0.55 * step() && Math.abs(u) < 0.6) tone += 0.14; // midrib
                    if (e > 0.62) tone -= 0.18;
                    put(px, py, palette, tone, false);
                }
            }
        }
        for (int i = 0; i < 4; i++) star(5 + random.nextInt(54), 5 + random.nextInt(54), 3, palette);
    }

    /** One pointed leaf with a midrib. */
    static void leaf(double cx, double cy, double angle, double a, double b, int[] palette) {
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                double dx = at(px) - cx, dy = at(py) - cy;
                double u = (dx * Math.cos(angle) + dy * Math.sin(angle)) / a;
                double v = (-dx * Math.sin(angle) + dy * Math.cos(angle)) / b;
                double e = Math.pow(Math.abs(u), 1.4) + v * v;
                if (e > 1) continue;
                double tone = 0.58 - 0.34 * v;
                if (Math.abs(v) * b < 0.6 * step() && Math.abs(u) < 0.8) tone = 0.82;
                put(px, py, palette, tone, true);
            }
        }
    }

    /** A four pointed star. */
    static void star(double cx, double cy, double r, int[] palette) {
        if (size < 64) r = Math.max(r, 4);
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                double dx = Math.abs(at(px) - cx) / r, dy = Math.abs(at(py) - cy) / r;
                double e = Math.pow(dx, 0.62) + Math.pow(dy, 0.62);
                if (e > 1.08) continue;
                put(px, py, palette, 1.15 - e * 0.6, size == 64 || r > 8);
            }
        }
    }

    /** A pointed crystal growing from (x, y), leaning by {@code lean} radians from upright. */
    static void shard(double x, double y, double lean, double height, double width) {
        double ux = Math.sin(lean), uy = -Math.cos(lean);
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                double dx = at(px) - x, dy = at(py) - y;
                double up = dx * ux + dy * uy, side = -dx * uy + dy * ux;
                double half = width * Math.min(1, Math.min((height - up) / (width * 1.5), 0.6 + up / width));
                if (up < -2 || up > height || Math.abs(side) > half) continue;
                double tone = side < -half * 0.34 ? 0.92 : side < half * 0.34 ? 0.68 : 0.36;
                if (Math.abs(Math.abs(side) - half * 0.34) < 0.6 * step()) tone += 0.15;
                if (Math.abs(side) > half - step()) tone = 0.1;
                put(px, py, STONE, tone, true);
            }
        }
    }

    static void stone(double cx, double cy, double rx, double ry) {
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                double nx = (at(px) - cx) / rx, ny = (at(py) - cy) / ry, e = nx * nx + ny * ny;
                if (e > 1) continue;
                double tone = 0.58 - 0.4 * (nx + ny) * 0.75 + (noise(px, py, 19) - 0.5) * 0.22;
                if (noise(px / 3, py / 3, 21) > 0.87) tone -= 0.16;
                if (e > 0.8) tone = nx + ny > 0 ? 0.05 : tone - 0.15;
                put(px, py, STONE, tone, true);
            }
        }
    }

    /** One column per visual and one row per size. Blocks are shown two by two, so the repeat is visible. */
    static void choiceSheet(String file, String[] names, boolean blocks) throws IOException {
        int left = 110, top = 40, cellW = 272, cellH = blocks ? 272 : 350;
        BufferedImage img = new BufferedImage(left + cellW * names.length, top + cellH * 3, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0x2B2640));
        g.fillRect(0, 0, img.getWidth(), img.getHeight());
        int[] sizes = {16, 32, 64};
        for (int col = 0; col < names.length; col++) {
            String name = names[col].replace('_', ' ');
            text(g, name, left + col * cellW + (cellW - width(name) * 2) / 2, 14, Color.WHITE);
        }
        for (int row = 0; row < sizes.length; row++) {
            int y = top + row * cellH;
            g.setColor(new Color(0x4A4368));
            g.fillRect(8, y, img.getWidth() - 16, 2);
            text(g, sizes[row] + " x " + sizes[row], 10, y + 120, new Color(0x45D9D0));
            for (int col = 0; col < names.length; col++) {
                BufferedImage art = ImageIO.read(sizes[row] == 16 ? new File("docs/previews/textures/" + names[col] + ".png")
                        : new File(OUT, names[col] + "_" + sizes[row] + ".png"));
                int x = left + col * cellW + 8;
                if (blocks) {
                    for (int i = 0; i < 4; i++) g.drawImage(art, x + i % 2 * 128, y + 10 + i / 2 * 128, 128, 128, null);
                } else {
                    g.drawImage(art, x, y + 8, 256, 256, null);
                    g.setColor(new Color(0x373737));
                    g.fillRect(x + 92, y + 270, 72, 72);
                    g.setColor(new Color(0x8B8B8B));
                    g.fillRect(x + 96, y + 274, 64, 64);
                    g.drawImage(art, x + 96, y + 274, 64, 64, null);
                }
            }
        }
        g.dispose();
        ImageIO.write(img, "png", new File(OUT, file));
    }

    // ---------------------------------------------------------------- the items

    static void crook(boolean stone) {
        double[][] shaft = {{9, 58}, {36, 26}};
        double[][] hook = {{35, 27}, {38, 20}, {42, 14.5}, {47.5, 11}, {53, 11}, {57, 14.5}, {58.5, 20}, {57, 25.5}, {53, 28.5}, {49, 28}};
        stroke(shaft, 3.1, 2.9, SHAFT, stone ? Grain.WOOD : Grain.WOOD, 11);
        stroke(hook, 3.6, 2.2, stone ? STONE : TIMBER, stone ? Grain.STONE : Grain.WOOD, 23);
        wrap(shaft, 0.04, 0.30, 3.6, TEAL);
        wrap(shaft, 0.86, 1.02, 3.9, stone ? TEAL : STRING);
        disc(9, 58, 4.2, stone ? STONE : TIMBER);
    }

    static void hammer(boolean stone) {
        double[][] shaft = {{8, 57}, {42, 22}};
        stroke(shaft, 3.3, 3.0, SHAFT, Grain.WOOD, 31);
        wrap(shaft, 0.03, 0.30, 3.9, TEAL);
        disc(8, 57, 4.6, stone ? STONE : TIMBER);
        head(42, 22, 19, 10.5, stone ? STONE : TIMBER, stone);
        disc(50, 14, 3.4, SHAFT); // the end of the handle, wedged through the head
        dot(50, 14, 1.2, stone ? STONE : TIMBER, 0.9);
    }

    static void mesh() {
        double[] lines = {15, 23.5, 32, 40.5, 49};
        double r = size == 64 ? 1.7 : 1.9;
        // Strands, crossing over and under each other
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                double x = at(px), y = at(py);
                if (x < 8 || x > 56 || y < 8 || y > 56) continue;
                int v = nearest(lines, x), h = nearest(lines, y);
                boolean onV = Math.abs(x - lines[v]) <= r, onH = Math.abs(y - lines[h]) <= r;
                if (!onV && !onH) continue;
                boolean vertical = onV && (!onH || (v + h) % 2 == 0);
                double across = vertical ? (x - lines[v]) / r : (y - lines[h]) / r;
                double along = vertical ? y : x;
                double tone = 0.68 - 0.3 * across;
                // A strand dips where it passes under another one
                double[] others = lines;
                int o = nearest(others, along);
                int here = vertical ? v : h;
                boolean under = ((vertical ? here + o : o + here) % 2 == 0) != vertical;
                if (under && Math.abs(along - others[o]) < r + 2.2) tone -= 0.3;
                if (size == 64 && ((int) (along + across * 2) % 3 == 0)) tone -= 0.12; // the twist of the string
                put(px, py, STRING, tone, false);
            }
        }
        frame(2, 62, 7.5);
        for (double[] corner : new double[][] {{6, 6}, {58, 6}, {6, 58}, {58, 58}}) {
            disc(corner[0], corner[1], 2.6, TEAL);
            dot(corner[0] - 0.8, corner[1] - 0.8, 0.9, TEAL, 1.0);
        }
        // Each strand is tied round the frame
        for (double line : lines) {
            dot(line, 8.6, 2.0, STRING, 0.75);
            dot(line, 55.4, 2.0, STRING, 0.45);
            dot(8.6, line, 2.0, STRING, 0.75);
            dot(55.4, line, 2.0, STRING, 0.45);
        }
    }

    // ---------------------------------------------------------------- shapes

    enum Grain { WOOD, STONE }

    static double at(int p) {
        return (p + 0.5) * 64.0 / size;
    }

    static void put(int x, int y, int[] palette, double tone, boolean outline) {
        material[y][x] = palette;
        light[y][x] = Math.max(0, Math.min(1, tone));
        edged[y][x] = outline;
    }

    /** A round rod along a line of points, thinning from {@code r0} to {@code r1}, lit from the top left. */
    static void stroke(double[][] points, double r0, double r1, int[] palette, Grain grain, int seed) {
        double total = 0;
        for (int i = 1; i < points.length; i++) total += dist(points[i - 1], points[i]);
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                double x = at(px), y = at(py), best = 1e9, bestAlong = 0, nx = 0, ny = 0, side = 0, run = 0;
                for (int i = 1; i < points.length; i++) {
                    double[] a = points[i - 1], b = points[i];
                    double dx = b[0] - a[0], dy = b[1] - a[1], len = Math.hypot(dx, dy);
                    double t = Math.max(0, Math.min(1, ((x - a[0]) * dx + (y - a[1]) * dy) / (len * len)));
                    double cx = a[0] + dx * t, cy = a[1] + dy * t, d = Math.hypot(x - cx, y - cy);
                    if (d < best) {
                        best = d;
                        bestAlong = run + len * t;
                        nx = x - cx;
                        ny = y - cy;
                        side = (dx * (y - a[1]) - dy * (x - a[0])) / len;
                    }
                    run += len;
                }
                double r = r0 + (r1 - r0) * bestAlong / total;
                if (best > r) continue;
                double tone = 0.55 + 0.42 * (-(nx + ny) * 0.707 / r);
                if (grain == Grain.WOOD) {
                    tone += 0.13 * Math.sin(side * 2.4 + Math.sin(bestAlong * 0.21 + seed) * 2.6);
                    if (noise((int) (bestAlong / 4), (int) (side + 9), seed) > 0.9) tone -= 0.2;
                } else {
                    tone += (noise(px, py, seed) - 0.5) * 0.3;
                    if (noise((int) (x / 3), (int) (y / 3), seed + 1) > 0.86) tone -= 0.18;
                }
                put(px, py, palette, tone, true);
            }
        }
    }

    /** Cord wound round part of a rod. */
    static void wrap(double[][] rod, double from, double to, double r, int[] palette) {
        double[] a = rod[0], b = rod[rod.length - 1];
        double dx = b[0] - a[0], dy = b[1] - a[1], len = Math.hypot(dx, dy);
        double turn = size == 64 ? 3.4 : 4.6;
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                double x = at(px) - a[0], y = at(py) - a[1];
                double along = (x * dx + y * dy) / len, side = (dx * y - dy * x) / len;
                if (along < len * from || along > len * to || Math.abs(side) > r) continue;
                double phase = ((along + side * 0.45) % turn + turn) % turn / turn;
                double tone = 0.62 - 0.3 * (side / r) + 0.28 * Math.sin(phase * Math.PI) - 0.2;
                if (phase < 0.22) tone -= 0.35;
                put(px, py, palette, tone, true);
            }
        }
    }

    /** A hammer head lying across the handle: bevelled, with a striking face at each end and a binding in the middle. */
    static void head(double cx, double cy, double a, double b, int[] palette, boolean stone) {
        double ux = 0.707, uy = 0.707;
        double bevel = 3.0, face = 5.5;
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                double x = at(px) - cx, y = at(py) - cy;
                double u = x * ux + y * uy, v = -x * uy + y * ux;
                // The striking faces stand a little proud of the middle
                double half = Math.abs(u) > a - face ? b : b - 1.3;
                if (Math.abs(u) > a || Math.abs(v) > half || (a - Math.abs(u)) + (half - Math.abs(v)) < 3.5) continue;
                double eu = a - Math.abs(u), ev = half - Math.abs(v);
                double tone = 0.55;
                if (Math.min(eu, ev) < bevel) {
                    double nx, ny;
                    if (eu < ev) {
                        nx = Math.signum(u) * ux;
                        ny = Math.signum(u) * uy;
                    } else {
                        nx = -Math.signum(v) * uy;
                        ny = Math.signum(v) * ux;
                    }
                    tone = 0.55 + 0.42 * (-(nx + ny) * 0.707);
                } else {
                    tone += v * 0.012;
                }
                if (stone) {
                    tone += (noise(px, py, 5) - 0.5) * 0.24;
                    if (noise((int) (at(px) / 3.5), (int) (at(py) / 3.5), 8) > 0.84) tone -= 0.14;
                    // Two cracks
                    if (crack(u, v, -13, -7, -7, 3) || crack(u, v, 8, 9, 12, -1)) tone = 0.12;
                } else {
                    tone += 0.12 * Math.sin(v * 1.35 + Math.sin(u * 0.19) * 2.4);
                    double knot = Math.hypot((u - 10) / 1.7, v + 2);
                    if (knot < 2.2) tone -= knot < 1.1 ? 0.35 : 0.18;
                }
                if (Math.abs(Math.abs(u) - (a - face)) < 0.8) tone -= 0.32; // the groove behind each face
                put(px, py, palette, tone, true);
                if (Math.abs(u) < 4.6) { // lashing
                    double turn = size == 64 ? 3.0 : 4.2;
                    double phase = ((v + u * 0.5) % turn + turn) % turn / turn;
                    double band = 0.5 + 0.3 * Math.sin(phase * Math.PI) - 0.025 * v - (phase < 0.22 ? 0.3 : 0) + (u < 0 ? 0.1 : -0.1);
                    put(px, py, stone ? TEAL : STRING, band, true);
                }
            }
        }
    }

    static boolean crack(double u, double v, double u0, double v0, double u1, double v1) {
        double du = u1 - u0, dv = v1 - v0, len = du * du + dv * dv;
        double t = Math.max(0, Math.min(1, ((u - u0) * du + (v - v0) * dv) / len));
        double wobble = Math.sin(t * 11) * 0.9;
        return Math.hypot(u - (u0 + du * t + wobble), v - (v0 + dv * t)) < (size == 64 ? 0.6 : 0.9);
    }

    static void frame(double lo, double hi, double thick) {
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                double x = at(px), y = at(py);
                if (x < lo || x > hi || y < lo || y > hi) continue;
                double left = x - lo, right = hi - x, top = y - lo, bottom = hi - y;
                double outer = Math.min(Math.min(left, right), Math.min(top, bottom));
                if (outer > thick) continue;
                boolean horizontal = Math.min(top, bottom) <= Math.min(left, right);
                double across = horizontal ? y : x, along = horizontal ? x : y;
                double tone = 0.55;
                if (outer < 2) tone = (horizontal ? top < bottom : left < right) ? 0.9 : 0.2;
                else if (outer > thick - 1.8) tone = (horizontal ? top < bottom : left < right) ? 0.22 : 0.85;
                tone += 0.12 * Math.sin(across * 1.9 + Math.sin(along * 0.2) * 2.5);
                if (Math.abs(left - top) < 0.8 || Math.abs(right - top) < 0.8 || Math.abs(left - bottom) < 0.8
                        || Math.abs(right - bottom) < 0.8) tone -= 0.3; // mitred corners
                put(px, py, TIMBER, tone, true);
            }
        }
    }

    static void disc(double cx, double cy, double r, int[] palette) {
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                double dx = at(px) - cx, dy = at(py) - cy, d = Math.hypot(dx, dy);
                if (d > r) continue;
                put(px, py, palette, 0.55 + 0.45 * (-(dx + dy) * 0.707 / r), true);
            }
        }
    }

    static void dot(double cx, double cy, double r, int[] palette, double tone) {
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                if (Math.hypot(at(px) - cx, at(py) - cy) <= r) put(px, py, palette, tone, false);
            }
        }
    }

    static int nearest(double[] values, double v) {
        int best = 0;
        for (int i = 1; i < values.length; i++) if (Math.abs(values[i] - v) < Math.abs(values[best] - v)) best = i;
        return best;
    }

    static double dist(double[] a, double[] b) {
        return Math.hypot(b[0] - a[0], b[1] - a[1]);
    }

    static double noise(int x, int y, int seed) {
        int h = x * 374761393 + y * 668265263 + seed * 1274126177;
        h = (h ^ (h >>> 13)) * 1103515245;
        return ((h ^ (h >>> 16)) & 0xFFFF) / 65536.0;
    }

    /** Tones become one of five colours, and the outline goes round whatever asked for one. */
    static BufferedImage render() {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                if (material[y][x] != null) {
                    img.setRGB(x, y, 0xFF000000 | material[y][x][1 + (int) Math.min(4, light[y][x] * 5)]);
                    continue;
                }
                for (int[] n : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    int ax = x + n[0], ay = y + n[1];
                    if (ax >= 0 && ay >= 0 && ax < size && ay < size && material[ay][ax] != null && edged[ay][ax]) {
                        img.setRGB(x, y, 0xFF000000 | material[ay][ax][0]);
                        break;
                    }
                }
            }
        }
        return img;
    }

    // ---------------------------------------------------------------- the comparison

    static void sheet() throws IOException {
        int left = 130, top = 40, cellW = 216, cellH = 286;
        BufferedImage img = new BufferedImage(left + cellW * ITEMS.length, top + cellH * 3, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0x2B2640));
        g.fillRect(0, 0, img.getWidth(), img.getHeight());
        for (int col = 0; col < ITEMS.length; col++) {
            String name = ITEMS[col].replace('_', ' ');
            text(g, name, left + col * cellW + (cellW - width(name) * 2) / 2, 14, Color.WHITE);
        }
        int[] sizes = {16, 32, 64};
        for (int row = 0; row < sizes.length; row++) {
            int y = top + row * cellH;
            g.setColor(new Color(0x4A4368));
            g.fillRect(8, y, img.getWidth() - 16, 2);
            text(g, sizes[row] + " x " + sizes[row], 14, y + 90, new Color(0x45D9D0));
            text(g, row == 0 ? "(now)" : row == 1 ? "" : "(like Nexium)", 14, y + 114, new Color(0xAAA5C4));
            text(g, "in a slot:", 14, y + 228, new Color(0xAAA5C4));
            for (int col = 0; col < ITEMS.length; col++) {
                File file = sizes[row] == 16 ? new File("docs/previews/textures/" + ITEMS[col] + ".png")
                        : new File(OUT, ITEMS[col] + "_" + sizes[row] + ".png");
                BufferedImage item = ImageIO.read(file);
                int x = left + col * cellW + (cellW - 192) / 2;
                g.drawImage(item, x, y + 12, 192, 192, null);
                // An inventory slot at GUI scale 4
                int sx = left + col * cellW + (cellW - 72) / 2, sy = y + 208;
                g.setColor(new Color(0x373737));
                g.fillRect(sx, sy, 72, 72);
                g.setColor(new Color(0x8B8B8B));
                g.fillRect(sx + 4, sy + 4, 64, 64);
                g.drawImage(item, sx + 4, sy + 4, 64, 64, null);
            }
        }
        g.dispose();
        ImageIO.write(img, "png", new File(OUT, "comparison.png"));
    }

    static int glyph(char c) {
        if (c == ' ') return 3;
        int w = 0;
        for (int x = 0; x < 8; x++) {
            for (int y = 0; y < 8; y++) if ((font.getRGB(c % 16 * 8 + x, c / 16 * 8 + y) >>> 24) != 0) w = x + 1;
        }
        return w;
    }

    static int width(String s) {
        int w = 0;
        for (char c : s.toCharArray()) w += glyph(c) + 1;
        return w;
    }

    /** Text in Minecraft's font at twice its size. */
    static void text(Graphics2D g, String s, int x, int y, Color color) {
        g.setColor(color);
        for (char c : s.toCharArray()) {
            for (int gx = 0; gx < 8; gx++) {
                for (int gy = 0; gy < 8; gy++) {
                    if (c != ' ' && (font.getRGB(c % 16 * 8 + gx, c / 16 * 8 + gy) >>> 24) != 0) g.fillRect(x + gx * 2, y + gy * 2, 2, 2);
                }
            }
            x += (glyph(c) + 1) * 2;
        }
    }
}
