import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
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
 * Art, tree, trophy and star map for chapter V (Supernova), drawn into docs/previews/supernova, with the approved 16 by 16 art copied
 * into the mod.
 * Run: java tools/GenNovaPreviews.java &lt;minecraft-client.jar&gt; &lt;nexium.jar&gt;
 */
public class GenNovaPreviews {
    static final File OUT = new File("docs/previews/supernova");
    static final int[] SIZES = {16, 32, 64};
    static final String[] ART = {"supernova_seed", "supernova_leaves", "supernova_log", "supernova_heart"};

    static final int[] NOVA = {0x3A2204, 0x8A5A08, 0xB07A10, 0xE8B42A, 0xFFE06A, 0xFFFFFF};
    static final int[] FLARE = {0x2A0B2E, 0x5A1A5A, 0x8A2A7A, 0xC44A8A, 0xF07A8A, 0xFFC0A0};
    static final int[] BARK = {0x0B0712, 0x191129, 0x261B41, 0x342756, 0x47376C, 0x5E4A8A};

    public static void main(String[] args) throws IOException {
        GenVoidPreviews.minecraft = new ZipFile(args[0]);
        GenVoidPreviews.nexium = new ZipFile(args[1]);
        GenPreviews.minecraft = GenEmberPreviews.minecraft = GenVoidPreviews.minecraft;
        GenPreviews.nexium = GenEmberPreviews.nexium = GenVoidPreviews.nexium;
        GenPreviews.font = GenPreviews.read(GenVoidPreviews.minecraft, "assets/minecraft/textures/font/ascii.png");
        GenHiResPreviews.font = GenPreviews.font;
        OUT.mkdirs();
        for (int size : SIZES) {
            for (String name : ART) ImageIO.write(art(name, size, false), "png", new File(OUT, name + "_" + size + ".png"));
            ImageIO.write(logTop(size), "png", new File(OUT, "supernova_log_top_" + size + ".png"));
            ImageIO.write(gold(size), "png", new File(OUT, "trophy_gold_" + size + ".png"));
            ImageIO.write(stone(size), "png", new File(OUT, "trophy_base_" + size + ".png"));
        }
        blockSheet();
        treeSheet();
        trophySheet();
        chart();
        approved();
    }

    /** The art the owner approved, at 16 by 16, copied into the mod. */
    static void approved() throws IOException {
        Map<String, String> art = new LinkedHashMap<>();
        art.put("supernova_seed", "supernova_sapling");
        for (String same : new String[] {"supernova_leaves", "supernova_log", "supernova_log_top", "supernova_heart", "trophy_gold",
                "trophy_base"}) {
            art.put(same, same);
        }
        for (Map.Entry<String, String> each : art.entrySet()) {
            ImageIO.write(load(each.getKey(), 16), "png", new File(GenVoidPreviews.TEXTURES + "block/" + each.getValue() + ".png"));
        }
    }

    static BufferedImage load(String name, int size) throws IOException {
        return ImageIO.read(new File(OUT, name + "_" + size + ".png"));
    }

    // ---------------------------------------------------------------- the art

    static BufferedImage art(String name, int size, boolean unused) {
        if (name.equals("supernova_seed")) return size == 16 ? seed16() : seed(size);
        if (name.equals("supernova_leaves")) return leaves(size);
        if (name.equals("supernova_log")) return log(size);
        return heart(size);
    }

    static BufferedImage seed16() {
        String[] crown = {".......11.......", "..6....10....6..", "...2..1001..2...", "....21000012....", ".22110000001122.",
                "....21000012....", "...2..1001..2...", "..6....52....6.."};
        String[] rows = new String[16];
        System.arraycopy(crown, 0, rows, 0, 8);
        System.arraycopy(GenEmberPreviews.STEM_16, 0, rows, 8, 8);
        return GenEmberPreviews.rows("0123456", new int[] {NOVA[5], NOVA[4], NOVA[3], 0x2FD6CF, 0x17877F, 0x45405F, FLARE[3]}, rows);
    }

    static BufferedImage seed(int size) {
        GenHiResPreviews.size = size;
        GenHiResPreviews.material = new int[size][size][];
        GenHiResPreviews.light = new double[size][size];
        GenHiResPreviews.edged = new boolean[size][size];
        GenHiResPreviews.plant();
        GenEmberPreviews.paint(FLARE, true, (x, y) -> { // the corona behind the star
            double d = Math.hypot(x - 32, y - 18);
            return d > 11 ? -1 : GenVoidPreviews.clamp(1.1 - d / 14);
        });
        GenHiResPreviews.star(32, 18, 17, NOVA);
        GenHiResPreviews.star(32, 18, 8, GenHiResPreviews.STRING);
        GenHiResPreviews.star(13, 9, 5, FLARE);
        GenHiResPreviews.star(52, 28, 4, FLARE);
        GenHiResPreviews.star(50, 6, 4, GenHiResPreviews.STRING);
        return GenHiResPreviews.render();
    }

    /** Glowing foliage: magenta to peach, with little four-point stars in it. The same picture at any size, finer as it grows. */
    static BufferedImage leaves(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Random r = new Random(73);
        int k = size / 16;
        // clumps a few pixels across, lit from the top left
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) img.setRGB(x, y, 0xFF000000 | FLARE[1]);
        }
        for (int i = 0; i < 70 * k; i++) {
            int cx = r.nextInt(size), cy = r.nextInt(size), rad = Math.max(1, k + r.nextInt(k + 1) / 2);
            int tone = 1 + r.nextInt(4);
            for (int dy = -rad; dy <= rad; dy++) {
                for (int dx = -rad; dx <= rad; dx++) {
                    if (Math.abs(dx) + Math.abs(dy) > rad) continue;
                    int shade = Math.max(0, Math.min(5, tone + (dx + dy < -rad / 2 ? 1 : dx + dy > rad / 2 ? -1 : 0)));
                    img.setRGB((cx + dx + size) % size, (cy + dy + size) % size, 0xFF000000 | FLARE[shade]);
                }
            }
        }
        for (int i = 0; i < 26 * k; i++) img.setRGB(r.nextInt(size), r.nextInt(size), 0); // gaps the sky shows through
        for (int[] s : new int[][] {{3, 3}, {11, 5}, {6, 11}, {13, 13}}) {
            sparkle(img, s[0] * k + k / 2, s[1] * k + k / 2, Math.max(1, k + (k > 1 ? k / 2 : 0)));
        }
        return img;
    }

    static void sparkle(BufferedImage img, int cx, int cy, int arm) {
        int size = img.getWidth();
        for (int i = -arm; i <= arm; i++) {
            int tone = i == 0 ? NOVA[5] : Math.abs(i) <= arm / 2 ? NOVA[4] : NOVA[3];
            img.setRGB((cx + i + size) % size, cy, 0xFF000000 | tone);
            img.setRGB(cx, (cy + i + size) % size, 0xFF000000 | tone);
        }
    }

    /** Dark indigo bark in upright ridges, with veins of light running up it. */
    static BufferedImage log(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Random r = new Random(19);
        int k = size / 16;
        int[] ridge = {2, 3, 1, 2, 4, 3, 1, 2, 3, 4, 2, 1, 3, 2, 4, 1};
        for (int x = 0; x < size; x++) {
            int tone = ridge[x / k];
            for (int y = 0; y < size; y++) {
                int t = tone + (r.nextInt(5) == 0 ? -1 : r.nextInt(9) == 0 ? 1 : 0) + (k > 1 && x % k == 0 ? 1 : 0);
                img.setRGB(x, y, 0xFF000000 | BARK[Math.max(0, Math.min(5, t))]);
            }
        }
        for (int vein = 0; vein < 2; vein++) {
            double x = (vein == 0 ? 4.5 : 11.5) * k, phase = vein * 2.4;
            for (int y = 0; y < size; y++) {
                int at = (int) Math.round(x + Math.sin(y * 2 * Math.PI / size + phase) * 1.4 * k);
                int bright = (y / k + vein * 3) % 6;
                img.setRGB((at + size) % size, y, 0xFF000000 | NOVA[bright == 0 ? 5 : bright < 3 ? 4 : 3]);
                if (k > 1) img.setRGB((at + 1 + size) % size, y, 0xFF000000 | NOVA[2]);
            }
        }
        return img;
    }

    static BufferedImage logTop(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double u = (x + 0.5) / size * 16 - 8, v = (y + 0.5) / size * 16 - 8, d = Math.max(Math.abs(u), Math.abs(v));
                int c = d > 7 ? BARK[(x + y) % 3 == 0 ? 2 : 3] : d < 2 ? NOVA[d < 1 ? 5 : 4] : ((int) d % 2 == 0 ? NOVA[1] : BARK[4]);
                img.setRGB(x, y, 0xFF000000 | c);
            }
        }
        return img;
    }

    /** The heart of the tree: a small sun held in a dark frame, with a corona round it. */
    static BufferedImage heart(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double u = (x + 0.5) / size * 16 - 8, v = (y + 0.5) / size * 16 - 8, d = Math.hypot(u, v);
                double edge = Math.max(Math.abs(u), Math.abs(v));
                double turn = Math.sin(Math.atan2(v, u) * 6 + d);
                double ray = Math.pow(Math.abs(u), 0.6) + Math.pow(Math.abs(v), 0.6);
                int c;
                if (edge > 7) c = BARK[u + v < 0 ? 4 : 2];
                else if (ray < 2.2) c = NOVA[5];
                else if (ray < 3.7) c = NOVA[4];
                else if (d < 3.4) c = NOVA[3];
                else if (d < 4.8) c = turn > 0.2 ? NOVA[3] : FLARE[4];
                else if (d < 6.3) c = turn > 0.5 ? FLARE[4] : FLARE[3];
                else c = turn > 0.7 ? FLARE[3] : FLARE[1];
                img.setRGB(x, y, 0xFF000000 | c);
            }
        }
        return img;
    }

    static BufferedImage gold(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Random r = new Random(5);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double u = (x + 0.5) / size, v = (y + 0.5) / size;
                double shine = Math.sin((u + v) * Math.PI * 2.5);
                int t = shine > 0.8 ? 5 : shine > 0.2 ? 4 : shine > -0.5 ? 3 : 2;
                if (r.nextInt(size) == 0) t = 5;
                img.setRGB(x, y, 0xFF000000 | NOVA[t]);
            }
        }
        return img;
    }

    static BufferedImage stone(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Random r = new Random(11);
        int k = size / 16;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int u = x / k, v = y / k; // a gold rim round the top of the base
                boolean trim = u >= 2 && u <= 13 && v >= 2 && v <= 13 && (u == 2 || u == 13 || v == 2 || v == 13);
                int c = trim ? NOVA[(x / k) % 4 == 0 ? 4 : 3] : BARK[1 + r.nextInt(3)];
                if (!trim && r.nextInt(40) == 0) c = 0x2FD6CF;
                img.setRGB(x, y, 0xFF000000 | c);
            }
        }
        return img;
    }

    // ---------------------------------------------------------------- blocks and boxes

    /** A block of a model in sixteenths, and the texture its faces are cut from. */
    record Box(double x0, double y0, double z0, double x1, double y1, double z1, BufferedImage texture) {}

    /** Draws boxes as seen from the corner, the far ones first. a is half a block's width on the screen. */
    static void boxes(Graphics2D g, List<Box> list, double atX, double atY, double a) {
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        List<Box> order = new ArrayList<>(list);
        order.sort((p, q) -> Double.compare(p.x0 + p.x1 + p.y0 + p.y1 + p.z0 + p.z1, q.x0 + q.x1 + q.y0 + q.y1 + q.z0 + q.z1));
        for (Box b : order) {
            BufferedImage t = b.texture();
            face(g, t, b.x0, b.z0, b.x1, b.z1, 1.0, at(atX, atY, a, b.x0, b.y1, b.z0), at(atX, atY, a, b.x1, b.y1, b.z0),
                    at(atX, atY, a, b.x0, b.y1, b.z1));
            face(g, t, b.x0, 16 - b.y1, b.x1, 16 - b.y0, 0.78, at(atX, atY, a, b.x0, b.y1, b.z1), at(atX, atY, a, b.x1, b.y1, b.z1),
                    at(atX, atY, a, b.x0, b.y0, b.z1));
            face(g, t, 16 - b.z1, 16 - b.y1, 16 - b.z0, 16 - b.y0, 0.56, at(atX, atY, a, b.x1, b.y1, b.z1),
                    at(atX, atY, a, b.x1, b.y1, b.z0), at(atX, atY, a, b.x1, b.y0, b.z1));
        }
    }

    static double[] at(double atX, double atY, double a, double x, double y, double z) {
        return new double[] {atX + (x - z) / 16 * a, atY + (x + z) / 32 * a - y / 16 * a};
    }

    static void face(Graphics2D g, BufferedImage texture, double u0, double v0, double u1, double v1, double shade, double[] origin,
            double[] across, double[] down) {
        double k = texture.getWidth() / 16.0;
        int x = (int) Math.max(0, Math.min(15.99, u0) * k), y = (int) Math.max(0, Math.min(15.99, v0) * k);
        int w = (int) Math.max(1, Math.round((u1 - u0) * k)), h = (int) Math.max(1, Math.round((v1 - v0) * k));
        w = Math.min(w, texture.getWidth() - x);
        h = Math.min(h, texture.getHeight() - y);
        BufferedImage cut = GenVoidPreviews.shade(texture.getSubimage(x, y, w, h), shade);
        g.drawImage(cut, new AffineTransform((across[0] - origin[0]) * 1.01 / w, (across[1] - origin[1]) * 1.01 / w,
                (down[0] - origin[0]) * 1.01 / h, (down[1] - origin[1]) * 1.01 / h, origin[0], origin[1]), null);
    }

    static List<Box> trophy(int size) throws IOException {
        BufferedImage gold = load("trophy_gold", size), base = load("trophy_base", size), heart = load("supernova_heart", size);
        return List.of(
                new Box(2, 0, 2, 14, 2, 14, base),
                new Box(4, 2, 4, 12, 3, 12, gold),
                new Box(7, 3, 7, 9, 7, 9, gold),
                // the star: a heart with a long point out of every side
                new Box(5.5, 7, 5.5, 10.5, 12, 10.5, heart),
                new Box(3.5, 8.5, 7, 5.5, 10.5, 9, gold),
                new Box(1.5, 9, 7.5, 3.5, 10, 8.5, gold),
                new Box(10.5, 8.5, 7, 12.5, 10.5, 9, gold),
                new Box(12.5, 9, 7.5, 14.5, 10, 8.5, gold),
                new Box(7, 8.5, 3.5, 9, 10.5, 5.5, gold),
                new Box(7.5, 9, 1.5, 8.5, 10, 3.5, gold),
                new Box(7, 8.5, 10.5, 9, 10.5, 12.5, gold),
                new Box(7.5, 9, 12.5, 8.5, 10, 14.5, gold),
                new Box(7, 12, 7, 9, 14, 9, gold),
                new Box(7.5, 14, 7.5, 8.5, 16, 8.5, gold));
    }

    // ---------------------------------------------------------------- the sheets

    static BufferedImage backdrop(int width, int height) {
        return GenVoidPreviews.backdrop(width, height);
    }

    static void blockSheet() throws IOException {
        String[] titles = {"Supernova Seed", "Supernova Leaves", "Supernova Wood", "Supernova Heart"};
        int cell = 290, left = 110, top = 44, cellH = 360;
        BufferedImage img = backdrop(left + cell * 4, top + cellH * 3);
        Graphics2D g = img.createGraphics();
        for (int col = 0; col < 4; col++) GenEmberPreviews.title(g, titles[col], left + col * cell, cell);
        for (int row = 0; row < SIZES.length; row++) {
            int size = SIZES[row], y = top + row * cellH;
            GenEmberPreviews.rule(g, img.getWidth(), y, size, 130);
            for (int col = 0; col < 4; col++) {
                BufferedImage picture = load(ART[col], size);
                int x = left + col * cell + 17;
                g.drawImage(picture, x, y + 10, 256, 256, null);
                if (col == 0) {
                    GenEmberPreviews.slot(g, picture, x + 92, y + 276);
                } else {
                    BufferedImage end = col == 2 ? load("supernova_log_top", size) : picture;
                    Graphics2D o = (Graphics2D) g.create();
                    boxes(o, List.of(new Box(0, 0, 0, 16, 16, 16, picture)), x + 128, y + 312, 40);
                    face(o, end, 0, 0, 16, 16, 1.0, at(x + 128, y + 312, 40, 0, 16, 0), at(x + 128, y + 312, 40, 16, 16, 0),
                            at(x + 128, y + 312, 40, 0, 16, 16));
                    o.dispose();
                }
            }
        }
        g.dispose();
        ImageIO.write(img, "png", new File(OUT, "blocks.png"));
    }

    /** The grown tree: a thick trunk, a wide glowing crown, and the heart hanging under the front of it. */
    static GenVoidPreviews.Scene tree() throws IOException {
        GenVoidPreviews.Scene scene = new GenVoidPreviews.Scene();
        BufferedImage bark = load("supernova_log", 16), leaf = load("supernova_leaves", 16);
        GenVoidPreviews.Look log = GenVoidPreviews.look(load("supernova_log_top", 16), bark, true);
        GenVoidPreviews.Look leaves = GenVoidPreviews.look(leaf, leaf, false);
        GenVoidPreviews.Look heart = new GenVoidPreviews.Look(load("supernova_heart", 16), load("supernova_heart", 16),
                load("supernova_heart", 16), true);
        GenVoidPreviews.Look soil = GenVoidPreviews.look(GenVoidPreviews.tint(GenVoidPreviews.block("grass_block_top"), 0x86C45C),
                GenVoidPreviews.block("dirt"), true);
        for (int x = -5; x <= 6; x++) for (int z = -5; z <= 6; z++) scene.set(x, 0, z, soil);
        for (int y = 1; y <= 10; y++) {
            for (int x = 0; x <= 1; x++) for (int z = 0; z <= 1; z++) scene.set(x, y, z, log);
        }
        for (int[] root : new int[][] {{-1, 1, 0}, {0, 1, 2}, {2, 1, 1}, {1, 1, -1}, {-1, 2, 1}, {2, 2, 0}}) {
            scene.set(root[0], root[1], root[2], log);
        }
        for (int[] branch : new int[][] {{-1, 9, 0}, {-2, 10, 0}, {-3, 11, 0}, {2, 9, 1}, {3, 10, 1}, {4, 11, 1}, {0, 10, -1},
                {0, 11, -2}, {1, 10, 2}, {1, 11, 3}}) {
            scene.set(branch[0], branch[1], branch[2], log);
        }
        Random r = new Random(29);
        for (int x = -7; x <= 8; x++) {
            for (int z = -7; z <= 8; z++) {
                for (int y = 9; y <= 18; y++) {
                    double dx = (x - 0.5) / 6.4, dy = (y - 13) / 4.6, dz = (z - 0.5) / 6.4;
                    double d = dx * dx + dy * dy + dz * dz;
                    if (d > 1.0 + r.nextDouble() * 0.16 - 0.1) continue;
                    if (y == 9 && r.nextInt(3) == 0) continue;
                    if (!scene.blocks.containsKey(java.util.List.of(x, y, z))) scene.set(x, y, z, leaves);
                }
            }
        }
        scene.set(4, 9, 4, leaves);
        scene.set(4, 8, 4, heart);
        return scene;
    }

    static void treeSheet() throws IOException {
        BufferedImage img = new BufferedImage(1280, 900, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setPaint(new GradientPaint(0, 0, new Color(0x0C0824), 0, 900, new Color(0x2A1248)));
        g.fillRect(0, 0, 1280, 900);
        Random r = new Random(3);
        for (int i = 0; i < 500; i++) {
            g.setColor(new Color(255, 230, 255, 40 + r.nextInt(150)));
            int d = r.nextInt(9) == 0 ? 3 : 2;
            g.fillRect(r.nextInt(1280), r.nextInt(900), d, d);
        }
        g.setPaint(new RadialGradientPaint(430, 250, 360, new float[] {0f, 0.5f, 1f},
                new Color[] {new Color(255, 190, 120, 110), new Color(220, 80, 160, 60), new Color(220, 80, 160, 0)}));
        g.fillOval(70, -110, 720, 720);
        Graphics2D t = (Graphics2D) g.create();
        tree().draw(t, 430, 640, 19);
        t.dispose();
        double hx = 430, hy = 640 + 4 * 19 - 8 * 19; // where the heart landed
        g.setPaint(new RadialGradientPaint((float) hx, (float) hy, 70, new float[] {0f, 0.35f, 1f},
                new Color[] {new Color(255, 236, 160, 150), new Color(255, 190, 110, 80), new Color(255, 190, 110, 0)}));
        g.fillOval((int) hx - 70, (int) hy - 70, 140, 140);

        // The recipe for the seed, as a crafting grid
        String[] grid = {"mc:block/iron_block!", "mc:item/nether_star", "mc:block/copper_block!",
                "nx:block/compressed_cobblestone", "ours:star_sapling", "mc:block/gold_block!",
                "mc:block/diamond_block!", "ours:stardust", "mc:block/emerald_block!"};
        g.setColor(new Color(0xC6C6C6));
        g.fillRect(828, 120, 420, 270);
        for (int i = 0; i < 9; i++) slot(g, ingredient(grid[i]), 848 + i % 3 * 76, 164 + i / 3 * 72);
        GenHiResPreviews.text(g, "the supernova seed", 848, 136, new Color(0x3F3F3F));
        slot(g, load("supernova_seed", 16), 1140, 236);
        g.setColor(new Color(0x8B8B8B));
        g.fillRect(1088, 268, 34, 8);
        for (int i = 0; i < 8; i++) g.fillRect(1118 + i, 260 + i, 2, 24 - 2 * i);

        String[] notes = {"Plant it on dirt or grass with room above.", "It grows like the other seeds, only slower,",
                "and bone meal helps.", "", "When it opens: a burst of light and sound.", "", "Its heart hangs under the crown. Take it",
                "to the last star, New Dawn, for a trophy.", "", "Each finished world helps the next one.", "Every one, up to 5, adds:",
                "  2 Starseeds, 8 bone meal, 4 bread", "  trees and Auto Sieve 15% faster", "  one click fewer on the hand sieve"};
        for (int i = 0; i < notes.length; i++) GenHiResPreviews.text(g, notes[i], 828, 430 + i * 28, new Color(0xF4EFFF));
        g.dispose();
        ImageIO.write(img, "png", new File(OUT, "supernova-tree.png"));
    }

    static BufferedImage ingredient(String spec) throws IOException {
        if (spec.startsWith("ours:")) {
            String name = spec.substring(5);
            return ImageIO.read(new File(GenVoidPreviews.TEXTURES + (name.equals("stardust") ? "item/" : "block/") + name + ".png"));
        }
        return GenEmberPreviews.icon(spec);
    }

    static void slot(Graphics2D g, BufferedImage picture, int x, int y) {
        g.setColor(new Color(0x373737));
        g.fillRect(x, y, 68, 68);
        g.setColor(new Color(0x8B8B8B));
        g.fillRect(x + 4, y + 4, 60, 60);
        g.drawImage(picture, x + 2, y + 2, 64, 64, null);
    }

    static void trophySheet() throws IOException {
        int cell = 380, top = 50;
        BufferedImage img = backdrop(cell * 3, 400);
        Graphics2D g = img.createGraphics();
        for (int i = 0; i < SIZES.length; i++) {
            GenEmberPreviews.title(g, "textures " + SIZES[i] + " x " + SIZES[i], i * cell, cell);
            Graphics2D t = (Graphics2D) g.create();
            boxes(t, trophy(SIZES[i]), i * cell + cell / 2.0, top + 190, 160);
            t.dispose();
        }
        g.dispose();
        ImageIO.write(img, "png", new File(OUT, "trophy.png"));
    }

    // ---------------------------------------------------------------- the star map

    /** id, column, row, size, the star before it, icon, name, what it takes, what it gives. */
    static final String STARS = """
            novarelic|0|0|big|-|void:nova_relic|The Nova Relic|1 Nova Relic|16 bone meal
            light|1|0|.|novarelic|item:stardust|Light of Starwood|64 stardust|16 bone meal
            weight|2|0|.|light|nx:block/compressed_cobblestone|Weight of Stone|32 compressed cobblestone|16 iron ingots
            iron|3|0|.|weight|mc:block/iron_block!|Iron Harvest|8 iron blocks|8 gold ingots
            copper|4|0|.|iron|mc:block/copper_block!|Copper Harvest|8 copper blocks|16 redstone
            gold|5|0|.|copper|mc:block/gold_block!|Gold Harvest|8 gold blocks|4 emeralds
            diamond|6|0|.|gold|mc:block/diamond_block!|Diamond Heart|2 diamond blocks|8 ender pearls
            emerald|7|0|.|diamond|mc:block/emerald_block!|Emerald Heart|2 emerald blocks|8 gold ingots
            seed|8.3|0|big|emerald|nova:supernova_seed|The Supernova Seed|1 Supernova Seed|it back
            heart|9.4|0|.|seed|nova:supernova_heart|A Star Is Born|1 Supernova Heart|it back
            newdawn|10.5|0|big|heart|mc:item/nether_star|New Dawn|1 Supernova Heart|the Supernova Trophy
            netheriteaiot|1|-1.7|.|novarelic|nx:item/netherite_aiot|The Old Tool|1 netherite AIOT|it back
            aiot|2|-1.7|.|netheriteaiot|nx:item/nexium_aiot|One Tool|1 Nexium AIOT|it back
            jetpack|3|-1.7|.|aiot|nx:item/jetpack|Lift Off|1 diamond jetpack|it back
            flight|4|-1.7|big|jetpack|nx:item/nexium_jetpack|Flight|1 Nexium jetpack|it back
            reactor|5|-1.7|.|flight|nx:block/redstone_reactor|Reactor|1 redstone reactor|it back
            sun|6|-1.7|.|reactor|nx:block/nexium_solar_panel|Bottled Sun|1 Nexium solar panel|it back
            charge|7|-1.7|.|sun|nx:block/nexium_battery|Full Charge|1 Nexium battery|it back
            vault|8|-1.7|.|charge|nx:item/nexium_storage_disk|Endless Shelves|1 Nexium disk|it back
            block|1|1.7|.|novarelic|nx:block/nexium_block|A Solid Block|1 Nexium block|it back
            barrel|2|1.7|.|block|nx:block/nexium_barrel|Bottomless|1 Nexium barrel|it back
            armor|3|1.7|.|barrel|nx:item/nexium_chestplate|Dressed in Stars|1 Nexium chestplate|it back
            beacon|4|1.7|.|armor|mc:block/beacon!|A Light Above|1 beacon|it back
            egg|5|1.7|.|beacon|mc:block/dragon_egg!|The Last Egg|1 dragon egg|it back
            wings|6|1.7|big|egg|mc:item/elytra|Borrowed Wings|1 elytra|it back""";

    static List<GenVoidPreviews.Star> stars() {
        List<GenVoidPreviews.Star> out = new ArrayList<>();
        for (String line : STARS.split("\n")) {
            String[] p = line.strip().split("\\|");
            out.add(new GenVoidPreviews.Star(p[0], Double.parseDouble(p[1]), Double.parseDouble(p[2]), p[3].equals("big"), p[4], p[5], p[6],
                    p[7], p[8]));
        }
        return out;
    }

    static BufferedImage icon(String spec) throws IOException {
        if (spec.startsWith("void:")) return ImageIO.read(new File(GenVoidPreviews.TEXTURES + "item/" + spec.substring(5) + ".png"));
        if (spec.startsWith("item:")) return ImageIO.read(new File(GenVoidPreviews.TEXTURES + "item/" + spec.substring(5) + ".png"));
        if (spec.equals("nova:supernova_heart")) {
            BufferedImage heart = load("supernova_heart", 16);
            return GenPreviews.block(heart, heart, heart, new double[][] {{0, 0, 0, 16, 16, 16}});
        }
        if (spec.startsWith("nova:")) return load(spec.substring(5), 16);
        return GenEmberPreviews.icon(spec);
    }

    /** The chart as the game shows it at GUI scale 2, part way through the chapter, after one New Dawn. */
    static void chart() throws IOException {
        List<GenVoidPreviews.Star> stars = stars();
        Map<String, GenVoidPreviews.Star> byId = new LinkedHashMap<>();
        for (GenVoidPreviews.Star s : stars) byId.put(s.id(), s);
        List<String> lit = List.of("novarelic", "light", "weight", "iron", "netheriteaiot", "block", "barrel");

        BufferedImage screen = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_ARGB);
        Graphics2D big = screen.createGraphics();
        big.drawImage(ImageIO.read(new File(GenVoidPreviews.TEXTURES + "gui/chart/sky.png")), 0, 0, 1280, 720, null);

        double minX = 0, maxX = 0, minY = 0, maxY = 0;
        for (GenVoidPreviews.Star s : stars) {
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
        for (GenVoidPreviews.Star s : stars) {
            if (s.parent().equals("-")) continue;
            GenVoidPreviews.Star p = byId.get(s.parent());
            boolean done = lit.contains(s.id()), next = !done && lit.contains(p.id());
            g.setColor(done ? GenPreviews.TEAL : next ? GenPreviews.PEACH : new Color(138, 132, 168, 120));
            g.setStroke(next ? new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] {3, 3}, 0)
                    : new BasicStroke(done ? 2 : 1));
            g.drawLine(GenVoidPreviews.x(originX, p), GenVoidPreviews.y(originY, p), GenVoidPreviews.x(originX, s),
                    GenVoidPreviews.y(originY, s));
        }
        g.dispose();
        big.drawImage(lines, 0, 0, 1280, 720, null);

        BufferedImage reward = ImageIO.read(new File(GenVoidPreviews.TEXTURES + "gui/chart/reward_marker.png"));
        for (GenVoidPreviews.Star s : stars) {
            boolean done = lit.contains(s.id()), open = !done && (s.parent().equals("-") || lit.contains(s.parent()));
            String state = done ? "lit" : open ? "open" : "locked";
            BufferedImage node = ImageIO.read(new File(GenVoidPreviews.TEXTURES + "gui/chart/node_" + (s.big() ? "big_" : "") + state
                    + ".png"));
            int cx = GenVoidPreviews.x(originX, s) * 2, cy = GenVoidPreviews.y(originY, s) * 2;
            big.drawImage(node, cx - 32, cy - 32, 64, 64, null);
            BufferedImage icon = icon(s.icon());
            big.drawImage(done || open ? icon : GenPreviews.dim(icon), cx - 16, cy - 16, 32, 32, null);
            if (s.id().equals("iron")) big.drawImage(reward, cx + 6, cy - 38, 32, 32, null);
        }

        BufferedImage over = new BufferedImage(640, 360, BufferedImage.TYPE_INT_ARGB);
        g = over.createGraphics();
        GenVoidPreviews.Star hover = byId.get("seed");
        g.setColor(GenPreviews.WHITE);
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                int hx = GenVoidPreviews.x(originX, hover), hy = GenVoidPreviews.y(originY, hover);
                g.fillRect(hx + (sx < 0 ? -17 : 11), hy + (sy < 0 ? -17 : 16), 6, 1);
                g.fillRect(hx + (sx < 0 ? -17 : 16), hy + (sy < 0 ? -17 : 11), 1, 6);
            }
        }
        GenPreviews.panel(g, 4, 4, 132, 352);
        GenPreviews.draw(g, "STAR CHART", 14, 12, GenPreviews.PEACH);
        String[][] rows = {{"Story", null}, {"I. Driftwood", "27/27"}, {"II. Ember", "25/25"}, {"III. Current", "27/27"},
                {"IV. Void", "29/29"}, {"V. Supernova", lit.size() + "/" + stars.size()}, {"Growth", null}, {"Star Trees", ""},
                {"Production", null}, {"Sieving", ""}, {"Storage & Power", null}, {"Nexium", ""}, {"Challenges", null}, {"Trophies", ""}};
        int y = 30;
        for (String[] row : rows) {
            if (row[1] == null) {
                y += 4;
                GenPreviews.draw(g, row[0], 12, y, GenPreviews.TEAL);
            } else {
                if (row[0].equals("V. Supernova")) {
                    g.setColor(new Color(47, 214, 207, 60));
                    g.fillRect(9, y - 3, 122, 14);
                }
                GenPreviews.draw(g, row[0], 18, y, row[1].isEmpty() ? GenPreviews.GREY : GenPreviews.WHITE);
                if (!row[1].isEmpty()) GenPreviews.draw(g, row[1], 128 - GenPreviews.textWidth(row[1]), y, GenPreviews.GREY);
            }
            y += 16;
        }
        GenPreviews.draw(g, "V. Supernova", 150, 12, GenPreviews.WHITE);
        GenPreviews.draw(g, lit.size() + " of " + stars.size() + " stars lit", 150, 24, GenPreviews.GREY);
        GenPreviews.draw(g, "New Dawn 1", 470 - 10 - GenPreviews.textWidth("New Dawn 1"), 15, new Color(0xFFD36B));
        g.setColor(new Color(0x2A2350));
        g.fillRect(470, 16, 156, 6);
        g.setColor(GenPreviews.TEAL);
        g.fillRect(470, 16, 156 * lit.size() / stars.size(), 6);
        GenPreviews.panel(g, 142, 272, 494, 84);
        GenPreviews.draw(g, hover.title(), 190, 280, GenPreviews.PEACH);
        GenPreviews.draw(g, "Something from every age, and all seven star trees, in one", 190, 294, GenPreviews.WHITE);
        GenPreviews.draw(g, "seed. Craft it; the star hands it back to be planted.", 190, 306, GenPreviews.WHITE);
        GenPreviews.draw(g, "Needs", 190, 324, GenPreviews.GREY);
        GenPreviews.draw(g, "x1", 246, 324, GenPreviews.WHITE);
        GenPreviews.draw(g, "Reward", 290, 324, GenPreviews.GREY);
        GenPreviews.draw(g, "x1", 352, 324, GenPreviews.WHITE);
        GenPreviews.draw(g, "Right-click a star to pin it", 190, 342, GenPreviews.GREY);
        g.dispose();
        big.drawImage(over, 0, 0, 1280, 720, null);
        big.drawImage(icon(hover.icon()), 300, 560, 64, 64, null);
        big.drawImage(icon(hover.icon()), 452, 639, 32, 32, null);
        big.drawImage(icon(hover.icon()), 664, 639, 32, 32, null);
        big.dispose();
        ImageIO.write(screen, "png", new File(OUT, "star-chart-supernova.png"));
    }
}
