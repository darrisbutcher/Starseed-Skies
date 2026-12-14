import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

/**
 * The Sieving map's art, drawn into docs/previews/sieving: the flint, iron and diamond meshes at three sizes, and the map as
 * it was proposed, at GUI scale 2. The approved sizes (a mesh in the hand at 64, in the sieve at 16) are written into the mod.
 * Run: java tools/GenSievingPreviews.java &lt;minecraft-client.jar&gt; &lt;nexium.jar&gt;
 */
public class GenSievingPreviews {
    static final File OUT = new File("docs/previews/sieving");
    static final String[] TIERS = {"flint", "iron", "diamond"};
    static final Color FAINT = new Color(0x8A, 0x84, 0xA8, 0x78);

    // Each runs from its outline colour to its highlight
    static final int[][] PALETTES = {
            {0x0C0C10, 0x1E1E25, 0x33333D, 0x4C4C58, 0x6E6E7A, 0xA9A9B6},
            {0x33343A, 0x74767D, 0x989AA1, 0xBDBFC5, 0xDFE1E5, 0xFFFFFF},
            {0x07343A, 0x147C76, 0x23B0A3, 0x4AEDD9, 0x9CF7EC, 0xFFFFFF}};

    public static void main(String[] args) throws IOException {
        GenVoidPreviews.minecraft = new ZipFile(args[0]);
        GenVoidPreviews.nexium = new ZipFile(args[1]);
        GenPreviews.minecraft = GenEmberPreviews.minecraft = GenVoidPreviews.minecraft;
        GenPreviews.nexium = GenEmberPreviews.nexium = GenVoidPreviews.nexium;
        GenPreviews.font = GenPreviews.read(GenVoidPreviews.minecraft, "assets/minecraft/textures/font/ascii.png");
        GenHiResPreviews.font = GenPreviews.font;
        OUT.mkdirs();
        for (int tier = 0; tier < TIERS.length; tier++) {
            for (int size : new int[] {16, 32, 64}) {
                write(item(tier, size), TIERS[tier] + "_mesh_" + size);
                write(net(tier, size), "sieve_" + TIERS[tier] + "_mesh_" + size);
            }
        }
        meshSheet();
        map();
        File textures = new File("src/main/resources/assets/starseed_skies/textures");
        for (String tier : TIERS) {
            ImageIO.write(proposed(tier + "_mesh_64"), "png", new File(textures, "item/" + tier + "_mesh.png"));
            ImageIO.write(proposed("sieve_" + tier + "_mesh_16"), "png", new File(textures, "block/sieve_mesh_" + tier + ".png"));
        }
    }

    static void write(BufferedImage image, String name) throws IOException {
        ImageIO.write(image, "png", new File(OUT, name + ".png"));
    }

    static BufferedImage proposed(String name) throws IOException {
        return ImageIO.read(new File(OUT, name + ".png"));
    }

    // ---------------------------------------------------------------- the meshes

    static void canvas(int size) {
        GenHiResPreviews.size = size;
        GenHiResPreviews.material = new int[size][size][];
        GenHiResPreviews.light = new double[size][size];
        GenHiResPreviews.edged = new boolean[size][size];
    }

    /** The mesh in the hand: the string mesh's wooden frame, strung with the tier's own material and studded where it crosses. */
    static BufferedImage item(int tier, int size) {
        int[] colours = PALETTES[tier];
        if (size == 16) return small(colours);
        canvas(size);
        double[] lines = {15, 23.5, 32, 40.5, 49};
        double r = size == 64 ? 1.8 : 2.0;
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                double x = GenHiResPreviews.at(px), y = GenHiResPreviews.at(py);
                if (x < 8 || x > 56 || y < 8 || y > 56) continue;
                int v = GenHiResPreviews.nearest(lines, x), h = GenHiResPreviews.nearest(lines, y);
                boolean onV = Math.abs(x - lines[v]) <= r, onH = Math.abs(y - lines[h]) <= r;
                if (!onV && !onH) continue;
                boolean vertical = onV && (!onH || (v + h) % 2 == 0);
                double across = vertical ? (x - lines[v]) / r : (y - lines[h]) / r;
                GenHiResPreviews.put(px, py, colours, 0.66 - 0.32 * across, false);
            }
        }
        GenHiResPreviews.frame(2, 62, 7.5);
        for (double[] corner : new double[][] {{6, 6}, {58, 6}, {6, 58}, {58, 58}}) {
            GenHiResPreviews.disc(corner[0], corner[1], 3.0, colours);
            GenHiResPreviews.dot(corner[0] - 0.9, corner[1] - 0.9, 1.0, colours, 1.0);
        }
        for (int v = 0; v < lines.length; v++) {
            for (int h = 0; h < lines.length; h++) {
                if ((v + h) % 2 != 0) continue;
                stud(tier, lines[v], lines[h], colours);
            }
        }
        return GenHiResPreviews.render();
    }

    /** A chip of flint, an iron rivet or a cut diamond. */
    static void stud(int tier, double cx, double cy, int[] colours) {
        for (int py = 0; py < GenHiResPreviews.size; py++) {
            for (int px = 0; px < GenHiResPreviews.size; px++) {
                double dx = GenHiResPreviews.at(px) - cx, dy = GenHiResPreviews.at(py) - cy;
                double reach = switch (tier) {
                    case 0 -> Math.max(Math.abs(dx + dy * 0.4) * 1.2, Math.abs(dy)); // a slanted flake
                    case 1 -> Math.hypot(dx, dy);
                    default -> (Math.abs(dx) + Math.abs(dy)) * 0.8;
                };
                if (reach > 2.8) continue;
                double lit = -(dx + dy) * 0.707 / 2.8;
                double tone = tier == 0 ? (dx + dy < -0.8 ? 0.9 : dx - dy > 1 ? 0.15 : 0.4)
                        : tier == 1 ? 0.55 + 0.45 * lit : (dx * dy > 0 ? 0.55 : 0.8) + 0.4 * lit;
                GenHiResPreviews.put(px, py, colours, tone, true);
            }
        }
    }

    /** By hand at 16 by 16, over the string mesh's own shape. */
    static BufferedImage small(int[] colours) {
        String[] rows = {
                "................", ".22ffffffffff22.", ".2sfsf..sf..s2f.", ".f.s.s.s.s.s.sf.", ".f..sf..sf..sff.", ".f..sf..sf..sf..",
                ".ffff2ffff2ffff.", ".fs..sf..sf..sf.", ".f.s.s.s.s.s.sf.", ".f..sf..sf..sff.", ".f..sf..sf..sfs.", ".ffff2ffff2ffff.",
                ".fs..sf..sf..sf.", ".f.s.s.s.s.s.sf.", ".22ffffffffff22.", "................"};
        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                char c = rows[y].charAt(x);
                if (c != '.') image.setRGB(x, y, 0xFF000000 | colours[c == 'f' ? 2 : c == 's' ? 3 : 5]);
            }
        }
        return image;
    }

    /** The net seen in the sieve. Only sixteenths 2 to 14 show; the gaps are see-through. */
    static BufferedImage net(int tier, int size) {
        int[] colours = PALETTES[tier];
        canvas(size);
        double k = size / 16.0;
        double[] lines = {3.5, 6.5, 9.5, 12.5};
        double half = size == 64 ? 0.45 : 0.5;
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                double x = (px + 0.5) / k, y = (py + 0.5) / k;
                if (x < 2 || x > 14 || y < 2 || y > 14) continue;
                int v = GenHiResPreviews.nearest(lines, x), h = GenHiResPreviews.nearest(lines, y);
                boolean onV = Math.abs(x - lines[v]) <= half, onH = Math.abs(y - lines[h]) <= half;
                double stud = Math.hypot(x - lines[v], y - lines[h]);
                if (stud <= (size == 16 ? 0.5 : 0.85)) {
                    double lit = (lines[v] - x) + (lines[h] - y);
                    GenHiResPreviews.put(px, py, colours, size == 16 ? 0.95 : 0.65 + 0.35 * lit, false);
                    continue;
                }
                if (!onV && !onH) continue;
                boolean vertical = onV && (!onH || (v + h) % 2 == 0);
                double across = vertical ? (x - lines[v]) / half : (y - lines[h]) / half;
                GenHiResPreviews.put(px, py, colours, size == 16 ? 0.55 : 0.6 - 0.3 * across, false);
            }
        }
        return GenHiResPreviews.render();
    }

    /** One row a mesh, with today's string mesh first: the item at each size, then the sieve with its net at each size. */
    static void meshSheet() throws IOException {
        int left = 120, top = 40, cell = 210, block = 264, cellH = 270;
        BufferedImage sheet = new BufferedImage(left + cell * 3 + block * 3, top + cellH * 4, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = sheet.createGraphics();
        g.setColor(new Color(0x2B2640));
        g.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
        int[] sizes = {16, 32, 64};
        for (int i = 0; i < 3; i++) {
            String name = "item " + sizes[i];
            GenHiResPreviews.text(g, name, left + i * cell + (cell - GenHiResPreviews.width(name) * 2) / 2, 14, Color.WHITE);
            name = "in sieve " + sizes[i];
            GenHiResPreviews.text(g, name, left + 3 * cell + i * block + (block - GenHiResPreviews.width(name) * 2) / 2, 14, Color.WHITE);
        }
        BufferedImage frameTop = GenTreePreviews.texture("block/sieve_frame_top");
        BufferedImage frameSide = GenTreePreviews.texture("block/sieve_frame_side");
        String[] names = {"string", "flint", "iron", "diamond"};
        for (int row = 0; row < 4; row++) {
            int y = top + row * cellH;
            g.setColor(new Color(0x4A4368));
            g.fillRect(8, y, sheet.getWidth() - 16, 2);
            GenHiResPreviews.text(g, names[row], 16, y + 100, new Color(0x45D9D0));
            if (row == 0) GenHiResPreviews.text(g, "(today)", 16, y + 124, new Color(0xAAA5C4));
            for (int i = 0; i < 3; i++) {
                BufferedImage item = row > 0 ? proposed(TIERS[row - 1] + "_mesh_" + sizes[i])
                        : i == 0 ? ImageIO.read(new File("docs/previews/textures/string_mesh.png"))
                        : ImageIO.read(new File("docs/previews/hires/string_mesh_" + sizes[i] + ".png"));
                g.drawImage(item, left + i * cell + (cell - 192) / 2, y + 22, 192, 192, null);
                BufferedImage net = row > 0 ? proposed("sieve_" + TIERS[row - 1] + "_mesh_" + sizes[i])
                        : ImageIO.read(new File("docs/previews/hires/sieve_mesh_" + sizes[i] + ".png"));
                g.drawImage(GenHiResPreviews.isometric(new BufferedImage[] {frameTop, frameSide, net}, block, cellH - 4),
                        left + 3 * cell + i * block, y + 3, null);
            }
        }
        g.dispose();
        write(sheet, "meshes");
    }

    // ---------------------------------------------------------------- the map

    record Find(String icon, int count, int state) {}

    /** 2 lit, 1 open, 0 locked, as on the other maps. */
    static final Find[] GRAVEL = {
            new Find("mc:item/flint", 32, 2), new Find("mc:item/coal", 32, 2), new Find("mc:item/iron_nugget", 32, 2),
            new Find("mc:item/copper_nugget", 32, 1), new Find("mc:item/gold_nugget", 8, 1), new Find("mc:item/redstone", 16, 1),
            new Find("mc:item/lapis_lazuli", 8, 1), new Find("mc:item/clay_ball", 32, 1), new Find("mc:item/amethyst_shard", 4, 1),
            new Find("mc:item/kelp", 4, 1)};
    static final Find[] DIRT = {
            new Find("ss:item/pebble", 64, 2), new Find("mc:item/wheat_seeds", 16, 2), new Find("mc:item/beetroot_seeds", 8, 1),
            new Find("mc:item/pumpkin_seeds", 4, 1), new Find("mc:item/melon_seeds", 4, 1), new Find("ss:item/stardust", 8, 2),
            new Find("mc:item/sugar_cane", 4, 2), new Find("cube:mc:block/cactus_top,mc:block/cactus_side", 4, 1),
            new Find("mc:item/bamboo", 4, 1), new Find("cube:mc:block/moss_block", 4, 1)};
    static final String[] TOOLS = {"ss:item/wooden_hammer", "ss:item/stone_hammer", "sieve", "ss:item/string_mesh", "flint",
            "iron", "diamond", "auto"};
    static final int[] TOOL_STATE = {2, 2, 2, 2, 1, 0, 0, 0};

    static void map() throws IOException {
        Screen s = new Screen();
        wheel(s, 262, "Gravel", "cube:mc:block/gravel", GRAVEL);
        wheel(s, 506, "Dirt", "cube:mc:block/dirt", DIRT);
        for (int i = 1; i < TOOLS.length; i++) s.line(168 + (i - 1) * 62, 247, 168 + i * 62, 247, TOOL_STATE[i]);
        for (int i = 0; i < TOOLS.length; i++) {
            BufferedImage icon = switch (TOOLS[i]) {
                case "flint", "iron", "diamond" -> proposed(TOOLS[i] + "_mesh_64");
                case "auto" -> autoSieve();
                default -> GenPreviews.icon(TOOLS[i]);
            };
            s.star(icon, 168 + i * 62, 247, TOOL_STATE[i], false, 0);
        }
        // The pointer is on the amethyst, a rare find
        double angle = Math.toRadians(-90 + 8 * 36);
        s.brackets(262 + (int) Math.round(76 * Math.cos(angle)), 128 + (int) Math.round(76 * Math.sin(angle)));
        s.panel("Amethyst shard", "Rarely in gravel: 2 in 100 with string, 4 in 100 with diamond.",
                GenPreviews.icon("mc:item/amethyst_shard"));
        s.progress("You have 1 of 4", 1, 4);
        s.text("Reward", 190, 338, GenPreviews.GREY);
        s.item(GenPreviews.icon("cube:mc:block/gravel"), 232, 334);
        s.text("x32", 251, 338, GenPreviews.WHITE);
        s.item(GenPreviews.icon("ss:item/stardust"), 274, 334);
        s.text("x2", 293, 338, GenPreviews.WHITE);
        String hint = "Click the star to hand them in";
        s.text(hint, 626 - GenPreviews.textWidth(hint), 338, GenPreviews.GREY);
        s.save("star-chart-sieving.png");
    }

    static BufferedImage autoSieve() throws IOException {
        BufferedImage top = GenTreePreviews.texture("block/auto_sieve_top"), side = GenTreePreviews.texture("block/auto_sieve_side");
        return GenPreviews.block(top, side, side, new double[][] {{0, 0, 0, 16, 16, 16}});
    }

    /** The material in the middle and its ten finds round it, in any order. */
    static void wheel(Screen s, int cx, String name, String hub, Find[] finds) throws IOException {
        int cy = 128;
        List<int[]> at = new ArrayList<>();
        for (int i = 0; i < finds.length; i++) {
            double angle = Math.toRadians(-90 + i * 36);
            at.add(new int[] {cx + (int) Math.round(76 * Math.cos(angle)), cy + (int) Math.round(76 * Math.sin(angle))});
            s.line(cx, cy, at.get(i)[0], at.get(i)[1], finds[i].state());
        }
        for (int i = 0; i < finds.length; i++) {
            s.star(GenPreviews.icon(finds[i].icon()), at.get(i)[0], at.get(i)[1], finds[i].state(), false, finds[i].count());
        }
        s.star(GenPreviews.icon(hub), cx, cy, 2, true, 0);
        s.text(name, cx - 108, 44, GenPreviews.TEAL);
    }

    /** The sky and the list at twice the size, with what is drawn in GUI units laid over it. */
    static class Screen {
        final BufferedImage screen = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_ARGB);
        final BufferedImage over = new BufferedImage(640, 360, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D big = screen.createGraphics();
        final Graphics2D g = over.createGraphics();
        final List<Object[]> items = new ArrayList<>();
        int lit, total;
        /** The map that is showing, and whether the list has a second map of sieving under the first. */
        String title = "Sieving";
        boolean deep;
        String deepCount = "";
        /** Another list on the left, for the sketches of other maps; null for the Sieving ones. */
        String[][] rows;

        Screen() throws IOException {
            big.drawImage(GenTreePreviews.texture("gui/chart/sky"), 0, 0, 1280, 720, null);
        }

        void line(int x0, int y0, int x1, int y1, int state) {
            int thick = state == 2 ? 2 : 1, steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
            big.setColor(state == 2 ? GenPreviews.TEAL : state == 1 ? GenPreviews.PEACH : FAINT);
            for (int i = 0; i <= steps; i++) {
                if (state == 1 && i % 6 >= 3) continue;
                int x = x0 + Math.round((float) (x1 - x0) * i / steps), y = y0 + Math.round((float) (y1 - y0) * i / steps);
                big.fillRect(x * 2, y * 2, thick * 2, thick * 2);
            }
        }

        void star(BufferedImage icon, int x, int y, int state, boolean hub, int count) throws IOException {
            total++;
            if (state == 2) lit++;
            String node = "gui/chart/node_" + (hub ? "big_" : "") + (state == 2 ? "lit" : state == 1 ? "open" : "locked");
            big.drawImage(GenTreePreviews.texture(node), x * 2 - 32, y * 2 - 32, 64, 64, null);
            big.drawImage(state == 0 ? GenPreviews.dim(icon) : icon, x * 2 - 16, y * 2 - 16, 32, 32, null);
            if (count > 0) { // how many it asks for, as a stack shows its count
                String words = String.valueOf(count);
                GenPreviews.draw(g, words, x + 13 - GenPreviews.textWidth(words), y + 3, GenPreviews.WHITE);
            }
        }

        void brackets(int x, int y) {
            g.setColor(GenPreviews.WHITE);
            for (int sx = -1; sx <= 1; sx += 2) {
                for (int sy = -1; sy <= 1; sy += 2) {
                    g.fillRect(x + (sx < 0 ? -17 : 11), y + (sy < 0 ? -17 : 16), 6, 1);
                    g.fillRect(x + (sx < 0 ? -17 : 16), y + (sy < 0 ? -17 : 11), 1, 6);
                }
            }
        }

        void text(String words, int x, int y, Color colour) {
            GenPreviews.draw(g, words, x, y, colour);
        }

        /** An item in GUI units, drawn after everything else so the panel does not cover it. */
        void item(BufferedImage image, int x, int y) {
            items.add(new Object[] {image, x, y});
        }

        void panel(String title, String words, BufferedImage icon) {
            GenPreviews.panel(g, 142, 272, 494, 84);
            text(title, 190, 280, GenPreviews.PEACH);
            text(words, 190, 294, GenPreviews.WHITE);
            items.add(new Object[] {icon, 150, 280, 32});
        }

        void progress(String words, int have, int need) {
            text(words, 190, 316, GenPreviews.WHITE);
            g.setColor(new Color(0x2A2350));
            g.fillRect(310, 317, 156, 6);
            g.setColor(GenPreviews.TEAL);
            g.fillRect(310, 317, 156 * have / need, 6);
        }

        void save(String name) throws IOException {
            GenPreviews.panel(g, 4, 4, 132, 352);
            text("STAR CHART", 14, 12, GenPreviews.PEACH);
            String[][] list = rows != null ? rows : new String[][] {{"Story", null, null}, {"I. Driftwood", "27/27", "on"}, {"II. Ember", "25/25", "on"},
                    {"III. Current", "14/27", "on"}, {"IV. Void", "0/29", null}, {"V. Supernova", "", null}, {"Growth", null, null},
                    {"Star Trees", "9/29", "on"}, {"Production", null, null}, {"Sieving", lit + "/" + total, "on"},
                    {"Storage & Power", null, null}, {"Nexium", "", null}, {"Challenges", null, null}, {"Trophies", "2/15", "on"}};
            if (deep) {
                List<String[]> longer = new ArrayList<>(List.of(list));
                longer.add(10, new String[] {"Deep Sieving", deepCount, "on"});
                if (!title.equals("Sieving")) longer.get(9)[1] = "15/33";
                list = longer.toArray(String[][]::new);
            }
            int y = 30;
            for (String[] line : list) {
                if (line[1] == null) {
                    y += 4;
                    text(line[0], 12, y, GenPreviews.TEAL);
                } else {
                    if (line[0].equals(title)) {
                        g.setColor(new Color(47, 214, 207, 60));
                        g.fillRect(9, y - 3, 122, 14);
                    }
                    text(line[0], 18, y, line[2] == null ? GenPreviews.GREY : GenPreviews.WHITE);
                    if (!line[1].isEmpty()) text(line[1], 128 - GenPreviews.textWidth(line[1]), y, GenPreviews.GREY);
                }
                y += 16;
            }
            text(title, 150, 12, GenPreviews.WHITE);
            text(lit + " of " + total + " lit", 150, 24, GenPreviews.GREY);
            g.setColor(new Color(0x2A2350));
            g.fillRect(470, 16, 156, 6);
            g.setColor(GenPreviews.TEAL);
            g.fillRect(470, 16, 156 * lit / total, 6);
            g.dispose();
            big.drawImage(over, 0, 0, 1280, 720, null);
            for (Object[] item : items) {
                int size = item.length > 3 ? (int) item[3] : 16;
                big.drawImage((BufferedImage) item[0], (int) item[1] * 2, (int) item[2] * 2, size * 2, size * 2, null);
            }
            big.dispose();
            ImageIO.write(screen, "png", new File(OUT, name));
        }
    }
}
