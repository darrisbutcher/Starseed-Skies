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
 * Sketches for sieving six materials instead of two, drawn into docs/previews/sieving: what each would hold, and the two maps of
 * stars. Nothing here is part of the mod yet.
 * Run: java tools/GenWiderSievingPreviews.java &lt;minecraft-client.jar&gt; &lt;nexium.jar&gt;
 */
public class GenWiderSievingPreviews {
    /** Found in the same material today, in another one today, or not by sieving at all. */
    static final int SAME = 0, MOVED = 1, NEW = 2;
    static final Color GOLD = new Color(0xFFD36B);

    /** A thing a material holds: how often in a hundred with a string mesh, how many its star asks for and how its star stands. */
    record Find(String name, String icon, int chance, int count, int from, int state) {}

    record Material(String name, String block, String source, boolean newWay, int hub, List<Find> finds) {}

    static Find find(String name, String icon, int chance, int count, int from, int state) {
        return new Find(name, icon, chance, count, from, state);
    }

    static final List<Material> MATERIALS = List.of(
            new Material("Gravel", "gravel", "Hammer cobblestone", false, 2, List.of(
                    find("Flint", "mc:item/flint", 25, 32, SAME, 2), find("Coal", "mc:item/coal", 12, 32, SAME, 2),
                    find("Iron nugget", "mc:item/iron_nugget", 20, 32, SAME, 2),
                    find("Copper nugget", "mc:item/copper_nugget", 20, 32, SAME, 1),
                    find("Gold nugget", "mc:item/gold_nugget", 5, 8, SAME, 1), find("Redstone", "mc:item/redstone", 8, 16, SAME, 1),
                    find("Lapis lazuli", "mc:item/lapis_lazuli", 5, 8, SAME, 1),
                    find("Amethyst shard", "mc:item/amethyst_shard", 2, 4, SAME, 1))),
            new Material("Sand", "sand", "Hammer gravel", false, 2, List.of(
                    find("Sugar cane", "mc:item/sugar_cane", 8, 16, MOVED, 2), find("Cactus", "cube:mc:block/cactus_top,mc:block/cactus_side",
                            5, 8, MOVED, 2), find("Kelp", "mc:item/kelp", 5, 8, MOVED, 1),
                    find("Bamboo", "mc:item/bamboo", 3, 4, MOVED, 1), find("Sea pickle", "mc:item/sea_pickle", 3, 4, NEW, 1),
                    find("Cocoa beans", "mc:item/cocoa_beans", 3, 4, NEW, 1))),
            new Material("Dirt", "dirt", "Coarse dirt, hoed", false, 2, List.of(
                    find("Pebble", "ss:item/pebble", 50, 64, SAME, 2), find("Wheat seeds", "mc:item/wheat_seeds", 20, 16, SAME, 2),
                    find("Beetroot seeds", "mc:item/beetroot_seeds", 8, 8, SAME, 1),
                    find("Pumpkin seeds", "mc:item/pumpkin_seeds", 5, 4, SAME, 1),
                    find("Melon seeds", "mc:item/melon_seeds", 5, 4, SAME, 1), find("Stardust", "ss:item/stardust", 5, 8, SAME, 2),
                    find("Sweet berries", "mc:item/sweet_berries", 3, 4, NEW, 1),
                    find("Moss", "cube:mc:block/moss_block", 2, 4, SAME, 1))),
            new Material("Clay", "clay", "Hammer sand", true, 2, List.of(
                    sapling("Oak", 2), sapling("Spruce", 2), sapling("Birch", 1), sapling("Jungle", 1), sapling("Acacia", 1),
                    sapling("Dark oak", 1), sapling("Cherry", 1),
                    find("Mangrove propagule", "mc:item/mangrove_propagule", 5, 4, NEW, 1))),
            new Material("Soul sand", "soul_sand", "Found in the Nether", false, 2, List.of(
                    find("Nether quartz", "mc:item/quartz", 20, 32, NEW, 2),
                    find("Glowstone dust", "mc:item/glowstone_dust", 12, 16, NEW, 2),
                    find("Bone", "mc:item/bone", 12, 16, NEW, 1), find("Nether wart", "mc:item/nether_wart", 8, 16, NEW, 1),
                    find("Crimson fungus", "mc:block/crimson_fungus", 3, 4, NEW, 1),
                    find("Warped fungus", "mc:block/warped_fungus", 3, 4, NEW, 1))),
            new Material("Soul soil", "soul_soil", "Hammer soul sand", true, 1, List.of(
                    find("Gunpowder", "mc:item/gunpowder", 10, 16, NEW, 0),
                    find("Blaze powder", "mc:item/blaze_powder", 5, 8, NEW, 0),
                    find("Weeping vines", "mc:block/weeping_vines_plant", 3, 4, NEW, 0),
                    find("Twisting vines", "mc:block/twisting_vines_plant", 3, 4, NEW, 0),
                    find("Ghast tear", "mc:item/ghast_tear", 2, 4, NEW, 0),
                    find("Crimson nylium", "cube:mc:block/crimson_nylium,mc:block/crimson_nylium_side", 2, 4, NEW, 0),
                    find("Warped nylium", "cube:mc:block/warped_nylium,mc:block/warped_nylium_side", 2, 4, NEW, 0))));

    static Find sapling(String wood, int state) {
        return find(wood + " sapling", "mc:block/" + wood.toLowerCase().replace(' ', '_') + "_sapling", 5, 4, NEW, state);
    }

    public static void main(String[] args) throws IOException {
        GenVoidPreviews.minecraft = new ZipFile(args[0]);
        GenVoidPreviews.nexium = new ZipFile(args[1]);
        GenPreviews.minecraft = GenEmberPreviews.minecraft = GenVoidPreviews.minecraft;
        GenPreviews.nexium = GenEmberPreviews.nexium = GenVoidPreviews.nexium;
        GenPreviews.font = GenPreviews.read(GenVoidPreviews.minecraft, "assets/minecraft/textures/font/ascii.png");
        sheet();
        first();
        deep();
    }

    // ---------------------------------------------------------------- what each material holds

    /** A column a material: the sieve holding it, where it comes from, and its finds with how often a string mesh turns them up. */
    static void sheet() throws IOException {
        int column = 132, top = 104, row = 20;
        BufferedImage sheet = new BufferedImage(column * MATERIALS.size() + 8, top + row * 8 + 26, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = sheet.createGraphics();
        g.setColor(new Color(0x2B2640));
        g.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
        for (int i = 0; i < MATERIALS.size(); i++) {
            Material material = MATERIALS.get(i);
            int x = 4 + i * column, middle = x + column / 2;
            g.drawImage(sieveWith(material.block()), middle - 32, 2, 64, 64, null);
            centred(g, material.name(), middle, 70, GenPreviews.PEACH);
            centred(g, material.source(), middle, 82, material.newWay() ? GOLD : GenPreviews.GREY);
            g.setColor(new Color(0x4A4368));
            g.fillRect(x + 4, top - 8, column - 8, 1);
            for (int f = 0; f < material.finds().size(); f++) {
                Find find = material.finds().get(f);
                int y = top + f * row;
                g.drawImage(GenPreviews.icon(find.icon()), x + 4, y, 16, 16, null);
                Color colour = find.from() == NEW ? GOLD : find.from() == MOVED ? GenPreviews.TEAL : GenPreviews.WHITE;
                GenPreviews.draw(g, find.name(), x + 23, y, colour);
                GenPreviews.draw(g, find.chance() + " in 100", x + 23, y + 9, GenPreviews.GREY);
            }
        }
        int y = sheet.getHeight() - 14;
        GenPreviews.draw(g, "White: as today", 8, y, GenPreviews.WHITE);
        GenPreviews.draw(g, "Teal: moves here", 130, y, GenPreviews.TEAL);
        GenPreviews.draw(g, "Gold: new to the sieve", 256, y, GOLD);
        g.dispose();
        BufferedImage twice = new BufferedImage(sheet.getWidth() * 2, sheet.getHeight() * 2, BufferedImage.TYPE_INT_ARGB);
        Graphics2D big = twice.createGraphics();
        big.drawImage(sheet, 0, 0, twice.getWidth(), twice.getHeight(), null);
        big.dispose();
        ImageIO.write(twice, "png", new File(GenSievingPreviews.OUT, "sieving-finds.png"));
    }

    static void centred(Graphics2D g, String words, int middle, int y, Color colour) {
        GenPreviews.draw(g, words, middle - GenPreviews.textWidth(words) / 2, y, colour);
    }

    /** The sieve with a mesh on and a block of this on it: the frame and the load are drawn as one, so the rails hide what they should. */
    static BufferedImage sieveWith(String block) throws IOException {
        BufferedImage top = GenTreePreviews.texture("block/sieve_frame_top"), side = GenTreePreviews.texture("block/sieve_frame_side");
        BufferedImage load = GenPreviews.icon("mc:block/" + block);
        double[][] frame = {{0, 0, 0, 2, 10, 2}, {14, 0, 0, 16, 10, 2}, {0, 0, 14, 2, 10, 16}, {14, 0, 14, 16, 10, 16},
                {0, 10, 0, 16, 12, 2}, {0, 10, 14, 16, 12, 16}, {0, 10, 2, 2, 12, 14}, {14, 10, 2, 16, 12, 14}};
        BufferedImage wood = GenPreviews.block(top, side, side, frame);
        BufferedImage heap = GenPreviews.block(load, load, load, new double[][] {{2, 10, 2, 14, 14, 14}});
        // The load stands above the rails; only the two rails nearest the eye are in front of any of it
        BufferedImage near = GenPreviews.block(top, side, side, new double[][] {{0, 10, 14, 16, 12, 16}, {14, 10, 2, 16, 12, 14}});
        BufferedImage out = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(wood, 0, 0, null);
        g.drawImage(heap, 0, 0, null);
        g.drawImage(near, 0, 0, null);
        g.dispose();
        return out;
    }

    // ---------------------------------------------------------------- the maps

    static final int[] MIDDLES = {222, 388, 554};
    static final int RADIUS = 60;

    static void first() throws IOException {
        GenSievingPreviews.Screen s = new GenSievingPreviews.Screen();
        s.deep = true;
        s.deepCount = "6/24";
        for (int i = 0; i < 3; i++) wheel(s, MIDDLES[i], 124, MATERIALS.get(i));
        String[] tools = {"ss:item/wooden_hammer", "ss:item/stone_hammer", "sieve", "ss:item/string_mesh", "ss:item/flint_mesh",
                "ss:item/iron_mesh", "ss:item/diamond_mesh"};
        int[] states = {2, 2, 2, 2, 1, 0, 0, 1};
        for (int i = 1; i < 8; i++) s.line(171 + (i - 1) * 62, 227, 171 + i * 62, 227, states[i]);
        for (int i = 0; i < 8; i++) {
            BufferedImage icon = i == 7 ? GenSievingPreviews.autoSieve() : GenPreviews.icon(tools[i]);
            s.star(icon, 171 + i * 62, 227, states[i], false, 0);
        }
        hover(s, MIDDLES[1], 124, MATERIALS.get(1), 4, 1);
        s.save("star-chart-sieving-wider.png");
    }

    static void deep() throws IOException {
        GenSievingPreviews.Screen s = new GenSievingPreviews.Screen();
        s.title = "Deep Sieving";
        s.deep = true;
        for (int i = 0; i < 3; i++) wheel(s, MIDDLES[i], 148, MATERIALS.get(3 + i));
        hover(s, MIDDLES[2], 148, MATERIALS.get(5), 5, 0); // crimson nylium, on a wheel not yet shown its soul soil
        s.deepCount = s.lit + "/" + s.total;
        s.save("star-chart-deep-sieving.png");
    }

    static int[] place(int cx, int cy, Material material, int index) {
        double angle = Math.toRadians(-90 + index * 360.0 / material.finds().size());
        return new int[] {cx + (int) Math.round(RADIUS * Math.cos(angle)), cy + (int) Math.round(RADIUS * Math.sin(angle))};
    }

    static void wheel(GenSievingPreviews.Screen s, int cx, int cy, Material material) throws IOException {
        List<int[]> at = new ArrayList<>();
        for (int i = 0; i < material.finds().size(); i++) {
            at.add(place(cx, cy, material, i));
            s.line(cx, cy, at.get(i)[0], at.get(i)[1], material.finds().get(i).state());
        }
        for (int i = 0; i < material.finds().size(); i++) {
            Find find = material.finds().get(i);
            s.star(GenPreviews.icon(find.icon()), at.get(i)[0], at.get(i)[1], find.state(), false, find.count());
        }
        s.star(GenPreviews.icon("cube:mc:block/" + material.block()), cx, cy, material.hub(), true, 0);
        s.text(material.name(), cx - 76, cy - 82, GenPreviews.TEAL);
    }

    /** The panel as it would be with the pointer on one of a wheel's finds. */
    static void hover(GenSievingPreviews.Screen s, int cx, int cy, Material material, int index, int held) throws IOException {
        Find find = material.finds().get(index);
        int[] at = place(cx, cy, material, index);
        s.brackets(at[0], at[1]);
        String how = find.chance() >= 15 ? "Often" : find.chance() > 3 ? "Sometimes" : "Rarely";
        s.panel(find.name(), how + " in " + material.name().toLowerCase() + ": " + find.chance() + " in 100 with string, "
                + find.chance() * 2 + " in 100 with diamond.", GenPreviews.icon(find.icon()));
        s.progress("You have " + held + " of " + find.count(), held, find.count());
        s.text("Reward", 190, 338, GenPreviews.GREY);
        s.item(GenPreviews.icon("cube:mc:block/" + material.block()), 232, 334);
        s.text("x32", 251, 338, GenPreviews.WHITE);
        s.item(GenPreviews.icon("ss:item/stardust"), 274, 334);
        s.text("x2", 293, 338, GenPreviews.WHITE);
        String hint = "Right-click a star to pin it";
        s.text(hint, 626 - GenPreviews.textWidth(hint), 338, GenPreviews.GREY);
    }
}
