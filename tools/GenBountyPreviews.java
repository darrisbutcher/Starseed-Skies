import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

/**
 * A sketch of the bounty board, drawn into docs/previews/bounty: a page of the star chart with six jobs, at GUI scale 2 and as it
 * would look with chapter III reached. Nothing here is part of the mod yet, and there is no art of our own.
 * Run: java tools/GenBountyPreviews.java &lt;minecraft-client.jar&gt; &lt;nexium.jar&gt;
 */
public class GenBountyPreviews {
    static final File OUT = new File("docs/previews/bounty");
    static final Color SLOT = new Color(36, 28, 74, 215), EDGE = new Color(0x6E60A8);
    static final int WIDE = 160, TALL = 104;

    /** What a job asks for, how much of it the sketched player holds and what it pays. */
    record Job(String name, String icon, int count, int have, int pay) {}

    static final List<Job> JOBS = List.of(
            new Job("Cobblestone", "cube:mc:block/cobblestone", 128, 128, 4),
            new Job("Starwood Log", "cube:ss:block/star_log_top,ss:block/star_log", 32, 12, 6),
            new Job("Iron Ingot", "mc:item/iron_ingot", 32, 32, 12),
            new Job("Sugar Cane", "mc:item/sugar_cane", 32, 5, 8),
            new Job("Redstone Dust", "mc:item/redstone", 64, 20, 16),
            new Job("Glass", "cube:mc:block/glass", 64, 0, 12));

    public static void main(String[] args) throws IOException {
        GenVoidPreviews.minecraft = new ZipFile(args[0]);
        GenVoidPreviews.nexium = new ZipFile(args[1]);
        GenPreviews.minecraft = GenEmberPreviews.minecraft = GenVoidPreviews.minecraft;
        GenPreviews.nexium = GenEmberPreviews.nexium = GenVoidPreviews.nexium;
        GenPreviews.font = GenPreviews.read(GenVoidPreviews.minecraft, "assets/minecraft/textures/font/ascii.png");
        OUT.mkdirs();
        Board board = new Board();
        for (int i = 0; i < JOBS.size(); i++) board.card(JOBS.get(i), 142 + i % 3 * (WIDE + 6), 44 + i / 3 * (TALL + 6), i == 0);
        board.hover(JOBS.get(0));
        board.save("star-chart-bounties.png");
    }

    static class Board extends GenSievingPreviews.Screen {
        final BufferedImage dust;

        Board() throws IOException {
            super();
            dust = GenPreviews.icon("ss:item/stardust");
        }

        void card(Job job, int x, int y, boolean hovered) throws IOException {
            boolean ready = job.have() >= job.count();
            big.setColor(hovered ? GenPreviews.WHITE : ready ? GenPreviews.TEAL : EDGE);
            big.fillRect(x * 2, y * 2, WIDE * 2, TALL * 2);
            big.setColor(new Color(0x19, 0x12, 0x36));
            big.fillRect(x * 2 + 2, y * 2 + 2, WIDE * 2 - 4, TALL * 2 - 4);
            big.setColor(SLOT);
            big.fillRect(x * 2 + 12, y * 2 + 12, 72, 72);
            big.drawImage(GenPreviews.icon(job.icon()), x * 2 + 16, y * 2 + 16, 64, 64, null);
            text(job.name(), x + 48, y + 13, GenPreviews.WHITE);
            text("x" + job.count(), x + 48, y + 26, GenPreviews.GREY);
            int held = Math.min(job.have(), job.count());
            text("You have " + held + " of " + job.count(), x + 8, y + 49, GenPreviews.WHITE);
            g.setColor(new Color(0x2A2350));
            g.fillRect(x + 8, y + 61, WIDE - 16, 5);
            g.setColor(GenPreviews.TEAL);
            g.fillRect(x + 8, y + 61, (WIDE - 16) * held / job.count(), 5);
            item(dust, x + 6, y + 70);
            text("x" + job.pay(), x + 26, y + 74, GenPreviews.WHITE);
            text("Swap", x + WIDE - 8 - GenPreviews.textWidth("Swap"), y + 74, GenPreviews.GREY);
            String status = ready ? "Click to hand these in" : "Still gathering";
            text(status, x + 8, y + 90, ready ? GenPreviews.TEAL : GenPreviews.GREY);
        }

        /** The panel along the bottom, about the job under the pointer. */
        void hover(Job job) throws IOException {
            panel(job.name() + " x" + job.count(), "Hand these in and they are used up. A new job takes this one's place.",
                    GenPreviews.icon(job.icon()));
            text("Reward", 190, 316, GenPreviews.GREY);
            item(dust, 232, 312);
            text("x" + job.pay(), 252, 316, GenPreviews.WHITE);
            text("Swap changes a job you do not want, for 2 stardust", 190, 338, GenPreviews.GREY);
            String status = "Click to hand these in";
            text(status, 626 - GenPreviews.textWidth(status), 316, GenPreviews.TEAL);
        }

        @Override
        void save(String name) throws IOException {
            GenPreviews.panel(g, 4, 4, 132, 352);
            text("STAR CHART", 14, 12, GenPreviews.PEACH);
            String[][] list = {{"Story", null}, {"I. Driftwood", "27/27"}, {"II. Ember", "25/25"}, {"III. Current", "14/27"},
                    {"IV. Void", "0/29"}, {"V. Supernova", ""}, {"Growth", null}, {"Star Trees", "9/29"}, {"Production", null},
                    {"Sieving", "21/37"}, {"Deep Sieving", "3/26"}, {"Storage & Power", null}, {"Nexium", "33/152"},
                    {"Challenges", null}, {"Trophies", "2/15"}, {"Trade", null}, {"Shop", ""}, {"Bounties", ""}};
            int y = 30;
            for (String[] line : list) {
                if (line[1] == null) {
                    y += 4;
                    text(line[0], 12, y, GenPreviews.TEAL);
                } else {
                    if (line[0].equals("Bounties")) {
                        g.setColor(new Color(47, 214, 207, 60));
                        g.fillRect(9, y - 3, 122, 14);
                    }
                    boolean locked = line[0].equals("IV. Void") || line[0].equals("V. Supernova");
                    text(line[0], 18, y, locked ? GenPreviews.GREY : GenPreviews.WHITE);
                    if (!line[1].isEmpty()) text(line[1], 128 - GenPreviews.textWidth(line[1]), y, GenPreviews.GREY);
                }
                y += 16;
            }
            text("Bounties", 150, 12, GenPreviews.WHITE);
            text("You have 40 stardust", 150, 24, GenPreviews.GREY);
            String filled = "12 bounties filled";
            text(filled, 626 - GenPreviews.textWidth(filled), 17, GenPreviews.GREY);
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
