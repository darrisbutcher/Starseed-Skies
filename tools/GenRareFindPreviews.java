import java.awt.BasicStroke;
import java.awt.Color;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipFile;

/**
 * Sketches of the two Sieving maps with the rare finds that let every Nexium star be lit, ringed in gold, drawn into
 * docs/previews/sieving. Nothing here is part of the mod yet.
 * Run: java tools/GenRareFindPreviews.java &lt;minecraft-client.jar&gt; &lt;nexium.jar&gt;
 */
public class GenRareFindPreviews {
    static final Color GOLD = new Color(0xFFD36B);

    /** A new find: the material it is in, its name, its picture, how often in a hundred with string and how many its star asks. */
    record Rare(int material, String name, String icon, int chance, int count) {}

    static final List<Rare> RARE = List.of(
            new Rare(0, "Deepslate", "cube:mc:block/deepslate_top,mc:block/deepslate", 10, 16),
            new Rare(0, "Heavy core", "cube:mc:block/heavy_core,mc:block/heavy_core", 1, 1),
            new Rare(1, "Sponge", "cube:mc:block/sponge,mc:block/sponge", 3, 4),
            new Rare(1, "Diamond nautilus armour", "mc:item/diamond_nautilus_armor", 1, 1),
            new Rare(4, "Breeze rod", "mc:item/breeze_rod", 1, 1),
            new Rare(5, "Echo shard", "mc:item/echo_shard", 1, 1));

    /** The six materials as they are now, each with its new finds after its old ones. */
    static final List<GenWiderSievingPreviews.Material> MATERIALS = new ArrayList<>();

    public static void main(String[] args) throws IOException {
        GenVoidPreviews.minecraft = new ZipFile(args[0]);
        GenVoidPreviews.nexium = new ZipFile(args[1]);
        GenPreviews.minecraft = GenEmberPreviews.minecraft = GenVoidPreviews.minecraft;
        GenPreviews.nexium = GenEmberPreviews.nexium = GenVoidPreviews.nexium;
        GenPreviews.font = GenPreviews.read(GenVoidPreviews.minecraft, "assets/minecraft/textures/font/ascii.png");
        for (int i = 0; i < GenWiderSievingPreviews.MATERIALS.size(); i++) {
            GenWiderSievingPreviews.Material material = GenWiderSievingPreviews.MATERIALS.get(i);
            List<GenWiderSievingPreviews.Find> finds = new ArrayList<>(material.finds());
            for (Rare rare : RARE) {
                // Soul soil has not been shown in this sketch, so its finds are still locked
                if (rare.material() == i) finds.add(GenWiderSievingPreviews.find(rare.name(), rare.icon(), rare.chance(), rare.count(),
                        GenWiderSievingPreviews.NEW, material.hub() == 2 ? 1 : 0));
            }
            MATERIALS.add(new GenWiderSievingPreviews.Material(material.name(), material.block(), material.source(), material.newWay(),
                    material.hub(), finds));
        }
        first();
        deep();
    }

    static void first() throws IOException {
        GenSievingPreviews.Screen s = new GenSievingPreviews.Screen();
        s.deep = true;
        s.deepCount = "6/26";
        for (int i = 0; i < 3; i++) wheel(s, GenWiderSievingPreviews.MIDDLES[i], 124, i);
        String[] tools = {"ss:item/wooden_hammer", "ss:item/stone_hammer", "sieve", "ss:item/string_mesh", "ss:item/flint_mesh",
                "ss:item/iron_mesh", "ss:item/diamond_mesh"};
        int[] states = {2, 2, 2, 2, 1, 0, 0, 1};
        for (int i = 1; i < 8; i++) s.line(171 + (i - 1) * 62, 227, 171 + i * 62, 227, states[i]);
        for (int i = 0; i < 8; i++) {
            s.star(i == 7 ? GenSievingPreviews.autoSieve() : GenPreviews.icon(tools[i]), 171 + i * 62, 227, states[i], false, 0);
        }
        hover(s, 0, 124, 9);
        s.save("star-chart-sieving-rare.png");
    }

    static void deep() throws IOException {
        GenSievingPreviews.Screen s = new GenSievingPreviews.Screen();
        s.title = "Deep Sieving";
        s.deep = true;
        for (int i = 0; i < 3; i++) wheel(s, GenWiderSievingPreviews.MIDDLES[i], 148, 3 + i);
        hover(s, 5, 148, 7);
        s.deepCount = s.lit + "/" + s.total;
        s.save("star-chart-deep-sieving-rare.png");
    }

    static void wheel(GenSievingPreviews.Screen s, int cx, int cy, int which) throws IOException {
        GenWiderSievingPreviews.Material material = MATERIALS.get(which);
        GenWiderSievingPreviews.wheel(s, cx, cy, material);
        s.g.setColor(GOLD);
        s.g.setStroke(new BasicStroke(1));
        for (int i = material.finds().size() - added(which); i < material.finds().size(); i++) {
            int[] at = GenWiderSievingPreviews.place(cx, cy, material, i);
            s.g.drawOval(at[0] - 17, at[1] - 17, 33, 33);
        }
    }

    static int added(int which) {
        return (int) RARE.stream().filter(rare -> rare.material() == which).count();
    }

    /** The panel as it would be with the pointer on one of a wheel's new finds. */
    static void hover(GenSievingPreviews.Screen s, int which, int cy, int index) throws IOException {
        GenWiderSievingPreviews.Material material = MATERIALS.get(which);
        GenWiderSievingPreviews.Find find = material.finds().get(index);
        int[] at = GenWiderSievingPreviews.place(GenWiderSievingPreviews.MIDDLES[which % 3], cy, material, index);
        s.brackets(at[0], at[1]);
        String how = find.chance() >= 15 ? "Often" : find.chance() > 3 ? "Sometimes" : "Rarely";
        s.panel(find.name(), how + " in " + material.name().toLowerCase() + ": " + find.chance() + " in 100 with string, "
                + find.chance() * 2 + " in 100 with diamond.", GenPreviews.icon(find.icon()));
        s.progress("You have 0 of " + find.count(), 0, find.count());
        s.text("Reward", 190, 338, GenPreviews.GREY);
        s.item(GenPreviews.icon("cube:mc:block/" + material.block()), 232, 334);
        s.text("x32", 251, 338, GenPreviews.WHITE);
        s.item(GenPreviews.icon("ss:item/stardust"), 274, 334);
        s.text("x2", 293, 338, GenPreviews.WHITE);
        String hint = "Gold rings: new finds";
        s.text(hint, 626 - GenPreviews.textWidth(hint), 338, GOLD);
    }
}
