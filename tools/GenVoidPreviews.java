import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

/**
 * Art, void Nether and star map for chapter IV (Void), drawn into docs/previews/void, and the approved 16 by 16 art into the mod.
 * The 16 by 16 versions are drawn by hand; 32 and 64 use GenHiResPreviews' shapes, on its 64 by 64 grid.
 * Run: java tools/GenVoidPreviews.java &lt;minecraft-client.jar&gt; &lt;nexium.jar&gt;
 */
public class GenVoidPreviews {
    static final File OUT = new File("docs/previews/void");
    static final int[] SIZES = {16, 32, 64};
    static final String TEXTURES = "src/main/resources/assets/starseed_skies/textures/";
    static final int[] DIAMOND = {0x0E3A40, 0x1E7A82, 0x2FB3B8, 0x5BE0DD, 0x9DF4EE, 0xFFFFFF};
    static final int[] EMERALD = {0x063A18, 0x0E7A34, 0x17A84A, 0x2FD668, 0x7CF59C, 0xE6FFE9};
    static final int[] DIAMONDLEAF = {0x0C1F2A, 0x1C3F52, 0x27566C, 0x357088, 0x4A8FA6, 0x77BACB};
    static final int[] EMERALDLEAF = {0x0B2412, 0x1A4A26, 0x246234, 0x307C44, 0x459A58, 0x74C184};
    static final int[] ABYSS = {0x0B0712, 0x2A1A3E, 0x452B68, 0x5A3A86, 0x8A5CC4, 0xC9A0F4};
    static final int[] NOVA = {0x3A2204, 0x8A5A08, 0xB07A10, 0xE8B42A, 0xFFE06A, 0xFFFFFF};
    static final String[] ITEMS = {"diamondbloom_seed", "emeraldbloom_seed", "void_relic", "nova_relic"};
    static final String[] BLOCKS = {"diamondbloom_leaves", "emeraldbloom_leaves"};

    static ZipFile minecraft, nexium;

    public static void main(String[] args) throws IOException {
        minecraft = new ZipFile(args[0]);
        nexium = new ZipFile(args[1]);
        GenPreviews.minecraft = GenEmberPreviews.minecraft = minecraft;
        GenPreviews.nexium = GenEmberPreviews.nexium = nexium;
        GenPreviews.font = GenPreviews.read(minecraft, "assets/minecraft/textures/font/ascii.png");
        GenHiResPreviews.font = GenPreviews.font;
        OUT.mkdirs();
        for (String[] group : new String[][] {ITEMS, BLOCKS}) {
            for (String name : group) {
                for (int size : SIZES) ImageIO.write(size == 16 ? hand(name) : fine(name, size), "png", new File(OUT, name + "_" + size + ".png"));
            }
        }
        modArt();
        relicSheet();
        treeSheet();
        netherSheet();
        chart();
    }

    /** The owner took the 16 by 16 set. */
    static void modArt() throws IOException {
        String[][] to = {{"void_relic", "item/void_relic"}, {"nova_relic", "item/nova_relic"}, {"diamondbloom_seed", "block/diamond_sapling"},
                {"emeraldbloom_seed", "block/emerald_sapling"}, {"diamondbloom_leaves", "block/diamond_leaves"},
                {"emeraldbloom_leaves", "block/emerald_leaves"}};
        for (String[] pair : to) ImageIO.write(art(pair[0], 16), "png", new File(TEXTURES + pair[1] + ".png"));
    }

    static BufferedImage art(String name, int size) throws IOException {
        return ImageIO.read(new File(OUT, name + "_" + size + ".png"));
    }

    static BufferedImage block(String name) throws IOException {
        BufferedImage img = GenPreviews.read(minecraft, "assets/minecraft/textures/block/" + name + ".png");
        return img.getSubimage(0, 0, 16, 16); // the first frame of an animated one
    }

    // ---------------------------------------------------------------- 16 by 16, by hand

    static BufferedImage hand(String name) {
        if (name.equals("void_relic")) {
            // A violet ring round nothing, with one star left in it
            return GenEmberPreviews.rows("01234567", new int[] {0x0B0712, 0x2A1A3E, 0x452B68, 0x5A3A86, 0x8A5CC4, 0x120A1E, 0xFFFFFF, 0x45D9D0},
                    "................",
                    ".....000000.....",
                    "...0044773300...",
                    "..044333333320..",
                    "..043555555320..",
                    ".04355222555320.",
                    ".04352565525320.",
                    ".07352666525370.",
                    ".07352565525370.",
                    ".03355222555320.",
                    ".03355555554320.",
                    "..033555555320..",
                    "..022333333220..",
                    "...0022772200...",
                    ".....000000.....",
                    "................");
        }
        if (name.equals("nova_relic")) {
            return GenEmberPreviews.rows("012345", new int[] {0x3A2204, 0x8A5A08, 0xC98A12, 0xF2C438, 0xFFE884, 0xFFFFFF},
                    ".......00.......",
                    "......0320......",
                    "..0...0320...0..",
                    "..020.0330.020..",
                    "...0200330020...",
                    "....02344320....",
                    "..000345543000..",
                    "0332345555432330",
                    "0232345555432320",
                    "..000345543000..",
                    "....02344320....",
                    "...0200330020...",
                    "..020.0330.020..",
                    "..0...0320...0..",
                    "......0320......",
                    ".......00.......");
        }
        boolean diamond = name.startsWith("diamond");
        if (name.endsWith("_seed")) {
            String[] crown = diamond
                    ? new String[] {"................", ".....000000.....", "....00111112....", "...0011111122...", "....01111122....",
                            ".....011122.....", "......0122......", ".......52......."}
                    : new String[] {"................", "......0000......", ".....001122.....", "....00111122....", "....00111122....",
                            "....01111222....", ".....011222.....", ".......52......."};
            String[] rows = new String[16];
            System.arraycopy(crown, 0, rows, 0, 8);
            System.arraycopy(GenEmberPreviews.STEM_16, 0, rows, 8, 8);
            int[] gem = diamond ? DIAMOND : EMERALD;
            return GenEmberPreviews.rows("012345", new int[] {gem[5], gem[3], gem[1], 0x2FD6CF, 0x17877F, 0x45405F}, rows);
        }
        // Leaves in the manner of the metal ones, with four gems
        int[] leaf = diamond ? DIAMONDLEAF : EMERALDLEAF, gem = diamond ? DIAMOND : EMERALD;
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Random r = new Random(diamond ? 41 : 59);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                if (r.nextInt(9) != 0) img.setRGB(x, y, 0xFF000000 | leaf[1 + r.nextInt(4)]);
            }
        }
        for (int[] p : new int[][] {{2, 3}, {10, 2}, {5, 9}, {11, 10}}) {
            String[] shape = diamond ? new String[] {".5.", "532", ".2."} : new String[] {"53", "33", "31"};
            for (int y = 0; y < shape.length; y++) {
                for (int x = 0; x < shape[y].length(); x++) {
                    char c = shape[y].charAt(x);
                    if (c != '.') img.setRGB(p[0] + x, p[1] + y, 0xFF000000 | gem[c - '0']);
                }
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
        switch (name) {
            case "diamondbloom_seed" -> {
                GenHiResPreviews.plant();
                brilliant(32, 17, 16, DIAMOND);
                brilliant(15, 24, 7, DIAMOND);
                brilliant(49, 24, 7, DIAMOND);
                GenHiResPreviews.star(50, 7, 4, GenHiResPreviews.STRING);
            }
            case "emeraldbloom_seed" -> {
                GenHiResPreviews.plant();
                stepped(32, 17, 11, 15, EMERALD);
                stepped(15, 23, 5, 8, EMERALD);
                stepped(49, 23, 5, 8, EMERALD);
                GenHiResPreviews.star(13, 7, 4, GenHiResPreviews.STRING);
            }
            case "diamondbloom_leaves" -> {
                GenHiResPreviews.foliage(DIAMONDLEAF, 91);
                for (double[] p : new double[][] {{14, 17}, {45, 11}, {27, 43}, {52, 47}, {7, 54}}) brilliant(p[0], p[1], 6, DIAMOND);
            }
            case "emeraldbloom_leaves" -> {
                GenHiResPreviews.foliage(EMERALDLEAF, 97);
                for (double[] p : new double[][] {{14, 17}, {45, 11}, {27, 43}, {52, 47}, {7, 54}}) stepped(p[0], p[1], 4, 6, EMERALD);
            }
            case "void_relic" -> voidRelic();
            default -> novaRelic();
        }
        return GenHiResPreviews.render();
    }

    /** A round-cut stone seen from above its point: four facets, the top left one brightest. */
    static void brilliant(double cx, double cy, double r, int[] palette) {
        GenEmberPreviews.paint(palette, true, (x, y) -> {
            double dx = x - cx, dy = y - cy;
            if (Math.abs(dx) + Math.abs(dy) > r) return -1;
            if (Math.abs(dx) + Math.abs(dy) < r * 0.45) return dx + dy < 0 ? 1 : 0.72;
            return dy < 0 ? (dx < 0 ? 0.86 : 0.6) : (dx < 0 ? 0.46 : 0.28);
        });
    }

    /** An emerald's step cut: an upright eight-sided stone with a flat table. */
    static void stepped(double cx, double cy, double rx, double ry, int[] palette) {
        GenEmberPreviews.paint(palette, true, (x, y) -> {
            double dx = (x - cx) / rx, dy = (y - cy) / ry, d = Math.max(Math.max(Math.abs(dx), Math.abs(dy)), (Math.abs(dx) + Math.abs(dy)) / 1.45);
            if (d > 1) return -1;
            if (d < 0.5) return dx + dy < 0 ? 0.82 : 0.62;
            return dx + dy < 0 ? (d > 0.8 ? 0.95 : 0.7) : (d > 0.8 ? 0.22 : 0.4);
        });
    }

    static void voidRelic() {
        GenEmberPreviews.paint(ABYSS, true, (x, y) -> {
            double d = Math.hypot(x - 32, y - 32);
            if (d > 28) return -1;
            double t = 0.62 - ((x - 32) + (y - 32)) / 75;
            if (d > 25) t += (x - 32) + (y - 32) < 0 ? 0.3 : -0.3;
            if (d < 21) return -1;
            return clamp(t);
        });
        GenEmberPreviews.paint(ABYSS, false, (x, y) -> { // nothing, turning
            double dx = x - 32, dy = y - 32, d = Math.hypot(dx, dy);
            if (d > 21) return -1;
            double turn = Math.sin(Math.atan2(dy, dx) * 2 + d * 0.36);
            return clamp(d / 60 + (turn > 0.55 ? 0.3 : 0.02) * (d / 21));
        });
        GenHiResPreviews.star(32, 32, 8, GenHiResPreviews.STRING);
        for (double[] s : new double[][] {{32, 7}, {32, 57}, {7, 32}, {57, 32}}) GenHiResPreviews.disc(s[0], s[1], 2.6, GenHiResPreviews.TEAL);
    }

    static void novaRelic() {
        GenEmberPreviews.paint(NOVA, true, (x, y) -> {
            double dx = x - 32, dy = y - 32, u = (dx + dy) / Math.sqrt(2), v = (dx - dy) / Math.sqrt(2);
            boolean tall = Math.sqrt(Math.abs(dx)) + Math.sqrt(Math.abs(dy)) <= Math.sqrt(31);
            boolean across = Math.sqrt(Math.abs(u)) + Math.sqrt(Math.abs(v)) <= Math.sqrt(24);
            if (!tall && !across && Math.hypot(dx, dy) > 12) return -1;
            return clamp(1.05 - Math.hypot(dx, dy) / 36 - (dx + dy) / 160);
        });
        GenHiResPreviews.star(32, 32, 10, GenHiResPreviews.STRING);
        for (double[] s : new double[][] {{13, 13, 4}, {51, 13, 3}, {13, 51, 3}, {51, 51, 4}}) GenHiResPreviews.star(s[0], s[1], s[2], NOVA);
    }

    static double clamp(double t) {
        return Math.max(0, Math.min(1, t));
    }

    // ---------------------------------------------------------------- blocks seen at an angle

    /** What a block looks like from the corner it is seen from: its top, the face to the left and the face to the right. */
    record Look(BufferedImage top, BufferedImage left, BufferedImage right, boolean solid) {}

    static Look look(BufferedImage top, BufferedImage side, boolean solid) {
        return new Look(top, shade(side, 0.78), shade(side, 0.56), solid);
    }

    static Look look(String name) throws IOException {
        return look(block(name), block(name), true);
    }

    static BufferedImage shade(BufferedImage in, double f) {
        BufferedImage out = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < in.getHeight(); y++) {
            for (int x = 0; x < in.getWidth(); x++) {
                int c = in.getRGB(x, y);
                out.setRGB(x, y, c & 0xFF000000 | (int) ((c >> 16 & 255) * f) << 16 | (int) ((c >> 8 & 255) * f) << 8 | (int) ((c & 255) * f));
            }
        }
        return out;
    }

    static BufferedImage tint(BufferedImage in, int rgb) {
        BufferedImage out = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < in.getHeight(); y++) {
            for (int x = 0; x < in.getWidth(); x++) {
                int c = in.getRGB(x, y);
                out.setRGB(x, y, c & 0xFF000000 | (c >> 16 & 255) * (rgb >> 16 & 255) / 255 << 16
                        | (c >> 8 & 255) * (rgb >> 8 & 255) / 255 << 8 | (c & 255) * (rgb & 255) / 255);
            }
        }
        return out;
    }

    static final class Scene {
        final Map<List<Integer>, Look> blocks = new HashMap<>();

        void set(int x, int y, int z, Look look) {
            blocks.put(List.of(x, y, z), look);
        }

        /** Draws every block, the far ones first. a is half a block's width on the screen. */
        void draw(Graphics2D g, double atX, double atY, double a) {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            List<List<Integer>> order = new ArrayList<>(blocks.keySet());
            order.sort((p, q) -> Integer.compare(p.get(0) + p.get(1) + p.get(2), q.get(0) + q.get(1) + q.get(2)));
            for (List<Integer> p : order) {
                int x = p.get(0), y = p.get(1), z = p.get(2);
                Look look = blocks.get(p);
                double sx = atX + (x - z) * a, sy = atY + (x + z) * a / 2 - y * a;
                if (!hidden(x, y + 1, z)) face(g, look.top(), sx, sy - a, a, a / 2, -a, a / 2);
                if (!hidden(x, y, z + 1)) face(g, look.left(), sx - a, sy - a / 2, a, a / 2, 0, a);
                if (!hidden(x + 1, y, z)) face(g, look.right(), sx, sy, a, -a / 2, 0, a);
            }
        }

        private boolean hidden(int x, int y, int z) {
            Look next = blocks.get(List.of(x, y, z));
            return next != null && next.solid();
        }

        /** One face: its texture's corner on the screen, then where the texture's top edge and left edge run to. */
        private static void face(Graphics2D g, BufferedImage texture, double x, double y, double ux, double uy, double vx, double vy) {
            double w = texture.getWidth();
            // a hair larger than the face, so that no seam shows between neighbours
            g.drawImage(texture, new AffineTransform(ux * 1.02 / w, uy * 1.02 / w, vx * 1.02 / w, vy * 1.02 / w, x, y), null);
        }
    }

    // ---------------------------------------------------------------- the gem trees

    static Scene tree(BufferedImage leaves) throws IOException {
        Scene scene = new Scene();
        Look soil = look(tint(block("grass_block_top"), 0x86C45C), block("dirt"), true);
        Look log = look(ImageIO.read(new File(TEXTURES + "block/star_log_top.png")), ImageIO.read(new File(TEXTURES + "block/star_log.png")), true);
        Look leaf = look(leaves, leaves, false);
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) scene.set(x, 0, z, soil);
        for (int y = 1; y <= 4; y++) scene.set(0, y, 0, log);
        for (int layer = 0; layer < 4; layer++) {
            int y = 3 + layer, reach = layer < 2 ? 2 : 1;
            for (int x = -reach; x <= reach; x++) {
                for (int z = -reach; z <= reach; z++) {
                    boolean corner = Math.abs(x) == reach && Math.abs(z) == reach;
                    if (corner && (layer == 3 || layer < 2 && (x + z + y) % 2 == 0)) continue;
                    if (!(x == 0 && z == 0 && y <= 4)) scene.set(x, y, z, leaf);
                }
            }
        }
        return scene;
    }

    static void treeSheet() throws IOException {
        String[] columns = {"seed", "leaves", "grown", "seed", "leaves", "grown"};
        int left = 100, top = 70, cellW = 250, cellH = 330;
        BufferedImage img = backdrop(left + cellW * 6, top + cellH * 3);
        Graphics2D g = img.createGraphics();
        GenEmberPreviews.title(g, "Diamondbloom", left, cellW * 3);
        GenEmberPreviews.title(g, "Emeraldbloom", left + cellW * 3, cellW * 3);
        for (int col = 0; col < 6; col++) {
            GenHiResPreviews.text(g, columns[col], left + col * cellW + (cellW - GenHiResPreviews.width(columns[col]) * 2) / 2, 44,
                    new Color(0x9C96BC));
        }
        for (int row = 0; row < SIZES.length; row++) {
            int size = SIZES[row], y = top + row * cellH;
            GenEmberPreviews.rule(g, img.getWidth(), y, size, 140);
            for (int which = 0; which < 2; which++) {
                String name = which == 0 ? "diamondbloom" : "emeraldbloom";
                int x = left + which * cellW * 3 + 20;
                BufferedImage seed = art(name + "_seed", size), leaves = art(name + "_leaves", size);
                g.drawImage(seed, x, y + 16, 208, 208, null);
                GenEmberPreviews.slot(g, seed, x + 68, y + 240);
                for (int i = 0; i < 4; i++) g.drawImage(leaves, x + cellW + i % 2 * 104, y + 16 + i / 2 * 104, 104, 104, null);
                Graphics2D t = (Graphics2D) g.create();
                tree(leaves).draw(t, x + 2 * cellW + 104, y + 236, 20);
                t.dispose();
            }
        }
        g.dispose();
        ImageIO.write(img, "png", new File(OUT, "gem-trees.png"));
    }

    static BufferedImage backdrop(int width, int height) {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0x2B2640));
        g.fillRect(0, 0, width, height);
        g.dispose();
        return img;
    }

    static void relicSheet() throws IOException {
        int cell = 280, left = 110, top = 40, cellH = 350;
        BufferedImage img = backdrop(left + cell * 3, top + cellH * 3);
        Graphics2D g = img.createGraphics();
        GenEmberPreviews.title(g, "void relic", left, cell);
        GenEmberPreviews.title(g, "nova relic", left + cell, cell);
        GenEmberPreviews.title(g, "for scale", left + 2 * cell, cell);
        for (int row = 0; row < SIZES.length; row++) {
            int y = top + row * cellH;
            GenEmberPreviews.rule(g, img.getWidth(), y, SIZES[row], 130);
            for (int col = 0; col < 2; col++) {
                BufferedImage picture = art(col == 0 ? "void_relic" : "nova_relic", SIZES[row]);
                g.drawImage(picture, left + col * cell + 12, y + 8, 256, 256, null);
                GenEmberPreviews.slot(g, picture, left + col * cell + 104, y + 270);
            }
        }
        String[] earlier = {"ember_relic", "current_relic"};
        for (int i = 0; i < earlier.length; i++) {
            BufferedImage picture = ImageIO.read(new File(TEXTURES + "item/" + earlier[i] + ".png"));
            g.drawImage(picture, left + 2 * cell + 76, top + 12 + i * 165, 128, 128, null);
            GenHiResPreviews.text(g, earlier[i].replace('_', ' '), left + 2 * cell + 60, top + 146 + i * 165, new Color(0x9C96BC));
        }
        g.dispose();
        ImageIO.write(img, "png", new File(OUT, "relics.png"));
    }

    // ---------------------------------------------------------------- the void Nether

    /** A lump of one rock with specks of others, roughly round, its top at y. */
    static void rock(Scene scene, int cx, int y, int cz, double r, Look body, Look speck, int every, Random random) {
        int reach = (int) Math.ceil(r);
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dy = -reach; dy <= 0; dy++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    double d = Math.sqrt(dx * dx + dy * dy * 1.6 + dz * dz);
                    if (d > r + random.nextDouble() * 0.6 - 0.3) continue;
                    scene.set(cx + dx, y + dy, cz + dz, speck != null && random.nextInt(every) == 0 ? speck : body);
                }
            }
        }
    }

    static void netherSheet() throws IOException {
        Look netherrack = look("netherrack"), quartz = look("nether_quartz_ore"), gold = look("nether_gold_ore"),
                soul = look("soul_sand"), glow = look("glowstone"), magma = look("magma"), black = look("blackstone"),
                debris = look(block("ancient_debris_top"), block("ancient_debris_side"), true), brick = look("nether_bricks"),
                gilded = look("gilded_blackstone"), polished = look("polished_blackstone_bricks"), obsidian = look("obsidian"),
                spawner = look(block("spawner"), block("spawner"), false);
        BufferedImage portalFace = block("nether_portal");
        Look portal = look(portalFace, portalFace, false);
        Random random = new Random(7);

        BufferedImage img = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setPaint(new GradientPaint(0, 0, new Color(0x14040A), 0, 720, new Color(0x3C0F0C)));
        g.fillRect(0, 0, 1280, 720);
        for (int i = 0; i < 420; i++) {
            g.setColor(new Color(255, 90 + random.nextInt(90), 40, 40 + random.nextInt(120)));
            int d = random.nextInt(6) == 0 ? 3 : 2;
            g.fillRect(random.nextInt(1280), random.nextInt(720), d, d);
        }

        Scene far = new Scene(); // a fortress bridge and a bastion, a long way off
        for (int i = -9; i <= 9; i++) {
            for (int w = -1; w <= 1; w++) far.set(i, 0, w, brick);
            if (i % 2 == 0) {
                far.set(i, 1, -1, brick);
                far.set(i, 1, 1, brick);
            }
            if (i % 6 == 0) for (int down = 1; down <= 7; down++) far.set(i, -down, 0, brick);
        }
        for (int x = 9; x <= 13; x++) for (int z = -2; z <= 2; z++) for (int y = 0; y <= 3; y++) {
            boolean wall = x == 9 || x == 13 || z == -2 || z == 2;
            if (y == 0 || wall && !(y == 2 && (x + z) % 2 == 0)) far.set(x, y, z, brick);
        }
        far.set(-4, 1, 0, spawner);
        far.draw(g, 300, 190, 9);

        Scene bastion = new Scene();
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                bastion.set(x, 0, z, (x + z) % 3 == 0 ? black : polished);
                boolean wall = Math.abs(x) == 4 || Math.abs(z) == 4;
                for (int y = 1; y <= 5 && wall; y++) {
                    if (random.nextInt(9) < 7 - y / 2) bastion.set(x, y, z, random.nextInt(9) == 0 ? gilded : y % 3 == 0 ? polished : black);
                }
            }
        }
        for (int y = 1; y <= 7; y++) bastion.set(-4, y, -4, black);
        rock(bastion, 0, -1, 0, 3.6, black, null, 1, random);
        bastion.draw(g, 1050, 165, 9);

        Scene near = new Scene();
        Scene home = new Scene(); // where the player arrives
        rock(home, 0, 0, 0, 6.2, netherrack, quartz, 14, random);
        for (int x = 1; x <= 4; x++) {
            for (int z = -2; z <= 2; z++) home.set(x, 0, z, soul);
        }
        for (int y = 1; y <= 5; y++) {
            for (int z = -2; z <= 1; z++) home.set(-3, y, z, y == 1 || y == 5 || z == -2 || z == 1 ? obsidian : portal);
        }
        home.set(-1, 0, 4, magma);
        home.set(0, 0, 4, magma);
        for (int[] p : new int[][] {{-2, -4}, {-1, -4}, {-1, -5}}) home.set(p[0], 1, p[1], glow);
        home.draw(g, 640, 390, 17);
        BufferedImage wart = block("nether_wart_stage2");
        for (int[] p : new int[][] {{2, -1}, {2, 1}, {3, 0}, {4, -1}, {4, 1}}) { // plants stand up out of the soul sand
            double a = 17, sx = 640 + (p[0] - p[1]) * a, sy = 390 + (p[0] + p[1]) * a / 2 - a;
            g.drawImage(wart, (int) (sx - a * 0.8), (int) (sy - a * 1.4), (int) (a * 1.6), (int) (a * 1.6), null);
        }

        Scene rocks = new Scene();
        rock(rocks, 0, 0, 0, 3.6, netherrack, quartz, 6, random);
        rocks.draw(g, 175, 400, 12);
        Scene rocks2 = new Scene();
        rock(rocks2, 0, 0, 0, 2.6, netherrack, gold, 5, random);
        rocks2.draw(g, 300, 545, 12);
        Scene lights = new Scene();
        rock(lights, 0, 0, 0, 2.4, soul, glow, 4, random);
        lights.draw(g, 1110, 370, 12);
        Scene dark = new Scene();
        rock(dark, 0, 0, 0, 3.0, black, debris, 12, random);
        dark.set(0, 1, 1, debris);
        dark.draw(g, 990, 545, 12);

        BufferedImage over = new BufferedImage(640, 360, BufferedImage.TYPE_INT_ARGB);
        Graphics2D t = over.createGraphics();
        label(t, 150, 12, "Fortresses still float here:", "blazes, wither skeletons, nether wart");
        label(t, 525, 12, "So do bastions:", "piglins and loot");
        label(t, 88, 232, "Quartz rocks", null);
        label(t, 150, 312, "Gold rocks", null);
        label(t, 555, 217, "Soul sand and glowstone", null);
        label(t, 495, 312, "Dark rocks:", "rare ancient debris");
        label(t, 320, 334, "Your arrival island", null);
        t.dispose();
        g.drawImage(over, 0, 0, 1280, 720, null);
        g.dispose();
        ImageIO.write(img, "png", new File(OUT, "void-nether.png"));
    }

    static void label(Graphics2D g, int cx, int y, String first, String second) {
        GenPreviews.draw(g, first, cx - GenPreviews.textWidth(first) / 2, y, GenPreviews.PEACH);
        if (second != null) GenPreviews.draw(g, second, cx - GenPreviews.textWidth(second) / 2, y + 11, GenPreviews.WHITE);
    }

    // ---------------------------------------------------------------- the star map

    record Star(String id, double x, double y, boolean big, String parent, String icon, String title, String needs, String reward) {}

    /** id, column, row, size, the star before it, icon, name, what it takes, what it gives. */
    static final String STARS = """
            voidrelic|0|0|big|-|void:void_relic|The Void Relic|1 Void Relic|1 emerald
            portal|1|0|.|voidrelic|mc:block/obsidian!|Into the Red|10 obsidian|1 flint and steel
            rocks|2|0|.|portal|mc:block/netherrack!|Drifting Rocks|64 netherrack|8 bread
            quartz|3|0|.|rocks|mc:item/quartz|White Veins|32 quartz|8 iron ingots
            blaze|4|0|.|quartz|mc:item/blaze_rod|Fortress Fire|8 blaze rods|8 gold ingots
            soulsand|5|0|.|blaze|mc:block/soul_sand!|Grasping Sand|4 soul sand|16 coal
            skulls|6|0|.|soulsand|skull|Three Skulls|3 wither skulls|them back
            wither|7.5|0|big|skulls|mc:item/nether_star|The Wither|1 nether star|it back
            eyes|5|1.6|.|blaze|mc:item/ender_eye|Watching Eyes|12 eyes of ender|them back
            frames|6|1.6|.|eyes|frame|Build a Door|12 portal frames|them back
            endstone|7|1.6|.|frames|mc:block/end_stone!|The Other Side|64 end stone|16 ender pearls
            dragon|8|1.6|big|endstone|mc:item/dragon_breath|Dragon's Breath|4 dragon's breath|16 ender pearls
            voidgate|10|1.6|big|dragon|mc:item/nether_star|The Void Gate|4 Nexium ingots|1 diamond, Nova Relic
            terminal|1|-1.6|.|voidrelic|nx:block/crafting_terminal|One Big Chest|1 crafting terminal|it back
            diskdrive|2|-1.6|.|terminal|nx:block/disk_drive|Disk Drive|1 disk drive|it back
            disk|3|-1.6|.|diskdrive|nx:item/16k_storage_disk|First Disk|1 16k disk|it back
            controller|4|-1.6|.|disk|nx:block/drawer_controller|All the Drawers|1 drawer controller|it back
            bigdisk|5|-1.6|.|controller|nx:item/64k_storage_disk|A Bigger Disk|1 64k disk|it back
            input|6|-1.6|.|bigdisk|nx:block/dimensional_input|Send It Home|1 dimensional input|it back
            output|7|-1.6|.|input|nx:block/dimensional_output|Received|1 dimensional output|it back
            anchor|8|-1.6|.|output|nx:block/dimensional_anchor|Stay Awake|1 dimensional anchor|it back
            diamondbloom|1|3.2|.|voidrelic|void:diamondbloom_seed|A Hard Tree|1 Diamondbloom Seed|8 bone meal
            diamonds|2|3.2|.|diamondbloom|nx:item/diamond_nugget|Diamond Harvest|36 diamond nuggets|8 lapis lazuli
            emeraldbloom|3|3.2|.|diamonds|void:emeraldbloom_seed|A Green Tree|1 Emeraldbloom Seed|8 bone meal
            emeralds|4|3.2|.|emeraldbloom|mc:item/emerald|Emerald Harvest|8 emeralds|16 redstone
            barter|5|3.2|.|emeralds|nx:block/piglin_barter|Fair Trade|1 Piglin Barter Farm|it back
            netherite|6|3.2|.|barter|mc:item/netherite_ingot|Old Debris|1 netherite ingot|8 gold ingots
            nexium|7|3.2|big|netherite|nx:item/nexium_ingot|Nexium|1 Nexium ingot|it back
            temppad|8|3.2|.|nexium|nx:item/temppad|Doorways|1 Temppad|it back""";

    static List<Star> stars() {
        List<Star> out = new ArrayList<>();
        for (String line : STARS.split("\n")) {
            String[] p = line.strip().split("\\|");
            out.add(new Star(p[0], Double.parseDouble(p[1]), Double.parseDouble(p[2]), p[3].equals("big"), p[4], p[5], p[6], p[7], p[8]));
        }
        return out;
    }

    static BufferedImage icon(String spec) throws IOException {
        if (spec.startsWith("void:")) return art(spec.substring(5), 16);
        if (spec.equals("frame")) {
            BufferedImage side = block("end_portal_frame_side");
            return GenPreviews.block(block("end_portal_frame_top"), side, side, new double[][] {{0, 0, 0, 16, 13, 16}});
        }
        if (spec.equals("skull")) {
            BufferedImage skin = GenPreviews.read(minecraft, "assets/minecraft/textures/entity/skeleton/wither_skeleton.png");
            BufferedImage[] faces = new BufferedImage[3];
            int[][] at = {{8, 0}, {8, 8}, {0, 8}};
            for (int i = 0; i < 3; i++) {
                faces[i] = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = faces[i].createGraphics();
                g.drawImage(skin.getSubimage(at[i][0], at[i][1], 8, 8), 0, 0, 16, 16, null);
                g.dispose();
            }
            return GenPreviews.block(faces[0], faces[1], faces[2], new double[][] {{1, 0, 1, 15, 14, 15}});
        }
        return GenEmberPreviews.icon(spec);
    }

    /** The chart as the game shows it at GUI scale 2, part way through the chapter. */
    static void chart() throws IOException {
        List<Star> stars = stars();
        Map<String, Star> byId = new LinkedHashMap<>();
        for (Star s : stars) byId.put(s.id(), s);
        List<String> lit = List.of("voidrelic", "portal", "rocks", "terminal");

        BufferedImage screen = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_ARGB);
        Graphics2D big = screen.createGraphics();
        big.drawImage(ImageIO.read(new File(TEXTURES + "gui/chart/sky.png")), 0, 0, 1280, 720, null);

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

        BufferedImage reward = ImageIO.read(new File(TEXTURES + "gui/chart/reward_marker.png"));
        for (Star s : stars) {
            boolean done = lit.contains(s.id()), open = !done && (s.parent().equals("-") || lit.contains(s.parent()));
            String state = done ? "lit" : open ? "open" : "locked";
            BufferedImage node = ImageIO.read(new File(TEXTURES + "gui/chart/node_" + (s.big() ? "big_" : "") + state + ".png"));
            int cx = x(originX, s) * 2, cy = y(originY, s) * 2;
            big.drawImage(node, cx - 32, cy - 32, 64, 64, null);
            BufferedImage icon = icon(s.icon());
            big.drawImage(done || open ? icon : GenPreviews.dim(icon), cx - 16, cy - 16, 32, 32, null);
            if (s.id().equals("rocks")) big.drawImage(reward, cx + 6, cy - 38, 32, 32, null);
        }

        BufferedImage over = new BufferedImage(640, 360, BufferedImage.TYPE_INT_ARGB);
        g = over.createGraphics();
        Star hover = byId.get("diamondbloom");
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
        String[][] rows = {{"Story", null}, {"I. Driftwood", "27/27"}, {"II. Ember", "25/25"}, {"III. Current", "27/27"},
                {"IV. Void", lit.size() + "/" + stars.size()}, {"V. Supernova", ""}, {"Growth", null}, {"Star Trees", ""},
                {"Production", null}, {"Sieving", ""}, {"Storage & Power", null}, {"Nexium", ""}, {"Challenges", null}, {"Trophies", ""}};
        int y = 30;
        for (String[] row : rows) {
            if (row[1] == null) {
                y += 4;
                GenPreviews.draw(g, row[0], 12, y, GenPreviews.TEAL);
            } else {
                if (row[0].equals("IV. Void")) {
                    g.setColor(new Color(47, 214, 207, 60));
                    g.fillRect(9, y - 3, 122, 14);
                }
                GenPreviews.draw(g, row[0], 18, y, row[1].isEmpty() ? GenPreviews.GREY : GenPreviews.WHITE);
                if (!row[1].isEmpty()) GenPreviews.draw(g, row[1], 128 - GenPreviews.textWidth(row[1]), y, GenPreviews.GREY);
            }
            y += 16;
        }
        GenPreviews.draw(g, "IV. Void", 150, 12, GenPreviews.WHITE);
        GenPreviews.draw(g, lit.size() + " of " + stars.size() + " stars lit", 150, 24, GenPreviews.GREY);
        g.setColor(new Color(0x2A2350));
        g.fillRect(470, 16, 156, 6);
        g.setColor(GenPreviews.TEAL);
        g.fillRect(470, 16, 156 * lit.size() / stars.size(), 6);
        GenPreviews.panel(g, 142, 272, 494, 84);
        GenPreviews.draw(g, hover.title(), 190, 280, GenPreviews.PEACH);
        GenPreviews.draw(g, "A Stonebloom Seed and four diamond nuggets. Its leaves drop", 190, 294, GenPreviews.WHITE);
        GenPreviews.draw(g, "diamond nuggets to your crook.", 190, 306, GenPreviews.WHITE);
        GenPreviews.draw(g, "Needs", 190, 324, GenPreviews.GREY);
        GenPreviews.draw(g, "x1", 246, 324, GenPreviews.WHITE);
        GenPreviews.draw(g, "Reward", 290, 324, GenPreviews.GREY);
        GenPreviews.draw(g, "x8", 352, 324, GenPreviews.WHITE);
        GenPreviews.draw(g, "Right-click a star to pin it", 190, 342, GenPreviews.GREY);
        g.dispose();
        big.drawImage(over, 0, 0, 1280, 720, null);
        big.drawImage(icon(hover.icon()), 300, 560, 64, 64, null);
        big.drawImage(icon(hover.icon()), 452, 639, 32, 32, null);
        big.drawImage(icon("mc:item/bone_meal"), 664, 639, 32, 32, null);
        big.dispose();
        ImageIO.write(screen, "png", new File(OUT, "star-chart-void.png"));
    }

    static int x(int origin, Star s) {
        return origin + (int) Math.round(s.x() * 44);
    }

    static int y(int origin, Star s) {
        return origin + (int) Math.round(s.y() * 36);
    }
}
