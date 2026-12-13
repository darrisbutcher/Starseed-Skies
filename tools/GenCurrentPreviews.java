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
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

/**
 * Art, screen and star map for chapter III (Current), drawn into docs/previews/current. The approved 16 by 16 art is also written
 * into the mod.
 * The 16 by 16 versions are drawn by hand; 32 and 64 use GenHiResPreviews' shapes, on its 64 by 64 grid.
 * Run: java tools/GenCurrentPreviews.java &lt;minecraft-client.jar&gt; &lt;nexium.jar&gt;
 */
public class GenCurrentPreviews {
    static final File OUT = new File("docs/previews/current");
    static final int[] SIZES = {16, 32, 64};
    static final String TEXTURES = "src/main/resources/assets/starseed_skies/textures/";
    static final int[] DEEP = {0x060B1C, 0x0B1836, 0x12294F, 0x1B3D72, 0x2B5C9C, 0x4A86C8};
    static final String[] ART = {"current_relic", "auto_sieve_side", "auto_sieve_side_on", "auto_sieve_top"};

    static ZipFile minecraft, nexium;

    public static void main(String[] args) throws IOException {
        minecraft = new ZipFile(args[0]);
        nexium = new ZipFile(args[1]);
        GenPreviews.minecraft = GenEmberPreviews.minecraft = minecraft;
        GenPreviews.nexium = GenEmberPreviews.nexium = nexium;
        GenPreviews.font = GenPreviews.read(minecraft, "assets/minecraft/textures/font/ascii.png");
        GenHiResPreviews.font = GenPreviews.font;
        OUT.mkdirs();
        for (String name : ART) {
            for (int size : SIZES) ImageIO.write(size == 16 ? hand(name) : fine(name, size), "png", new File(OUT, name + "_" + size + ".png"));
        }
        relicSheet();
        sieveSheet();
        screen();
        chart();
        modArt();
    }

    /** The approved size (16), saved under the names the mod uses. */
    static void modArt() throws IOException {
        for (String name : ART) {
            String folder = name.equals("current_relic") ? "item/" : "block/";
            ImageIO.write(art(name, 16), "png", new File(TEXTURES + folder + name + ".png"));
        }
    }

    static BufferedImage art(String name, int size) throws IOException {
        return ImageIO.read(new File(OUT, name + "_" + size + ".png"));
    }

    // ---------------------------------------------------------------- 16 by 16, by hand

    static BufferedImage hand(String name) {
        if (name.equals("current_relic")) {
            // A silver ring of eight sides round a spark in deep water
            return GenEmberPreviews.rows("0123456", new int[] {0x141019, 0x8A92A0, 0xD8DEE6, 0x12294F, 0x20AAA2, 0x45D9D0, 0xFFFFFF},
                    "................",
                    ".....000000.....",
                    "...0022222200...",
                    "..022111111220..",
                    "..021333356110..",
                    ".02133356333110.",
                    ".02133563333110.",
                    ".02135666653110.",
                    ".02133336533110.",
                    ".02133365333110.",
                    ".02133653333110.",
                    ".01136533333100.",
                    "..011333333110..",
                    "..001111111100..",
                    "....00000000....",
                    "................");
        }
        if (name.equals("auto_sieve_top")) {
            String rim = "32", far = "23";
            String[] inner = {"000000000000", "011111111110", "012222222210", "012111111210", "012100001210", "012100001210",
                    "012100001210", "012100001210", "012111111210", "012222222210", "011111111110", "000000000000"};
            String[] rows = new String[16];
            rows[0] = rows[15] = "6533333333333356";
            rows[1] = rows[14] = "5422222222222245";
            for (int i = 0; i < 12; i++) rows[i + 2] = rim + inner[i] + far;
            return GenEmberPreviews.rows("0123456", new int[] {0x141019, 0x2C2636, 0x504860, 0x8C839C, 0x147C7A, 0x20AAA2, 0xB4FBF4}, rows);
        }
        // The casing's side: rim, two posts, and the box below with its lamp and chute
        boolean on = name.endsWith("_on");
        return GenEmberPreviews.rows("0123456LG", new int[] {0x141019, 0x2C2636, 0x504860, 0x8C839C, 0x147C7A, 0x20AAA2, 0xB4FBF4,
                        on ? 0x45D9D0 : 0x0E5358, on ? 0xFFFFFF : 0x147C7A},
                "................",
                "6533333333333356",
                "5422222222222245",
                "32............23",
                "32............23",
                "32............23",
                "32............23",
                "54............45",
                "3333333333333333",
                "6522222222222256",
                "5421111111111245",
                "2210LGLLLLLL0122",
                "2210LLLLLLLL0122",
                "2221000000001222",
                "5420000000000245",
                "6522222222222256");
    }

    // ---------------------------------------------------------------- 32 and 64

    static BufferedImage fine(String name, int size) {
        GenHiResPreviews.size = size;
        GenHiResPreviews.material = new int[size][size][];
        GenHiResPreviews.light = new double[size][size];
        GenHiResPreviews.edged = new boolean[size][size];
        switch (name) {
            case "current_relic" -> relic();
            case "auto_sieve_top" -> sieveTop();
            default -> sieveSide(name.endsWith("_on"));
        }
        return GenHiResPreviews.render();
    }

    static double clamp(double t) {
        return Math.max(0, Math.min(1, t));
    }

    static void relic() {
        GenEmberPreviews.paint(GenEmberPreviews.IRON, true, (x, y) -> {
            double dx = Math.abs(x - 32), dy = Math.abs(y - 32), d = Math.max(Math.max(dx, dy), (dx + dy) / 1.38);
            if (d > 28) return -1;
            double t = 0.58 - ((x - 32) + (y - 32)) / 80;
            if (d > 25) t += (x - 32) + (y - 32) < 0 ? 0.3 : -0.3;
            if (d < 22) t -= 0.25;
            return clamp(t);
        });
        GenEmberPreviews.paint(DEEP, true, (x, y) -> {
            double dx = Math.abs(x - 32), dy = Math.abs(y - 32), d = Math.max(Math.max(dx, dy), (dx + dy) / 1.38);
            if (d > 19) return -1;
            return clamp(0.7 - d / 34 + (GenHiResPreviews.noise((int) (x / 4), (int) (y / 3), 91) - 0.5) * 0.3);
        });
        double[][] bolt = {{40, 13}, {22, 34}, {31, 34}, {24, 52}, {43, 29}, {34, 29}, {46, 13}};
        GenEmberPreviews.paint(GenHiResPreviews.TEAL, true, (x, y) -> inside(bolt, x, y) ? clamp(1.05 - (y - 13) / 70) : -1);
        double[][] core = {{41, 16}, {29, 31}, {35, 31}, {30, 43}, {38, 31}, {32, 31}, {43, 16}};
        GenEmberPreviews.paint(GenHiResPreviews.STRING, false, (x, y) -> inside(core, x, y) ? 1 : -1);
        for (double[] s : new double[][] {{32, 7}, {32, 57}, {7, 32}, {57, 32}}) GenHiResPreviews.disc(s[0], s[1], 2.6, GenHiResPreviews.TEAL);
        GenHiResPreviews.star(52, 11, 4, GenHiResPreviews.STRING);
    }

    static boolean inside(double[][] shape, double x, double y) {
        boolean in = false;
        for (int i = 0, j = shape.length - 1; i < shape.length; j = i++) {
            double[] a = shape[i], b = shape[j];
            if ((a[1] > y) != (b[1] > y) && x < (b[0] - a[0]) * (y - a[1]) / (b[1] - a[1]) + a[0]) in = !in;
        }
        return in;
    }

    static double grit(double x, double y, int seed) {
        return (GenHiResPreviews.noise((int) (x / 3), (int) (y / 3), seed) - 0.5) * 0.18;
    }

    static void sieveSide(boolean on) {
        GenEmberPreviews.paint(GenEmberPreviews.SLATE, false, (x, y) -> { // rim
            if (y < 4 || y >= 12) return -1;
            return clamp(y < 6 ? 0.95 : y >= 10 ? 0.15 : 0.6 + grit(x, y, 71));
        });
        GenEmberPreviews.paint(GenEmberPreviews.SLATE, false, (x, y) -> { // posts
            if (y < 12 || y >= 32 || (x >= 8 && x < 56)) return -1;
            double across = x < 8 ? x : x - 56;
            return clamp((across < 2 ? 0.85 : across > 6 ? 0.2 : 0.5) + grit(x, y, 72));
        });
        GenEmberPreviews.paint(GenEmberPreviews.SLATE, false, (x, y) -> { // casing
            if (y < 32) return -1;
            double t = 0.52 + grit(x, y, 73) - (x - 32) / 260;
            if (y < 35) t = 0.95;
            else if (y < 37) t = 0.25;
            else if (y >= 62) t = 0.15;
            return clamp(t);
        });
        GenEmberPreviews.paint(GenHiResPreviews.TEAL, false, (x, y) -> { // corner caps
            double from = x < 8 ? x : x >= 56 ? x - 56 : -1;
            if (from < 0) return -1;
            for (double[] band : new double[][] {{4, 12}, {28, 32}, {34, 43}, {55, 64}}) {
                if (y >= band[0] && y < band[1]) return y - band[0] < 2 ? 0.9 : from > 6 || band[1] - y < 2 ? 0.3 : 0.6;
            }
            return -1;
        });
        GenEmberPreviews.paint(GenEmberPreviews.SLATE, false, (x, y) -> { // lamp surround and chute
            if (x < 14 || x >= 50) return -1;
            if (y >= 41 && y < 53) return x < 16 || x >= 48 || y < 43 ? 0.05 : y >= 51 ? 0.9 : 0.1;
            if (y >= 55 && y < 61) return y < 57 ? 0.02 : y >= 59 ? 0.55 : 0.12;
            return -1;
        });
        GenEmberPreviews.paint(GenHiResPreviews.TEAL, false, (x, y) -> {
            if (x < 17 || x >= 47 || y < 44 || y >= 50) return -1;
            if (!on) return (int) (x / 5) % 2 == 0 ? 0.2 : 0.12;
            return clamp(0.72 + 0.2 * Math.sin(x * 0.45 + y * 0.6) + (y < 46 ? 0.18 : 0));
        });
        for (double[] rivet : new double[][] {{12, 39}, {52, 39}, {12, 58}, {52, 58}}) {
            GenHiResPreviews.dot(rivet[0], rivet[1], 1.8, GenEmberPreviews.SLATE, 1);
        }
    }

    static void sieveTop() {
        GenEmberPreviews.paint(GenEmberPreviews.SLATE, false, (x, y) -> {
            double edge = Math.min(Math.min(x, 64 - x), Math.min(y, 64 - y));
            if (edge < 8) return clamp(edge < 2 ? 0.15 : edge < 5 ? 0.95 : 0.55 + grit(x, y, 81));
            if (edge < 10) return 0.03;
            if (edge > 22) return 0.02;
            double t = 0.55 - (edge - 10) / 30 + grit(x, y, 82);
            return clamp(Math.abs(Math.abs(x - 32) - Math.abs(y - 32)) < 1.1 ? t - 0.3 : t);
        });
        GenEmberPreviews.paint(GenHiResPreviews.TEAL, false, (x, y) -> {
            double ex = Math.min(x, 64 - x), ey = Math.min(y, 64 - y);
            return ex < 8 && ey < 8 ? (ex < 2 || ey < 2 ? 0.35 : ex < 5 && ey < 5 ? 0.9 : 0.6) : -1;
        });
    }

    // ---------------------------------------------------------------- the block

    record Part(double[] box, BufferedImage top, BufferedImage south, BufferedImage east) {}

    static Part part(BufferedImage top, BufferedImage side, double... box) {
        return new Part(box, top, side, side);
    }

    /** The Auto Sieve as a model: a lit casing, four posts, a rim, the mesh, and gravel on it while it works. */
    static List<Part> autoSieve(int size, boolean working) throws IOException {
        BufferedImage side = art(working ? "auto_sieve_side_on" : "auto_sieve_side", size), top = art("auto_sieve_top", size);
        BufferedImage mesh = ImageIO.read(new File(TEXTURES + "block/sieve_mesh.png"));
        List<Part> parts = new ArrayList<>();
        parts.add(part(top, side, 0, 0, 0, 16, 8, 16));
        for (double x : new double[] {0, 14}) for (double z : new double[] {0, 14}) parts.add(part(top, side, x, 8, z, x + 2, 13, z + 2));
        parts.add(part(top, side, 0, 13, 0, 16, 15, 2));
        parts.add(part(top, side, 0, 13, 14, 16, 15, 16));
        parts.add(part(top, side, 0, 13, 2, 2, 15, 14));
        parts.add(part(top, side, 14, 13, 2, 16, 15, 14));
        parts.add(part(mesh, mesh, 2, 11, 2, 14, 11.2, 14));
        if (working) {
            BufferedImage gravel = GenPreviews.read(minecraft, "assets/minecraft/textures/block/gravel.png");
            parts.add(part(gravel, gravel, 3, 11.2, 3, 13, 13.4, 13));
        }
        return parts;
    }

    /** GenPreviews.block at any size, with textures of its own for every box. */
    static BufferedImage render(List<Part> parts, int pixels) {
        double pitch = Math.toRadians(30), flat = Math.cos(pitch) / Math.sqrt(2), s = Math.sqrt(0.5), scale = 1.25 * pixels / 32;
        double[] forward = {-flat, -Math.sin(pitch), -flat};
        double[] right = {s, 0, -s};
        double[] up = {-s * Math.sin(pitch), Math.cos(pitch), -s * Math.sin(pitch)};
        BufferedImage img = new BufferedImage(pixels, pixels, BufferedImage.TYPE_INT_ARGB);
        for (int j = 0; j < pixels; j++) {
            for (int i = 0; i < pixels; i++) {
                double dx = (i + 0.5 - pixels / 2.0) / scale, dy = (pixels / 2.0 - j - 0.5) / scale;
                double[] o = new double[3];
                for (int a = 0; a < 3; a++) o[a] = 8 + right[a] * dx + up[a] * dy - forward[a] * 60;
                double best = 1e9;
                for (Part p : parts) {
                    double[] box = p.box();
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
                    BufferedImage art = face == 1 ? p.top() : face == 2 ? p.south() : p.east();
                    double u = face == 0 ? 16 - z : x, v = face == 1 ? z : 16 - y;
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

    // ---------------------------------------------------------------- the choosing sheets

    static BufferedImage backdrop(int width, int height) {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0x2B2640));
        g.fillRect(0, 0, width, height);
        g.dispose();
        return img;
    }

    static void relicSheet() throws IOException {
        int cell = 280;
        BufferedImage img = backdrop(cell * 4, 390);
        Graphics2D g = img.createGraphics();
        for (int col = 0; col < 4; col++) {
            BufferedImage picture = col < 3 ? art("current_relic", SIZES[col]) : ImageIO.read(new File(TEXTURES + "item/ember_relic.png"));
            GenEmberPreviews.title(g, col < 3 ? SIZES[col] + " x " + SIZES[col] : "for scale: ember relic", col * cell, cell);
            g.drawImage(picture, col * cell + 12, 44, 256, 256, null);
            GenEmberPreviews.slot(g, picture, col * cell + 104, 308);
        }
        g.dispose();
        ImageIO.write(img, "png", new File(OUT, "current-relic.png"));
    }

    static void sieveSheet() throws IOException {
        String[] columns = {"side, idle", "side, working", "top", "idle", "working"};
        int left = 100, top = 40, cellW = 200, cellH = 208;
        BufferedImage img = backdrop(left + cellW * columns.length, top + cellH * 3);
        Graphics2D g = img.createGraphics();
        for (int col = 0; col < columns.length; col++) GenEmberPreviews.title(g, columns[col], left + col * cellW, cellW);
        for (int row = 0; row < SIZES.length; row++) {
            int size = SIZES[row], y = top + row * cellH, x = left + 12;
            GenEmberPreviews.rule(g, img.getWidth(), y, size, 100);
            g.drawImage(art("auto_sieve_side", size), x, y + 16, 176, 176, null);
            g.drawImage(art("auto_sieve_side_on", size), x + cellW, y + 16, 176, 176, null);
            g.drawImage(art("auto_sieve_top", size), x + 2 * cellW, y + 16, 176, 176, null);
            g.drawImage(render(autoSieve(size, false), 192), x + 3 * cellW - 8, y + 8, null);
            g.drawImage(render(autoSieve(size, true), 192), x + 4 * cellW - 8, y + 8, null);
        }
        g.dispose();
        ImageIO.write(img, "png", new File(OUT, "auto-sieve.png"));
    }

    // ---------------------------------------------------------------- the Auto Sieve's screen

    static void slot(Graphics2D g, int x, int y) {
        g.setColor(new Color(0x6A6A6A));
        g.fillRect(x - 1, y - 1, 18, 18);
        g.setColor(new Color(0x262626));
        g.fillRect(x, y, 16, 16);
    }

    /** Drawn in the dark style of Nexium's own screens, three times the size of a GUI pixel. */
    static void screen() throws IOException {
        int w = 176, h = 186, k = 3;
        BufferedImage under = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB), over = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = under.createGraphics();
        g.setColor(new Color(0x9A9A9A));
        g.fillRect(0, 0, w, h);
        g.setColor(new Color(0x3A3A3A));
        g.fillRect(2, 2, w - 4, h - 4);
        GenPreviews.draw(g, "Auto Sieve", 8, 6, Color.WHITE);
        g.setColor(new Color(0x6A6A6A)); // the power bar
        g.fillRect(8, 18, 10, 54);
        g.setColor(new Color(0x262626));
        g.fillRect(9, 19, 8, 52);
        g.setColor(new Color(0x2FD6CF));
        g.fillRect(9, 40, 8, 31);
        slot(g, 32, 25);
        slot(g, 32, 49);
        g.setColor(new Color(0x6A6A6A)); // the arrow, half done
        g.fillRect(58, 42, 22, 6);
        for (int i = 0; i < 7; i++) g.fillRect(80 + i, 39 + i, 1, 12 - 2 * i);
        g.setColor(new Color(0x2FD6CF));
        g.fillRect(58, 42, 12, 6);
        for (int r = 0; r < 3; r++) for (int c = 0; c < 3; c++) slot(g, 99 + c * 18, 19 + r * 18);
        GenPreviews.draw(g, "12k / 20k NE", 8, 77, new Color(0x55E055));
        GenPreviews.draw(g, "40 NE/t", 168 - GenPreviews.textWidth("40 NE/t"), 77, new Color(0xA8A8A8));
        GenPreviews.draw(g, "Inventory", 8, 92, Color.WHITE);
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) slot(g, 8 + c * 18, 104 + r * 18);
        for (int c = 0; c < 9; c++) slot(g, 8 + c * 18, 162);
        g.dispose();

        BufferedImage big = new BufferedImage(w * k, h * k, BufferedImage.TYPE_INT_ARGB);
        Graphics2D out = big.createGraphics();
        out.drawImage(under, 0, 0, w * k, h * k, null);
        String[][] items = {{"cube:mc:block/gravel,mc:block/gravel", "32", "25", "64"}, {"mesh", "32", "49", ""}, {"mc:item/flint", "99", "19", "23"},
                {"mc:item/iron_nugget", "117", "19", "18"}, {"mc:item/copper_nugget", "135", "19", "15"}, {"mc:item/coal", "99", "37", "9"},
                {"mc:item/redstone", "117", "37", "7"}, {"mc:item/lapis_lazuli", "135", "37", "4"}, {"mc:item/gold_nugget", "99", "55", "3"}};
        Graphics2D counts = over.createGraphics();
        for (String[] item : items) {
            BufferedImage icon = item[0].equals("mesh") ? ImageIO.read(new File(TEXTURES + "item/string_mesh.png")) : GenPreviews.icon(item[0]);
            int x = Integer.parseInt(item[1]), y = Integer.parseInt(item[2]);
            out.drawImage(icon, x * k, y * k, 16 * k, 16 * k, null);
            if (!item[3].isEmpty()) GenPreviews.draw(counts, item[3], x + 17 - GenPreviews.textWidth(item[3]), y + 9, Color.WHITE);
        }
        counts.dispose();
        out.drawImage(over, 0, 0, w * k, h * k, null);
        out.dispose();
        ImageIO.write(big, "png", new File(OUT, "auto-sieve-screen.png"));
    }

    // ---------------------------------------------------------------- the star map

    record Star(String id, double x, double y, boolean big, String parent, String icon, String title, String needs, String reward) {}

    /** id, column, row, size, the star before it, icon, name, what it takes, what it gives. */
    static final String STARS = """
            relic|0|0|big|-|relic|The Current Relic|1 Current Relic|4 hoppers
            assembler|1|0|.|relic|nx:block/farm_assembler|Farm Assembler|1 Farm Assembler|it back
            generator|2|0|big|assembler|nx:block/generator_farm|Endless Gravel|1 Generator|it back
            gravel|3|0|.|generator|mc:block/gravel!|On Tap|128 gravel|16 coal
            autosieve|4|0|big|gravel|autosieve|Hands Free|1 Auto Sieve|it back
            haul|5|0|.|autosieve|mc:item/iron_nugget|First Haul|64 iron nuggets|8 redstone
            red|6|0|.|haul|mc:item/redstone|Red Flood|64 redstone|4 gold ingots
            blue|7|0|.|red|mc:item/lapis_lazuli|Blue Stones|16 lapis lazuli|8 iron ingots
            blocks|8|0|.|blue|mc:block/iron_block!|Iron by the Block|4 iron blocks|16 redstone
            gate|10|0|big|blocks|mc:block/redstone_block!|The Current Gate|8 redstone blocks|1 diamond
            conduit|1|-1.6|.|relic|nx:item/conduit|Move It|8 conduits|them back
            wrench|2|-1.6|.|conduit|nx:item/conduit_wrench|The Wrench|1 conduit wrench|it back
            cane|3|-1.6|.|wrench|mc:item/sugar_cane|Sweet Cane|8 sugar cane|16 bone meal
            filter|4|-1.6|.|cane|nx:item/basic_filter|Sorting Out|1 basic filter|it back
            intake|5|-1.6|.|filter|nx:block/fluid_intake|Drink It In|1 fluid intake|2 buckets
            tank|6|-1.6|.|intake|nx:block/iron_fluid_tank|Holding Tank|1 iron fluid tank|it back
            canefarm|7|-1.6|.|tank|nx:block/sugar_cane_farm|Cane Farm|1 Sugar Cane Farm|it back
            pattern|5|-3|.|filter|nx:block/pattern_encoder|Patterns|1 pattern encoder|it back
            autocrafter|6|-3|big|pattern|nx:block/autocrafter|It Builds Itself|1 autocrafter|it back
            twice|1|1.6|.|relic|nx:block/combustion_generator|Twice the Power|2 Combustion Generators|them back
            treefarm|2|1.6|.|twice|nx:block/tree_farm|Tree Farm|1 Tree Farm|it back
            logs|3|1.6|.|treefarm|mc:block/oak_log_top,mc:block/oak_log,mc:block/oak_log!|Endless Wood|128 oak logs|16 bread
            charcoal|4|1.6|.|logs|mc:item/charcoal|Keep It Burning|32 charcoal|16 torches
            battery|5|1.6|big|charcoal|battery|Stored Power|1 iron battery|it back
            cell|6|1.6|.|battery|nx:item/iron_cell|Pocket Power|1 iron cell|it back
            charger|7|1.6|.|cell|nx:block/charging_station|Charge Up|1 charging station|it back
            magnet|8|1.6|.|charger|nx:item/magnet|Come Here|1 magnet|it back""";

    static List<Star> stars() {
        List<Star> out = new ArrayList<>();
        for (String line : STARS.split("\n")) {
            String[] p = line.strip().split("\\|");
            out.add(new Star(p[0], Double.parseDouble(p[1]), Double.parseDouble(p[2]), p[3].equals("big"), p[4], p[5], p[6], p[7], p[8]));
        }
        return out;
    }

    static BufferedImage icon(String spec) throws IOException {
        if (spec.equals("relic")) return art("current_relic", 16);
        if (spec.equals("autosieve")) return render(autoSieve(16, true), 32);
        if (spec.equals("battery")) {
            BufferedImage top = GenPreviews.icon("nx:block/battery_top"), side = GenPreviews.icon("nx:block/iron_battery_side_3");
            return GenPreviews.block(top, side, side, new double[][] {{0, 0, 0, 16, 16, 16}});
        }
        return GenEmberPreviews.icon(spec);
    }

    /** The chart as the game shows it at GUI scale 2, part way through the chapter. */
    static void chart() throws IOException {
        List<Star> stars = stars();
        Map<String, Star> byId = new LinkedHashMap<>();
        for (Star s : stars) byId.put(s.id(), s);
        List<String> lit = List.of("relic", "assembler", "generator", "gravel", "conduit");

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
            if (s.id().equals("gravel")) big.drawImage(reward, cx + 6, cy - 38, 32, 32, null);
        }

        BufferedImage over = new BufferedImage(640, 360, BufferedImage.TYPE_INT_ARGB);
        g = over.createGraphics();
        Star hover = byId.get("autosieve");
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
        String[][] rows = {{"Story", null}, {"I. Driftwood", "27/27"}, {"II. Ember", "25/25"}, {"III. Current", lit.size() + "/" + stars.size()},
                {"IV. Void", ""}, {"V. Supernova", ""}, {"Growth", null}, {"Star Trees", ""}, {"Production", null}, {"Sieving", ""},
                {"Storage & Power", null}, {"Nexium", ""}, {"Challenges", null}, {"Trophies", ""}};
        int y = 30;
        for (String[] row : rows) {
            if (row[1] == null) {
                y += 4;
                GenPreviews.draw(g, row[0], 12, y, GenPreviews.TEAL);
            } else {
                if (row[0].equals("III. Current")) {
                    g.setColor(new Color(47, 214, 207, 60));
                    g.fillRect(9, y - 3, 122, 14);
                }
                GenPreviews.draw(g, row[0], 18, y, row[1].isEmpty() ? GenPreviews.GREY : GenPreviews.WHITE);
                if (!row[1].isEmpty()) GenPreviews.draw(g, row[1], 128 - GenPreviews.textWidth(row[1]), y, GenPreviews.GREY);
            }
            y += 16;
        }
        GenPreviews.draw(g, "III. Current", 150, 12, GenPreviews.WHITE);
        GenPreviews.draw(g, lit.size() + " of " + stars.size() + " stars lit", 150, 24, GenPreviews.GREY);
        g.setColor(new Color(0x2A2350));
        g.fillRect(470, 16, 156, 6);
        g.setColor(GenPreviews.TEAL);
        g.fillRect(470, 16, 156 * lit.size() / stars.size(), 6);
        GenPreviews.panel(g, 142, 262, 494, 94);
        GenPreviews.draw(g, hover.title(), 190, 272, GenPreviews.PEACH);
        GenPreviews.draw(g, "Build an Auto Sieve. With power and a string mesh it sieves on", 190, 286, GenPreviews.WHITE);
        GenPreviews.draw(g, "its own. You get it back.", 190, 298, GenPreviews.WHITE);
        GenPreviews.draw(g, "Needs", 190, 318, GenPreviews.GREY);
        GenPreviews.draw(g, "x1", 246, 318, GenPreviews.WHITE);
        GenPreviews.draw(g, "Reward", 290, 318, GenPreviews.GREY);
        GenPreviews.draw(g, "x1", 352, 318, GenPreviews.WHITE);
        GenPreviews.draw(g, "Right-click a star to pin it", 190, 340, GenPreviews.GREY);
        g.dispose();
        big.drawImage(over, 0, 0, 1280, 720, null);
        big.drawImage(icon(hover.icon()), 300, 544, 64, 64, null);
        big.drawImage(icon(hover.icon()), 452, 627, 32, 32, null);
        big.drawImage(icon(hover.icon()), 664, 627, 32, 32, null);
        big.dispose();
        ImageIO.write(screen, "png", new File(OUT, "star-chart-current.png"));
    }

    static int x(int origin, Star s) {
        return origin + (int) Math.round(s.x() * 44);
    }

    static int y(int origin, Star s) {
        return origin + (int) Math.round(s.y() * 36);
    }
}
