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
 * Sketches of three ways to show how far the sieve is through its block: the heap sinking, a bar by the crosshair and words above the
 * hotbar. Writes to docs/previews/sieve-progress and nothing into the mod.
 * {@code java tools\GenSieveProgressPreviews.java <minecraft-client.jar> <nexium.jar>}
 */
public class GenSieveProgressPreviews {
    static final int CLICKS = 8;
    static final Color WHITE = Color.WHITE, TEAL = new Color(0x2FD6CF), EDGE = new Color(0x6E5FA8), HOLLOW = new Color(0x120E24);

    static BufferedImage side, top, mesh, gravel;

    public static void main(String[] args) throws IOException {
        ZipFile minecraft = new ZipFile(args[0]);
        GenHiResPreviews.font = GenPreviews.read(minecraft, "assets/minecraft/textures/font/ascii.png");
        side = GenPreviews.modTexture("block/sieve_frame_side");
        top = GenPreviews.modTexture("block/sieve_frame_top");
        mesh = GenPreviews.modTexture("block/sieve_mesh");
        gravel = GenPreviews.read(minecraft, "assets/minecraft/textures/block/gravel.png");
        File out = new File("docs/previews/sieve-progress");
        out.mkdirs();

        int width = 1000, row = 250;
        BufferedImage img = GenTitanPreviews.sky(width, 3 * row, 53);
        Graphics2D g = img.createGraphics();

        // A: the heap itself goes down, a step for every click
        title(g, "A. The heap sinks, a step for each click", 0);
        int[] done = {0, 2, 4, 6, 7};
        for (int i = 0; i < done.length; i++) {
            g.drawImage(sieve(done[i], 7.5), 10 + i * 196, 40, null);
            GenTitanPreviews.caption(g, done[i] == 0 ? "just loaded" : done[i] + " of " + CLICKS + " clicks", 10 + i * 196, 190, 222,
                    WHITE);
        }

        // B: a small bar under the crosshair, there whenever a loaded sieve is looked at
        title(g, "B. A bar under the crosshair while you look at it", row);
        g.drawImage(sieve(3, 9), 405, row + 30, null);
        crosshair(g, 500, row + 112);
        bar(g, 500 - 48, row + 130, 3);

        // C: words above the hotbar, after each click
        title(g, "C. Words above the hotbar after each click", 2 * row);
        g.drawImage(sieve(3, 7), 405, 2 * row + 10, null);
        crosshair(g, 500, 2 * row + 92);
        GenTitanPreviews.caption(g, "Sifting gravel: 3 of " + CLICKS, 0, width, 2 * row + 180, WHITE);
        for (int i = 0; i < 9; i++) {
            g.setColor(EDGE);
            g.fillRect(320 + i * 40, 2 * row + 202, 40, 40);
            g.setColor(HOLLOW);
            g.fillRect(323 + i * 40, 2 * row + 205, 34, 34);
        }
        g.dispose();
        ImageIO.write(img, "png", new File(out, "options.png"));
    }

    static void title(Graphics2D g, String words, int y) {
        g.setColor(new Color(0, 0, 0, 90));
        g.fillRect(0, y, 1000, 30);
        GenTitanPreviews.caption(g, words, 0, 1000, y + 8, WHITE);
    }

    /** The sieve as its model draws it, with the gravel {@code done} clicks down. */
    static BufferedImage sieve(int done, double scale) {
        List<GenStarwoodPreviews.Box> boxes = new ArrayList<>();
        for (int[] leg : new int[][] {{0, 0}, {14, 0}, {0, 14}, {14, 14}}) {
            boxes.add(GenStarwoodPreviews.box(leg[0], 0, leg[1], leg[0] + 2, 10, leg[1] + 2, side));
        }
        for (int[] rail : new int[][] {{0, 0, 16, 2}, {0, 14, 16, 16}, {0, 2, 2, 14}, {14, 2, 16, 14}}) {
            boxes.add(GenStarwoodPreviews.box(rail[0], 10, rail[1], rail[2], 12, rail[3], side).top(top));
        }
        boxes.add(GenStarwoodPreviews.box(2, 10, 2, 14, 10.01, 14, mesh));
        boxes.add(GenStarwoodPreviews.box(2, 10, 2, 14, 10.01 + 3.99 * (CLICKS - done) / CLICKS, 14, gravel));
        return GenStarwoodPreviews.render(new GenStarwoodPreviews.Piece(boxes, 7, scale), 190, 180);
    }

    static void crosshair(Graphics2D g, int x, int y) {
        g.setColor(WHITE);
        g.fillRect(x - 12, y - 1, 25, 3);
        g.fillRect(x - 1, y - 12, 3, 25);
    }

    /** Eight notches, one lit for each click made. */
    static void bar(Graphics2D g, int x, int y, int done) {
        g.setColor(EDGE);
        g.fillRect(x, y, 96, 14);
        for (int i = 0; i < CLICKS; i++) {
            g.setColor(i < done ? TEAL : HOLLOW);
            g.fillRect(x + 3 + i * 11 + (i > 0 ? 1 : 0), y + 3, 10, 8);
        }
    }
}
