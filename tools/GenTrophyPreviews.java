import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

/**
 * The four new trophies (chapters I to IV) and the Trophies map, drawn into docs/previews/trophies, with the approved 16 by 16 art copied
 * into the mod. Chapter V's trophy was drawn with its chapter.
 * Run: java tools/GenTrophyPreviews.java &lt;minecraft-client.jar&gt; &lt;nexium.jar&gt;
 */
public class GenTrophyPreviews {
    static final File OUT = new File("docs/previews/trophies");
    static final int[] SIZES = {16, 32, 64};
    static final String[] CHAPTERS = {"driftwood", "ember", "current", "void", "supernova"};
    static final String[] NAMES = {"I Driftwood", "II Ember", "III Current", "IV Void", "V Supernova"};

    // darkest to lightest: what each new trophy is made of, then what glows on it
    static final int[][] BODY = {
            {0x2E2318, 0x4E3B27, 0x705638, 0x96774E, 0xBE9C6C, 0xE6CFA2},
            {0x3A160A, 0x6A2A10, 0x9A421A, 0xC8622A, 0xEE8C4A, 0xFFC08A},
            {0x161E2E, 0x2A3A52, 0x45597A, 0x6A84A8, 0x9AB4D2, 0xD6E6F6},
            {0x0E0818, 0x1E1030, 0x32194E, 0x4A2670, 0x6A3A9A, 0x9A66C8}};
    static final int[][] GLOW = {
            {0x0A3A38, 0x0F5A55, 0x17877F, 0x2FD6CF, 0x8CF0E8, 0xE8FFFD},
            {0x5A1400, 0xA83000, 0xE85A00, 0xFF9A1A, 0xFFD34A, 0xFFF6C0},
            {0x06264A, 0x0A4A8A, 0x1478D0, 0x34B4FF, 0x9AE4FF, 0xFFFFFF},
            {0x03241C, 0x06483A, 0x0C7A5E, 0x22B88A, 0x7AF0C0, 0xE0FFF2}};

    public static void main(String[] args) throws IOException {
        GenVoidPreviews.minecraft = new ZipFile(args[0]);
        GenVoidPreviews.nexium = new ZipFile(args[1]);
        GenPreviews.minecraft = GenEmberPreviews.minecraft = GenVoidPreviews.minecraft;
        GenPreviews.nexium = GenEmberPreviews.nexium = GenVoidPreviews.nexium;
        GenPreviews.font = GenPreviews.read(GenVoidPreviews.minecraft, "assets/minecraft/textures/font/ascii.png");
        GenHiResPreviews.font = GenPreviews.font;
        OUT.mkdirs();
        for (int size : SIZES) {
            for (int i = 0; i < 4; i++) {
                ImageIO.write(body(i, size), "png", new File(OUT, CHAPTERS[i] + "_body_" + size + ".png"));
                ImageIO.write(glow(i, size), "png", new File(OUT, CHAPTERS[i] + "_glow_" + size + ".png"));
            }
        }
        trophySheet();
        chart();
        approved();
    }

    /** The art the owner approved, at 16 by 16, copied into the mod. */
    static void approved() throws IOException {
        for (int i = 0; i < 4; i++) {
            File textures = new File(GenVoidPreviews.TEXTURES + "block/");
            ImageIO.write(load(CHAPTERS[i] + "_body", 16), "png", new File(textures, CHAPTERS[i] + "_trophy.png"));
            ImageIO.write(load(CHAPTERS[i] + "_glow", 16), "png", new File(textures, CHAPTERS[i] + "_trophy_glow.png"));
        }
    }

    // ---------------------------------------------------------------- the textures

    static BufferedImage body(int chapter, int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Random r = new Random(41 + chapter);
        int k = size / 16;
        int[] grain = {3, 4, 2, 4, 3, 1, 3, 4, 5, 3, 2, 4, 3, 1, 4, 3};
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int t;
                if (chapter == 0) { // upright grain, with a knot here and there
                    t = grain[x / k] + (r.nextInt(7) == 0 ? -1 : 0) + ((y / k + x / k * 5) % 11 == 0 ? -1 : 0);
                } else { // a slanting shine
                    double shine = Math.sin((x + y + 1.0) / size * Math.PI * 2.5 + chapter);
                    t = shine > 0.8 ? 5 : shine > 0.2 ? 4 : shine > -0.5 ? 3 : 2;
                    if (r.nextInt(size) == 0) t = 5;
                }
                img.setRGB(x, y, 0xFF000000 | BODY[chapter][Math.max(0, Math.min(5, t))]);
            }
        }
        return img;
    }

    static BufferedImage glow(int chapter, int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Random r = new Random(97 + chapter);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double d = Math.hypot((x + 0.5) / size - 0.5, (y + 0.5) / size - 0.5) * 2, v = (y + 0.5) / size;
                int t = d < 0.25 ? 5 : d < 0.55 ? 4 : 3;
                if (chapter == 1) t = v < 0.14 ? 2 : v < 0.3 ? 3 : v < 0.42 ? 4 : 5; // a flame: red at the tip, pale at the root
                if (chapter == 2) t--;
                int speck = r.nextInt(7);
                t += speck == 0 ? 1 : speck == 1 ? -1 : 0;
                img.setRGB(x, y, 0xFF000000 | GLOW[chapter][Math.max(0, Math.min(5, t))]);
            }
        }
        return img;
    }

    static BufferedImage load(String name, int size) throws IOException {
        return ImageIO.read(new File(OUT, name + "_" + size + ".png"));
    }

    // ---------------------------------------------------------------- the trophies

    /** The same foot as the Supernova Trophy, and on it something from the chapter. */
    static List<GenNovaPreviews.Box> trophy(int chapter, int size) throws IOException {
        if (chapter == 4) return GenNovaPreviews.trophy(size);
        BufferedImage b = load(CHAPTERS[chapter] + "_body", size), light = load(CHAPTERS[chapter] + "_glow", size);
        List<GenNovaPreviews.Box> list = new ArrayList<>();
        box(list, b, 4, 2, 4, 12, 3, 12);
        list.add(new GenNovaPreviews.Box(2, 0, 2, 14, 2, 14, GenNovaPreviews.load("trophy_base", size)));
        switch (chapter) {
            case 0 -> { // a young star tree
                box(list, b, 7, 3, 7, 9, 8, 9);
                box(list, light, 4, 8, 4, 12, 10, 12);
                box(list, light, 5.5, 10, 5.5, 10.5, 12, 10.5);
                box(list, light, 6.5, 12, 6.5, 9.5, 14, 9.5);
                box(list, b, 7.5, 14, 7.5, 8.5, 16, 8.5);
            }
            case 1 -> { // a brazier with its flame
                box(list, b, 7, 3, 7, 9, 6, 9);
                box(list, b, 5, 6, 5, 11, 7, 11);
                box(list, b, 4, 7, 4, 12, 8, 12);
                box(list, light, 5.5, 8, 5.5, 10.5, 9.5, 10.5);
                box(list, light, 6, 9.5, 6, 10, 11, 10);
                box(list, light, 6.5, 11, 6.5, 9, 12.5, 9);
                box(list, light, 7, 12.5, 7, 8.5, 14, 8.5);
                box(list, light, 7, 14, 7, 8, 15.5, 8);
                box(list, light, 4.5, 8, 9.5, 6, 11.5, 11);
                box(list, light, 4.5, 11.5, 9.5, 5.5, 13, 10.5);
                box(list, light, 10, 8, 5, 11.5, 12.5, 6.5);
                box(list, light, 10.5, 12.5, 5, 11.5, 14.5, 6);
            }
            case 2 -> { } // its bolt is drawn by bolt(): a thin plate turned to face the corner
            default -> { // a gate with an eye hanging in it
                box(list, b, 7, 3, 7, 9, 5, 9);
                box(list, b, 4.5, 5, 7, 11.5, 6.5, 9);
                box(list, b, 3, 6.5, 7, 4.5, 13.5, 9);
                box(list, b, 11.5, 6.5, 7, 13, 13.5, 9);
                box(list, b, 4.5, 13.5, 7, 11.5, 15, 9);
                box(list, b, 3, 13.5, 7, 4.5, 15.5, 9);
                box(list, b, 11.5, 13.5, 7, 13, 15.5, 9);
                box(list, light, 6.5, 8.5, 6.5, 9.5, 11.5, 9.5);
            }
        }
        return list;
    }

    static void trophy(Graphics2D g, int chapter, int size, double atX, double atY, double a) throws IOException {
        GenNovaPreviews.boxes(g, trophy(chapter, size), atX, atY, a);
        if (chapter == 2) bolt(g, load("current_glow", size), atX, atY, a);
    }

    /**
     * A bolt standing on its point, a sixteenth at a time from the bottom. d runs across the trophy from corner to corner, so the bolt
     * faces anyone looking at a corner of the block, as the inventory does.
     */
    static void bolt(Graphics2D g, BufferedImage light, double atX, double atY, double a) {
        double k = light.getWidth() / 16.0, across = Math.sqrt(2) * a / 16, top = Math.sqrt(2) * 2 * a / 32;
        for (int row = 3; row < 16; row++) {
            double y = row + 0.5;
            double left = y >= 8.5 ? -3.5 + (y - 8.5) * 3.5 / 7.5 : -2.5 + (y - 3) * 2 / 5.5;
            double right = y >= 11 ? 1.5 + (y - 11) * 3 / 5 : -2.5 + (y - 3) * 7 / 8;
            left = Math.round(left * 2) / 2.0;
            right = Math.max(left + 1, Math.round(right * 2) / 2.0);
            BufferedImage cut = light.getSubimage((int) ((8 + left) * k), (int) ((15 - row) * k), (int) ((right - left) * k),
                    (int) Math.max(1, k));
            int x0 = (int) Math.round(atX + left * across), x1 = (int) Math.round(atX + right * across);
            int y0 = (int) Math.round(atY + a / 2 - (row + 1) * a / 16), y1 = (int) Math.round(atY + a / 2 - row * a / 16);
            int lid = (int) Math.round(top);
            g.drawImage(cut, x0, y0 - lid, x1 - x0, lid, null);
            g.drawImage(GenVoidPreviews.shade(cut, 0.78), x0, y0, x1 - x0, y1 - y0, null);
        }
    }

    static void box(List<GenNovaPreviews.Box> list, BufferedImage texture, double x0, double y0, double z0, double x1, double y1,
            double z1) {
        list.add(new GenNovaPreviews.Box(x0, y0, z0, x1, y1, z1, texture));
    }

    /** A trophy as it would sit in an inventory slot. */
    static BufferedImage icon(int chapter, int size, int pixels) throws IOException {
        BufferedImage img = new BufferedImage(pixels, pixels, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        trophy(g, chapter, size, pixels / 2.0, pixels * 0.375, pixels * 0.625);
        g.dispose();
        return img;
    }

    static void trophySheet() throws IOException {
        int cell = 280, left = 110, top = 44, cellH = 340;
        BufferedImage img = GenNovaPreviews.backdrop(left + cell * 5, top + cellH * 3);
        Graphics2D g = img.createGraphics();
        for (int col = 0; col < 5; col++) GenEmberPreviews.title(g, NAMES[col], left + col * cell, cell);
        for (int row = 0; row < SIZES.length; row++) {
            int size = SIZES[row], y = top + row * cellH;
            GenEmberPreviews.rule(g, img.getWidth(), y, size, 130);
            for (int col = 0; col < 5; col++) {
                Graphics2D t = (Graphics2D) g.create();
                trophy(t, col, size, left + col * cell + cell / 2.0, y + 100, 160);
                t.dispose();
                GenEmberPreviews.slot(g, icon(col, size, 64), left + col * cell + cell / 2 - 36, y + 256);
            }
        }
        g.dispose();
        ImageIO.write(img, "png", new File(OUT, "trophies.png"));
    }

    // ---------------------------------------------------------------- the Trophies map

    record Slot(String label, BufferedImage icon, boolean lit) {}

    static BufferedImage texture(String path) throws IOException {
        return ImageIO.read(new File(GenVoidPreviews.TEXTURES + path + ".png"));
    }

    static BufferedImage cube(String top, String side) throws IOException {
        return GenPreviews.block(texture(top), texture(side), texture(side), new double[][] {{0, 0, 0, 16, 16, 16}});
    }

    /** The map as the game would show it at GUI scale 2, part way there. */
    static void chart() throws IOException {
        Slot[][] rows = {
                {new Slot("Driftwood", icon(0, 16, 32), true), new Slot("Ember", icon(1, 16, 32), true),
                        new Slot("Current", icon(2, 16, 32), true), new Slot("Void", icon(3, 16, 32), false),
                        new Slot("Supernova", icon(4, 16, 32), false)},
                {new Slot("Wither Down", GenEmberPreviews.icon("mc:item/nether_star"), false),
                        new Slot("Dragon Down", GenEmberPreviews.icon("mc:block/dragon_egg!"), false),
                        new Slot("Full Orchard", texture("block/star_sapling"), true),
                        new Slot("Farmhand", GenEmberPreviews.icon("nx:block/generator_farm"), true),
                        new Slot("Full Beacon", GenEmberPreviews.icon("mc:block/beacon!"), false)},
                {new Slot("Sifter", GenEmberPreviews.icon("mc:block/gravel!"), false),
                        new Slot("Miner", GenEmberPreviews.icon("mc:item/diamond_pickaxe"), true),
                        new Slot("Forester", cube("block/star_log_top", "block/star_log"), false),
                        new Slot("Traveller", GenEmberPreviews.icon("mc:item/diamond_boots"), false),
                        new Slot("Builder", GenEmberPreviews.icon("mc:block/bricks!"), false)}};
        String[] rowNames = {"Gates", "Feats", "Totals"};

        BufferedImage screen = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_ARGB);
        Graphics2D big = screen.createGraphics();
        big.drawImage(texture("gui/chart/sky"), 0, 0, 1280, 720, null);
        int lit = 0, total = 0;
        for (int row = 0; row < rows.length; row++) {
            for (int col = 0; col < rows[row].length; col++) {
                Slot s = rows[row][col];
                total++;
                if (s.lit()) lit++;
                boolean gate = row == 0;
                int cx = (236 + col * 82) * 2, cy = (68 + row * 68) * 2;
                big.drawImage(texture("gui/chart/node_" + (gate ? "big_" : "") + (s.lit() ? "lit" : "locked")), cx - 32, cy - 32, 64, 64,
                        null);
                big.drawImage(s.lit() ? s.icon() : GenPreviews.dim(s.icon()), cx - 16, cy - 16, 32, 32, null);
                if (row == 0 && col == 2) big.drawImage(texture("gui/chart/reward_marker"), cx + 6, cy - 38, 32, 32, null);
            }
        }

        BufferedImage over = new BufferedImage(640, 360, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = over.createGraphics();
        for (int row = 0; row < rows.length; row++) {
            GenPreviews.draw(g, rowNames[row], 148, 64 + row * 68, GenPreviews.TEAL);
            for (int col = 0; col < rows[row].length; col++) {
                Slot s = rows[row][col];
                GenPreviews.draw(g, s.label(), 236 + col * 82 - GenPreviews.textWidth(s.label()) / 2, 68 + row * 68 + 20,
                        s.lit() ? GenPreviews.WHITE : GenPreviews.GREY);
            }
        }
        int hx = 236, hy = 68 + 2 * 68; // the pointer is on the Sifter
        g.setColor(GenPreviews.WHITE);
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                g.fillRect(hx + (sx < 0 ? -17 : 11), hy + (sy < 0 ? -17 : 16), 6, 1);
                g.fillRect(hx + (sx < 0 ? -17 : 16), hy + (sy < 0 ? -17 : 11), 1, 6);
            }
        }
        GenPreviews.panel(g, 4, 4, 132, 352);
        GenPreviews.draw(g, "STAR CHART", 14, 12, GenPreviews.PEACH);
        String[][] list = {{"Story", null}, {"I. Driftwood", "27/27"}, {"II. Ember", "25/25"}, {"III. Current", "27/27"},
                {"IV. Void", "18/29"}, {"V. Supernova", "0/25"}, {"Growth", null}, {"Star Trees", ""}, {"Production", null},
                {"Sieving", ""}, {"Storage & Power", null}, {"Nexium", ""}, {"Challenges", null}, {"Trophies", lit + "/" + total}};
        int y = 30;
        for (String[] line : list) {
            if (line[1] == null) {
                y += 4;
                GenPreviews.draw(g, line[0], 12, y, GenPreviews.TEAL);
            } else {
                if (line[0].equals("Trophies")) {
                    g.setColor(new Color(47, 214, 207, 60));
                    g.fillRect(9, y - 3, 122, 14);
                }
                GenPreviews.draw(g, line[0], 18, y, line[1].isEmpty() ? GenPreviews.GREY : GenPreviews.WHITE);
                if (!line[1].isEmpty()) GenPreviews.draw(g, line[1], 128 - GenPreviews.textWidth(line[1]), y, GenPreviews.GREY);
            }
            y += 16;
        }
        GenPreviews.draw(g, "Trophies", 150, 12, GenPreviews.WHITE);
        GenPreviews.draw(g, lit + " of " + total + " lit", 150, 24, GenPreviews.GREY);
        g.setColor(new Color(0x2A2350));
        g.fillRect(470, 16, 156, 6);
        g.setColor(GenPreviews.TEAL);
        g.fillRect(470, 16, 156 * lit / total, 6);
        GenPreviews.panel(g, 142, 272, 494, 84);
        GenPreviews.draw(g, "Sifter", 190, 280, GenPreviews.PEACH);
        GenPreviews.draw(g, "Sift 10,000 blocks, by hand or with an Auto Sieve.", 190, 294, GenPreviews.WHITE);
        GenPreviews.draw(g, "3,204 of 10,000", 190, 318, GenPreviews.WHITE);
        g.setColor(new Color(0x2A2350));
        g.fillRect(290, 319, 156, 6);
        g.setColor(GenPreviews.TEAL);
        g.fillRect(290, 319, 50, 6);
        GenPreviews.draw(g, "It lights by itself", 190, 342, GenPreviews.GREY);
        g.dispose();
        big.drawImage(over, 0, 0, 1280, 720, null);
        big.drawImage(rows[2][0].icon(), 300, 560, 64, 64, null);
        big.dispose();
        ImageIO.write(screen, "png", new File(OUT, "star-chart-trophies.png"));
    }
}
