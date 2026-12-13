import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

/**
 * Two layouts for the Star Trees map, drawn into docs/previews/trees as the game would show them at GUI scale 2, part way there.
 * Run: java tools/GenTreePreviews.java &lt;minecraft-client.jar&gt; &lt;nexium.jar&gt;
 */
public class GenTreePreviews {
    static final File OUT = new File("docs/previews/trees");
    static final Color PEACH_LINE = GenPreviews.PEACH, FAINT = new Color(0x8A, 0x84, 0xA8, 0x78);

    /** One tree: its name, how many each harvest step asks for, and how far this player has come (-1: not reached yet). */
    record Tree(String name, String shortName, String seed, String harvest, int[] counts, int lit) {}

    static final Tree[] TREES = {
            new Tree("Starwood", "Starwood", "star_sapling", "starlog", new int[] {16, 64, 256}, 2),
            new Tree("Stonebloom", "Stone", "stone_sapling", "ours:pebble", new int[] {32, 128, 512}, 3),
            new Tree("Ironbloom", "Iron", "iron_sapling", "mc:item/iron_nugget", new int[] {32, 128, 512}, 1),
            new Tree("Copperbloom", "Copper", "copper_sapling", "mc:item/copper_nugget", new int[] {32, 128, 512}, 0),
            new Tree("Goldbloom", "Gold", "gold_sapling", "mc:item/gold_nugget", new int[] {32, 128, 512}, 0),
            new Tree("Diamondbloom", "Diamond", "diamond_sapling", "nx:item/diamond_nugget", new int[] {16, 64, 256}, -1),
            new Tree("Emeraldbloom", "Emerald", "emerald_sapling", "mc:item/emerald", new int[] {4, 16, 64}, -1),
            new Tree("Supernova", "Supernova", "supernova_sapling", null, new int[] {}, -1)};

    public static void main(String[] args) throws IOException {
        GenVoidPreviews.minecraft = new ZipFile(args[0]);
        GenVoidPreviews.nexium = new ZipFile(args[1]);
        GenPreviews.minecraft = GenEmberPreviews.minecraft = GenVoidPreviews.minecraft;
        GenPreviews.nexium = GenEmberPreviews.nexium = GenVoidPreviews.nexium;
        GenPreviews.font = GenPreviews.read(GenVoidPreviews.minecraft, "assets/minecraft/textures/font/ascii.png");
        GenHiResPreviews.font = GenPreviews.font;
        OUT.mkdirs();
        upward();
        rows();
    }

    // ---------------------------------------------------------------- the two layouts

    /** Each tree is a column that grows upward, all eight on one screen. */
    static void upward() throws IOException {
        Screen s = new Screen();
        for (int i = 0; i < TREES.length; i++) {
            Tree tree = TREES[i];
            int x = 178 + i * 60;
            for (int step = 1; step <= tree.counts().length; step++) {
                s.line(x, 226 - (step - 1) * 44, x, 226 - step * 44, state(tree, step));
            }
            for (int step = 0; step <= tree.counts().length; step++) s.star(tree, step, x, 226 - step * 44);
            s.text(tree.shortName(), x - GenPreviews.textWidth(tree.shortName()) / 2, 246, tree.lit() < 0 ? GenPreviews.GREY : GenPreviews.WHITE);
        }
        // The pointer is on the first iron harvest
        int x = 178 + 2 * 60, y = 182;
        s.brackets(x, y);
        s.panel("Ironbloom: first harvest", "Hand in 32 iron nuggets.", icon("mc:item/iron_nugget"));
        s.progress("You have 20 of 32", 20, 32);
        s.text("Reward", 190, 338, GenPreviews.GREY);
        s.item(icon("mc:item/bone_meal"), 232, 334);
        s.text("x8", 251, 338, GenPreviews.WHITE);
        s.text("Click the star to hand them in", 626 - GenPreviews.textWidth("Click the star to hand them in"), 338, GenPreviews.GREY);
        s.save("star-chart-trees-up.png");
    }

    /** Each tree is a row read left to right, in two stacks of four. */
    static void rows() throws IOException {
        Screen s = new Screen();
        for (int i = 0; i < TREES.length; i++) {
            Tree tree = TREES[i];
            int left = i < 4 ? 142 : 390, x = left + 84, y = 66 + (i % 4) * 56;
            for (int step = 1; step <= tree.counts().length; step++) s.line(x + (step - 1) * 42, y, x + step * 42, y, state(tree, step));
            for (int step = 0; step <= tree.counts().length; step++) s.star(tree, step, x + step * 42, y);
            s.text(tree.shortName(), left + 6, y - 4, tree.lit() < 0 ? GenPreviews.GREY : GenPreviews.TEAL);
        }
        // The pointer is on the gold tree's own star, which shows how to get it
        s.brackets(390 + 84, 66);
        s.panel("Goldbloom", "Its leaves give gold nuggets, most of all to a crook.", texture("block/gold_sapling"));
        s.text("Seed", 190, 312, GenPreviews.GREY);
        s.item(texture("block/stone_sapling"), 220, 308);
        s.text("+", 240, 312, GenPreviews.WHITE);
        s.item(icon("mc:item/gold_nugget"), 250, 308);
        s.text("x4", 269, 312, GenPreviews.WHITE);
        s.text("=", 286, 312, GenPreviews.WHITE);
        s.item(texture("block/gold_sapling"), 297, 308);
        s.text("It lights when the tree grows in this world", 190, 338, GenPreviews.GREY);
        s.save("star-chart-trees-rows.png");
    }

    /** 2 lit, 1 open, 0 locked. Step 0 is the tree itself. */
    static int state(Tree tree, int step) {
        if (tree.lit() < 0) return 0;
        return step < tree.lit() ? 2 : step == tree.lit() ? 1 : 0;
    }

    // ---------------------------------------------------------------- drawing

    static BufferedImage texture(String path) throws IOException {
        return ImageIO.read(new File(GenVoidPreviews.TEXTURES + path + ".png"));
    }

    static BufferedImage icon(String spec) throws IOException {
        if (spec.equals("starlog")) {
            BufferedImage top = texture("block/star_log_top"), side = texture("block/star_log");
            return GenPreviews.block(top, side, side, new double[][] {{0, 0, 0, 16, 16, 16}});
        }
        if (spec.startsWith("ours:")) return texture("item/" + spec.substring(5));
        return GenEmberPreviews.icon(spec);
    }

    /** The sky and the list at twice the size, with what is drawn in GUI units laid over it. */
    static class Screen {
        final BufferedImage screen = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_ARGB);
        final BufferedImage over = new BufferedImage(640, 360, BufferedImage.TYPE_INT_ARGB);
        final Graphics2D big = screen.createGraphics();
        final Graphics2D g = over.createGraphics();
        int lit, total;

        Screen() throws IOException {
            big.drawImage(texture("gui/chart/sky"), 0, 0, 1280, 720, null);
        }

        void line(int x0, int y0, int x1, int y1, int state) {
            int thick = state == 2 ? 2 : 1, steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
            big.setColor(state == 2 ? GenPreviews.TEAL : state == 1 ? PEACH_LINE : FAINT);
            for (int i = 0; i <= steps; i++) {
                if (state == 1 && i % 6 >= 3) continue;
                int x = x0 + Math.round((float) (x1 - x0) * i / steps), y = y0 + Math.round((float) (y1 - y0) * i / steps);
                big.fillRect(x * 2, y * 2, thick * 2, thick * 2);
            }
        }

        void star(Tree tree, int step, int x, int y) throws IOException {
            int state = state(tree, step);
            total++;
            if (state == 2) lit++;
            String node = "gui/chart/node_" + (step == 0 ? "big_" : "") + (state == 2 ? "lit" : state == 1 ? "open" : "locked");
            big.drawImage(texture(node), x * 2 - 32, y * 2 - 32, 64, 64, null);
            BufferedImage item = step == 0 ? texture("block/" + tree.seed()) : icon(tree.harvest());
            big.drawImage(state == 0 ? GenPreviews.dim(item) : item, x * 2 - 16, y * 2 - 16, 32, 32, null);
            if (step > 0) { // how many it asks for, as a stack shows its count
                String count = String.valueOf(tree.counts()[step - 1]);
                GenPreviews.draw(g, count, x + 13 - GenPreviews.textWidth(count), y + 3, state == 0 ? GenPreviews.GREY : GenPreviews.WHITE);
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

        final java.util.List<Object[]> items = new java.util.ArrayList<>();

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
            String[][] list = {{"Story", null, null}, {"I. Driftwood", "27/27", "on"}, {"II. Ember", "25/25", "on"},
                    {"III. Current", "14/27", "on"}, {"IV. Void", "0/29", null}, {"V. Supernova", "", null}, {"Growth", null, null},
                    {"Star Trees", lit + "/" + total, "on"}, {"Production", null, null}, {"Sieving", "", null},
                    {"Storage & Power", null, null}, {"Nexium", "", null}, {"Challenges", null, null}, {"Trophies", "2/15", "on"}};
            int y = 30;
            for (String[] line : list) {
                if (line[1] == null) {
                    y += 4;
                    text(line[0], 12, y, GenPreviews.TEAL);
                } else {
                    if (line[0].equals("Star Trees")) {
                        g.setColor(new Color(47, 214, 207, 60));
                        g.fillRect(9, y - 3, 122, 14);
                    }
                    text(line[0], 18, y, line[2] == null ? GenPreviews.GREY : GenPreviews.WHITE);
                    if (!line[1].isEmpty()) text(line[1], 128 - GenPreviews.textWidth(line[1]), y, GenPreviews.GREY);
                }
                y += 16;
            }
            text("Star Trees", 150, 12, GenPreviews.WHITE);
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
