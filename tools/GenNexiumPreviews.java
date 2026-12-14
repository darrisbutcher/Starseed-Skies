import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipFile;

/**
 * Sketches of the Nexium maps, drawn into docs/previews/nexium: Storage, Power, Farms and Gear, as tabs behind the chart's one
 * Nexium entry, at GUI scale 2 and as they would look part way through chapter III. No art of our own.
 * Run: java tools/GenNexiumPreviews.java &lt;minecraft-client.jar&gt; &lt;nexium.jar&gt;
 */
public class GenNexiumPreviews {
    static final String[] TABS = {"Storage", "Power", "Farms", "Gear"};
    /** The chapter the sketched player has reached, and the columns a row has beside its name. */
    static final int REACHED = 3, COLUMNS = 10, STEP = 40;

    /**
     * Stars that open with one chapter: a ladder, each after the one before it, or a handful in any order. Each entry is what it shows
     * and the stardust it pays. "b." marks one of Nexium's blocks.
     */
    record Group(int chapter, boolean ladder, String entries) {}

    record Row(String name, Group... groups) {}

    /** The star under the pointer: its words and what it pays. */
    record Hover(String star, String title, String words) {}

    record Sheet(String tab, String file, List<Row> rows, Set<String> lit, Hover hover) {}

    /** A star placed on the screen: where, whether lit, open or locked, and the one before it in its ladder. */
    record Star(String id, String entry, int x, int y, int state, int pay, Star before, boolean big) {}

    static Group ladder(int chapter, String entries) {
        return new Group(chapter, true, entries);
    }

    static Group loose(int chapter, String entries) {
        return new Group(chapter, false, entries);
    }

    static final List<Sheet> SHEETS = List.of(
            new Sheet("Storage", "storage", List.of(
                    new Row("Drawers", ladder(1, "drawer*2 compacting*4 b.drawer_controller*8"),
                            loose(2, "padlock*2 lock_upgrade*2 b.trash_can*2"), loose(4, "b.controller_slave*8")),
                    new Row("Upgrades", ladder(2, "iron_capacity_upgrade*2 gold_capacity_upgrade*4 diamond_capacity_upgrade*8 "
                            + "emerald_capacity_upgrade*8 netherite_capacity_upgrade*8 nexium_capacity_upgrade*16"),
                            loose(4, "void_upgrade*8")),
                    new Row("Barrels", ladder(2, "b.iron_barrel*2 b.gold_barrel*4 b.diamond_barrel*8 b.emerald_barrel*8 "
                            + "b.netherite_barrel*8 b.nexium_barrel*16")),
                    new Row("Network", ladder(1, "b.storage_connector*2 b.crafting_terminal*4 b.disk_drive*4 16k_storage_disk*4 "
                            + "64k_storage_disk*4 256k_storage_disk*8 1m_storage_disk*8 nexium_storage_disk*16"),
                            loose(3, "b.filtered_connector*4")),
                    new Row("Crafting", ladder(3, "blank_pattern*4 b.pattern_encoder*4 b.autocrafter*4 b.autocraft_monitor*4"),
                            loose(4, "crafting_storage_tablet*8 b.dimensional_input*8 b.dimensional_output*8")),
                    new Row("Tanks", ladder(2, "b.iron_fluid_tank*2 b.gold_fluid_tank*4 b.diamond_fluid_tank*8 b.nexium_fluid_tank*16"),
                            loose(3, "b.fluid_drawer*4 b.fluid_intake*4"))),
                    Set.of("drawer", "compacting", "padlock", "iron_capacity_upgrade", "iron_barrel", "gold_barrel", "storage_connector",
                            "crafting_terminal", "iron_fluid_tank", "blank_pattern"),
                    new Hover("disk_drive", "Disk Drive", "The network keeps its items on disks, and a drive holds them.")),
            new Sheet("Power", "power", List.of(
                    new Row("Machines", ladder(2, "b.combustion_generator*2 b.nexium_combustion_generator*16"),
                            loose(3, "b.nexus_furnace*4 b.power_meter*4 b.freezer_front_base*4 water*8 lava*8")),
                    new Row("Thermal", ladder(4, "b.thermal_generator*8 b.advanced_thermal_generator*8 b.nexium_thermal_generator*16")),
                    new Row("Sun and core", ladder(4, "b.solar_panel*8 b.nexium_solar_panel*16"),
                            ladder(5, "redstone_fuel_rod*16 b.redstone_reactor*16")),
                    new Row("Batteries", ladder(3, "battery.iron*4 battery.gold*4 battery.diamond*8 battery.nexium*16"),
                            loose(3, "b.charging_station*4")),
                    new Row("Cells", ladder(3, "iron_cell*4 gold_cell*4 diamond_cell*8 nexium_cell*16")),
                    new Row("Conduits", ladder(3, "conduit*4 advanced_conduit*8 nexium_conduit*16"),
                            loose(3, "conduit_wrench*4 conduit_speed_upgrade*4 transfer_speed_upgrade*8 basic_filter*4 advanced_filter*4"))),
                    Set.of("combustion_generator", "nexus_furnace", "conduit", "conduit_wrench", "battery.iron", "iron_cell"),
                    new Hover("battery.gold", "Gold Battery", "Holds more than the iron one, which goes into making it.")),
            new Sheet("Farms", "farms", List.of(
                    new Row("Fields", loose(3, "b.sugar_cane_farm*4 b.crop_farm*4 b.bamboo_farm*4 b.gourd_farm*4 b.moss_farm*4 "
                            + "b.tree_farm*4")),
                    new Row("Pens and water", loose(3, "b.livestock_farm*4 b.bee_farm*4 b.froglight_farm*4 b.ocean_farm*4 "
                            + "b.villager_breeder*4")),
                    new Row("Monsters", loose(3, "captured_mob*2 b.monster_farm*4 b.iron_farm*4 b.slime_farm*4 b.witch_farm*4 b.xp_farm*4 "
                            + "b.hostile_mob_switch*4")),
                    new Row("Nether and End", loose(4, "b.nether_wart_farm*8 b.nether_mob_farm*8 b.piglin_barter*8 "
                            + "b.zombified_piglin_farm*8 b.wither_skeleton_farm*8 b.shulker_farm*8")),
                    new Row("Works", loose(3, "b.generator_farm*4 b.custom_farm*8"), loose(4, "b.gem_farm*8"))),
                    Set.of("farm_assembler", "sugar_cane_farm", "crop_farm", "tree_farm", "generator_farm", "captured_mob"),
                    new Hover("iron_farm", "Iron Farm", "Iron that nobody has to sieve for. The Farm Assembler builds it.")),
            new Sheet("Gear", "gear", List.of(
                    new Row("Multitools", ladder(1, "stone_aiot*2 copper_aiot*2 iron_aiot*4 golden_aiot*4 diamond_aiot*8 netherite_aiot*8 "
                            + "nexium_aiot*16")),
                    new Row("Build and fly", ladder(2, "iron_builder*4 diamond_builder*8 netherite_builder*8 nexium_builder*16"),
                            ladder(3, "iron_jetpack*4 jetpack*8 nexium_jetpack*16"), loose(4, "elixir*8")),
                    new Row("Backpack", loose(2, "backpack*2"), loose(2, "auto_torch_module*4 restocking_module*8 feeding_module*4 "
                            + "crafting_module*2 compacting_module*4 sort_module*4 magnet_module*4 void_module*8 stacking_module*16")),
                    new Row("Nexium armour", loose(5, "nexium_ingot*16 b.nexium_block*16 nexium_helmet*16 nexium_chestplate*16 "
                            + "nexium_leggings*16 nexium_boots*16 nexium_shield*16 nexium_shears*16")),
                    new Row("Nexium arms", loose(5, "nexium_sword*16 nexium_spear*16 nexium_mace*16 nexium_trident*16 nexium_bow*16 "
                            + "nexium_crossbow*16 nexium_dog_armor*16 nexium_horse_armor*16 nexium_nautilus_armor*16")),
                    new Row("Gadgets", loose(1, "magnet*2"), loose(3, "b.enchanted_grindstone*4 b.elevator*4 nexus_link_module*8"),
                            loose(4, "b.reinforced_glass*4 b.dimensional_anchor*8 temppad*16"),
                            ladder(3, "b.large_sponge*4 b.huge_sponge*8 b.giant_sponge*8"))),
                    Set.of("stone_aiot", "copper_aiot", "iron_aiot", "magnet", "backpack", "auto_torch_module"),
                    new Hover("golden_aiot", "Golden AIOT", "Pickaxe, axe, shovel, hoe and sword in one, in gold.")));

    public static void main(String[] args) throws IOException {
        GenVoidPreviews.minecraft = new ZipFile(args[0]);
        GenVoidPreviews.nexium = new ZipFile(args[1]);
        GenPreviews.minecraft = GenEmberPreviews.minecraft = GenVoidPreviews.minecraft;
        GenPreviews.nexium = GenEmberPreviews.nexium = GenVoidPreviews.nexium;
        GenPreviews.font = GenPreviews.read(GenVoidPreviews.minecraft, "assets/minecraft/textures/font/ascii.png");
        GenHiResPreviews.font = GenPreviews.font;
        GenSievingPreviews.OUT.mkdirs();
        new java.io.File("docs/previews/nexium").mkdirs();

        // The one list entry counts all four
        int lit = 0, total = 0;
        for (Sheet sheet : SHEETS) {
            List<Star> stars = place(sheet);
            total += stars.size();
            lit += (int) stars.stream().filter(star -> star.state() == 2).count();
        }
        int dust = 0;
        for (Sheet sheet : SHEETS) {
            List<Star> stars = place(sheet);
            int pays = stars.stream().mapToInt(Star::pay).sum();
            dust += pays;
            System.out.println(sheet.tab() + ": " + stars.size() + " stars, " + pays + " stardust");
            draw(sheet, stars, lit + "/" + total);
        }
        System.out.println("All: " + total + " stars, " + dust + " stardust");
    }

    static String id(String entry) {
        return entry.startsWith("b.") ? entry.substring(2) : entry;
    }

    /** Where every star of a map goes: a row a line, its groups left to right with what room there is between them. */
    static List<Star> place(Sheet sheet) {
        List<Star> stars = new ArrayList<>();
        boolean farms = sheet.tab().equals("Farms");
        int first = farms ? 292 : 240;
        Star assembler = null;
        if (farms) {
            assembler = new Star("farm_assembler", "b.farm_assembler", 162, 128, 2, 4, null, true);
            stars.add(assembler);
        }
        for (int r = 0; r < sheet.rows().size(); r++) {
            Row row = sheet.rows().get(r);
            int size = Arrays.stream(row.groups()).mapToInt(group -> group.entries().split(" ").length).sum();
            if (size > COLUMNS) throw new IllegalStateException(sheet.tab() + " " + row.name() + " has " + size + " stars");
            double gap = row.groups().length < 2 ? 0 : Math.min(1.0, (double) (COLUMNS - size) / (row.groups().length - 1));
            double column = 0;
            Star hub = null; // what a row's loose stars wait for: the backpack for its modules, the ingot for what it makes
            for (Group group : row.groups()) {
                Star before = null;
                for (String word : group.entries().split(" ")) {
                    String[] parts = word.split("\\*");
                    String id = id(parts[0]);
                    boolean big = id.equals("backpack") || id.equals("nexium_ingot");
                    boolean reached = group.chapter() <= REACHED
                            && (group.ladder() ? before == null || before.state() == 2 : hub == null || hub.state() == 2);
                    int state = sheet.lit().contains(id) ? 2 : reached ? 1 : 0;
                    Star star = new Star(id, parts[0], first + (int) Math.round(column * STEP), 56 + 36 * r, state,
                            Integer.parseInt(parts[1]), group.ladder() ? before : null, big);
                    stars.add(star);
                    if (big) hub = star;
                    before = star;
                    column++;
                }
                column += gap;
            }
        }
        return stars;
    }

    static void draw(Sheet sheet, List<Star> stars, String count) throws IOException {
        GenSievingPreviews.Screen s = new GenSievingPreviews.Screen();
        s.title = "Nexium";
        s.rows = new String[][] {{"Story", null, null}, {"I. Driftwood", "27/27", "on"}, {"II. Ember", "25/25", "on"},
                {"III. Current", "14/27", "on"}, {"IV. Void", "0/29", null}, {"V. Supernova", "", null}, {"Growth", null, null},
                {"Star Trees", "9/29", "on"}, {"Production", null, null}, {"Sieving", "21/33", "on"}, {"Deep Sieving", "3/24", "on"},
                {"Storage & Power", null, null}, {"Nexium", count, "on"}, {"Challenges", null, null}, {"Trophies", "2/15", "on"}};
        for (Star star : stars) {
            Star before = star.before();
            if (before == null) continue;
            s.line(before.x(), before.y(), star.x(), star.y(), star.state() == 2 ? 2 : before.state() == 2 && star.state() == 1 ? 1 : 0);
        }
        Star hovered = null;
        for (Star star : stars) {
            s.star(icon(star.entry()), star.x(), star.y(), star.state(), star.big(), 0);
            if (star.id().equals(sheet.hover().star())) hovered = star;
        }
        if (hovered == null) throw new IllegalStateException("nothing called " + sheet.hover().star());
        for (int r = 0; r < sheet.rows().size(); r++) {
            s.text(sheet.rows().get(r).name(), sheet.tab().equals("Farms") ? 190 : 143, 52 + 36 * r, GenPreviews.TEAL);
        }
        tabs(s, sheet.tab());
        s.brackets(hovered.x(), hovered.y());

        s.panel(sheet.hover().title(), sheet.hover().words(), icon(hovered.entry()));
        s.text("Needs", 190, 316, GenPreviews.GREY);
        s.item(icon(hovered.entry()), 222, 312);
        s.text("x1", 242, 316, GenPreviews.WHITE);
        s.text("You keep it", 280, 316, GenPreviews.TEAL);
        s.text("Reward", 190, 338, GenPreviews.GREY);
        s.item(GenTreePreviews.texture("item/stardust"), 232, 334);
        s.text("x" + hovered.pay(), 252, 338, GenPreviews.WHITE);
        s.text("You have 0 of 1", 500, 338, GenPreviews.GREY);
        s.save("../nexium/star-chart-nexium-" + sheet.file() + ".png");
    }

    /** The four maps behind the list's one entry, along the top. */
    static void tabs(GenSievingPreviews.Screen s, String open) {
        int x = 236;
        for (String tab : TABS) {
            int wide = GenPreviews.textWidth(tab);
            if (tab.equals(open)) {
                s.g.setColor(new Color(47, 214, 207, 60));
                s.g.fillRect(x - 6, 13, wide + 12, 15);
                s.g.setColor(GenPreviews.TEAL);
                s.g.fillRect(x - 6, 28, wide + 12, 1);
            }
            s.text(tab, x, 17, tab.equals(open) ? GenPreviews.WHITE : GenPreviews.GREY);
            x += wide + 20;
        }
    }

    // ---------------------------------------------------------------- the icons

    static BufferedImage icon(String entry) throws IOException {
        if (entry.startsWith("b.")) return GenEmberPreviews.nexiumBlock(entry.substring(2));
        if (entry.equals("drawer")) return drawer();
        if (entry.equals("compacting")) return GenEmberPreviews.compactingDrawer();
        if (entry.startsWith("battery.")) {
            BufferedImage top = GenPreviews.icon("nx:block/battery_top");
            BufferedImage side = GenPreviews.icon("nx:block/" + entry.substring(8) + "_battery_side_3");
            return GenPreviews.block(top, side, side, new double[][] {{0, 0, 0, 16, 16, 16}});
        }
        if (entry.equals("water") || entry.equals("lava")) { // the springs are sources of these
            BufferedImage still = GenPreviews.icon("mc:block/" + entry + "_still");
            if (entry.equals("water")) still = tint(still, 0x3F76E4);
            return GenPreviews.block(still, still, still, new double[][] {{0, 0, 0, 16, 16, 16}});
        }
        if (entry.equals("elixir")) {
            BufferedImage out = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = out.createGraphics();
            g.drawImage(tint(GenPreviews.icon("mc:item/potion_overlay"), 0x707078), 0, 0, null);
            g.drawImage(GenPreviews.icon("mc:item/potion"), 0, 0, null);
            g.dispose();
            return out;
        }
        return GenPreviews.icon("nx:item/" + entry);
    }

    static BufferedImage drawer() throws IOException {
        BufferedImage planks = GenPreviews.icon("mc:block/oak_planks");
        BufferedImage face = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = face.createGraphics();
        g.drawImage(planks, 0, 0, null);
        g.setColor(new Color(0x3A2814));
        g.fillRect(2, 2, 12, 12);
        g.setColor(new Color(0xC9A468));
        g.fillRect(6, 11, 4, 1);
        g.dispose();
        return GenPreviews.block(planks, face, face, new double[][] {{0, 0, 0, 16, 16, 16}});
    }

    static BufferedImage tint(BufferedImage in, int colour) {
        BufferedImage out = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < in.getHeight(); y++) {
            for (int x = 0; x < in.getWidth(); x++) {
                int argb = in.getRGB(x, y);
                int red = ((argb >> 16) & 255) * ((colour >> 16) & 255) / 255;
                int green = ((argb >> 8) & 255) * ((colour >> 8) & 255) / 255;
                int blue = (argb & 255) * (colour & 255) / 255;
                out.setRGB(x, y, (argb & 0xFF000000) | red << 16 | green << 8 | blue);
            }
        }
        return out;
    }
}
