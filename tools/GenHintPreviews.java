import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

/**
 * The way to the nearest fortress, as it was sketched for approval: on the two stars that need one, and on screen while one is pinned.
 * Draws the sketches into docs/previews/void and writes the approved 16 by 16 arrow into the mod.
 * Run: java tools/GenHintPreviews.java &lt;minecraft-client.jar&gt; [a screenshot of the void Nether, 1280 by 720, for the sketch of it]
 */
public class GenHintPreviews {
    static final File OUT = new File("docs/previews/void");
    static final int[] SIZES = {16, 32, 64};
    static final int[] NEEDLE = {0x06302E, 0x0F5E59, 0x17877F, 0x2FD6CF, 0x8FF0EA, 0xFFFFFF};

    public static void main(String[] args) throws IOException {
        ZipFile minecraft = new ZipFile(args[0]);
        GenPreviews.minecraft = GenEmberPreviews.minecraft = minecraft;
        GenPreviews.font = GenPreviews.read(minecraft, "assets/minecraft/textures/font/ascii.png");
        GenHiResPreviews.font = GenPreviews.font;
        OUT.mkdirs();
        for (int size : SIZES) ImageIO.write(arrow(size), "png", new File(OUT, "fortress_arrow_" + size + ".png"));
        if (args.length > 1) hint(ImageIO.read(new File(args[1])));
        sizes();
        File art = new File("src/main/resources/assets/starseed_skies/textures/gui/fortress_arrow.png");
        ImageIO.write(arrow(16), "png", art);
    }

    /** An arrow pointing up, lit from the left like a compass needle. */
    static BufferedImage arrow(int size) {
        if (size == 16) {
            return GenEmberPreviews.rows("01234", new int[] {NEEDLE[0], NEEDLE[1], NEEDLE[2], NEEDLE[3], NEEDLE[4]},
                    "................",
                    ".......00.......",
                    "......0430......",
                    ".....044320.....",
                    "....04443220....",
                    "...0444432220...",
                    "..044444322220..",
                    ".04444443222220.",
                    ".00000432200000.",
                    ".....043220.....",
                    ".....043220.....",
                    ".....043220.....",
                    ".....043220.....",
                    ".....043220.....",
                    ".....000000.....",
                    "................");
        }
        GenHiResPreviews.size = size;
        GenHiResPreviews.material = new int[size][size][];
        GenHiResPreviews.light = new double[size][size];
        GenHiResPreviews.edged = new boolean[size][size];
        GenEmberPreviews.paint(NEEDLE, true, (x, y) -> {
            double off = Math.abs(x - 32);
            boolean head = y >= 4 && y <= 34 && off <= (y - 4) * 0.9;
            boolean shaft = y > 34 && y <= 59 && off <= 10;
            if (!head && !shaft) return -1;
            double t = x < 32 ? 0.74 : 0.42;
            if (off < 2) t += 0.14; // the ridge down the middle
            return Math.min(1, t + Math.max(0, 20 - y) / 80);
        });
        return GenHiResPreviews.render();
    }

    /** The arrow turned to an angle, as the game would draw it into a square of this many screen pixels. */
    static BufferedImage turned(BufferedImage arrow, double degrees, int pixels) {
        BufferedImage out = new BufferedImage(pixels, pixels, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        AffineTransform turn = AffineTransform.getRotateInstance(Math.toRadians(degrees), pixels / 2.0, pixels / 2.0);
        turn.scale((double) pixels / arrow.getWidth(), (double) pixels / arrow.getHeight());
        g.drawImage(arrow, turn, null);
        g.dispose();
        return out;
    }

    /** The corner of the screen while the star is pinned, at GUI scale 2. */
    static void onScreen(Graphics2D g, BufferedImage arrow, double degrees, String distance) {
        BufferedImage over = new BufferedImage(120, 34, BufferedImage.TYPE_INT_ARGB);
        Graphics2D o = over.createGraphics();
        GenPreviews.panel(o, 0, 0, 92, 30);
        GenPreviews.draw(o, "Fortress", 29, 6, GenPreviews.PEACH);
        GenPreviews.draw(o, distance, 29, 17, GenPreviews.WHITE);
        o.dispose();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(over, 0, 0, 240, 68, null);
        g.drawImage(turned(arrow, degrees, 32), 14, 14, null);
    }

    /**
     * The panel along the bottom of the chart with Fortress Fire under the mouse, at GUI scale 2, laid out as ChartScreen does it:
     * 490 units wide in a 1280 by 720 window and 295 in the game's usual 854 by 480. Only the bottom line is new.
     */
    static BufferedImage panel(BufferedImage arrow, int width, boolean inNether) throws IOException {
        BufferedImage gui = new BufferedImage(width, 84, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = gui.createGraphics();
        GenPreviews.panel(g, 0, 0, width, 84);
        GenPreviews.draw(g, "Fortress Fire", 48, 7, GenPreviews.PEACH);
        String[] lines = width > 400
                ? new String[] {"Fortresses still float out there. Bridge to one and bring eight blaze rods."}
                : new String[] {"Fortresses still float out there. Bridge to", "one and bring eight blaze rods."};
        for (int i = 0; i < lines.length; i++) GenPreviews.draw(g, lines[i], 48, 19 + i * 11, GenPreviews.WHITE);
        GenPreviews.draw(g, "Needs", 48, 57, GenPreviews.GREY);
        GenPreviews.draw(g, "x8", 104, 57, GenPreviews.WHITE);
        GenPreviews.draw(g, "Reward", 148, 57, GenPreviews.GREY);
        GenPreviews.draw(g, "x8", 210, 57, GenPreviews.WHITE);
        // The bottom line stays as it is today. The longest thing it says is used in the small window, to show nothing collides.
        String status = width > 400 ? "You have 0 of 8" : "Light the star before this one first";
        GenPreviews.draw(g, status, 48, 71, GenPreviews.GREY);
        if (width > 400) {
            String hint = "Right-click a star to pin it";
            GenPreviews.draw(g, hint, width - 8 - GenPreviews.textWidth(hint), 71, GenPreviews.GREY);
        }
        // The way goes on the title's line, which has room at every window size
        int arrowAt = 0;
        if (inNether) {
            String way = "Fortress: 597 blocks";
            int text = width - 8 - GenPreviews.textWidth(way);
            arrowAt = text - 15;
            GenPreviews.draw(g, way, text, 7, GenPreviews.TEAL);
        } else {
            String way = "Find the way in the Nether";
            GenPreviews.draw(g, way, width - 8 - GenPreviews.textWidth(way), 7, GenPreviews.GREY);
        }
        g.dispose();

        BufferedImage screen = new BufferedImage(width * 2, 168, BufferedImage.TYPE_INT_ARGB);
        Graphics2D s = screen.createGraphics();
        s.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        s.drawImage(gui, 0, 0, width * 2, 168, null);
        s.drawImage(GenEmberPreviews.icon("mc:item/blaze_rod"), 16, 20, 64, 64, null);
        s.drawImage(GenEmberPreviews.icon("mc:item/blaze_rod"), 170, 106, 32, 32, null);
        s.drawImage(GenEmberPreviews.icon("mc:item/gold_ingot"), 382, 106, 32, 32, null);
        if (inNether) s.drawImage(turned(arrow, 52, 24), arrowAt * 2, 10, null);
        s.dispose();
        return screen;
    }

    /** The two places the way shows, drawn with the 16 by 16 arrow. */
    static void hint(BufferedImage nether) throws IOException {
        BufferedImage arrow = arrow(16);
        BufferedImage img = new BufferedImage(1280, 1420, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0x2B2640));
        g.fillRect(0, 0, 1280, 1420);
        caption(g, "On screen in the Nether while the star is pinned: the arrow turns as you do", 16);
        g.drawImage(nether, 0, 44, null);
        Graphics2D corner = (Graphics2D) g.create(8, 52, 240, 68);
        onScreen(corner, arrow, 52, "597 blocks");
        corner.dispose();
        String[] captions = {"In the chart, in the Nether", "In the game's usual window size", "In the chart, anywhere else"};
        BufferedImage[] panels = {panel(arrow, 490, true), panel(arrow, 295, true), panel(arrow, 490, false)};
        for (int i = 0; i < 3; i++) {
            caption(g, captions[i], 790 + i * 210);
            g.drawImage(panels[i], (1280 - panels[i].getWidth()) / 2, 820 + i * 210, null);
        }
        g.dispose();
        ImageIO.write(img, "png", new File(OUT, "fortress-hint.png"));
    }
    static void caption(Graphics2D g, String words, int y) {
        GenHiResPreviews.text(g, words, (1280 - GenHiResPreviews.width(words) * 2) / 2, y, new Color(0x9C96BC));
    }

    /** Each size: the art itself, then as it comes out on screen, turned eight ways, enlarged twice to show the pixels. */
    static void sizes() throws IOException {
        int top = 46, rowHeight = 190;
        BufferedImage img = new BufferedImage(1240, top + rowHeight * 3, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0x2B2640));
        g.fillRect(0, 0, img.getWidth(), img.getHeight());
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        GenEmberPreviews.title(g, "the art", 90, 170);
        GenEmberPreviews.title(g, "in the corner", 280, 250);
        GenEmberPreviews.title(g, "turned, as on screen, enlarged twice", 560, 660);
        for (int row = 0; row < SIZES.length; row++) {
            int y = top + row * rowHeight;
            GenEmberPreviews.rule(g, img.getWidth(), y, SIZES[row], 90);
            BufferedImage arrow = arrow(SIZES[row]);
            g.drawImage(arrow, 100, y + 20, 128, 128, null);
            Graphics2D corner = (Graphics2D) g.create(286, y + 60, 240, 68);
            onScreen(corner, arrow, 52, "597 blocks");
            corner.dispose();
            for (int i = 0; i < 8; i++) g.drawImage(turned(arrow, i * 45, 32), 562 + i * 82, y + 62, 64, 64, null);
        }
        g.dispose();
        ImageIO.write(img, "png", new File(OUT, "fortress-arrow.png"));
    }
}
