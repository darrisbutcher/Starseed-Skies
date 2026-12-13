package net.starseed.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.starseed.StarseedSkies;
import net.starseed.quest.Chart;
import net.starseed.quest.ChartItems;
import net.starseed.quest.ChartNetwork;
import net.starseed.quest.FortressWay;

/**
 * The star chart: chapters down the left, the chapter's stars on a map, and the star under the mouse (or the pinned one) along the bottom.
 * Click a chapter to see its map, an open star to hand its items in, a lit one to claim its reward, and right-click to pin.
 *
 * <p>It is laid out in its own units, each a whole number of screen pixels, so that it fits as drawn (640 by 360 units) even when the game's
 * GUI scale is large. A map that still does not fit is moved by dragging or the wheel.
 */
public class ChartScreen extends Screen {
    private static final int TEAL = 0xFF2FD6CF, PEACH = 0xFFFFB38A, WHITE = 0xFFF4EFFF, GREY = 0xFF8A84A8, GOLD = 0xFFFFD36B,
            FAINT = 0x788A84A8, PANEL = 0xE1100A26, EDGE = 0xFF6B5AA8, DIM = 0xA8140E2C;
    private static final int COLUMN = 44, ROW = 36, NODE = 32, SKY_WIDTH = 640, SKY_HEIGHT = 360;
    private static final Identifier SKY = texture("sky"), REWARD = texture("reward_marker");
    private static final String[][] GROUPS = {{"story", "driftwood", "ember", "current", "void", "supernova"}, {"growth", "trees"},
            {"production", "sieving"}, {"storage", "nexium"}, {"challenges", "trophies"}};

    /**
     * The chapter shown, where its map was left and what was pinned, kept while the game runs. Until the map is moved by hand it follows
     * the next open star.
     */
    private static Chart.Chapter chapter;
    private static double panX, panY;
    private static boolean moved;
    private static String pinned;

    private final Set<String> lit = new HashSet<>(), claimed = new HashSet<>();
    private String note = "";
    private int dawn;
    /** Screen pixels per unit, GUI units per unit, and the screen's size in units. */
    private int scale;
    private float factor;
    private int w, h;
    private boolean dragging;

    public ChartScreen(ChartNetwork.State state) {
        super(Component.translatable("screen.starseed_skies.chart"));
        update(state);
        if (chapter == null || !Chart.unlocked(chapter, lit)) show(firstUnfinished());
    }

    /** The first chapter that is open and still has a dark star, or the last open one. */
    private Chart.Chapter firstUnfinished() {
        Chart.Chapter found = Chart.CHAPTERS.getFirst();
        for (Chart.Chapter each : Chart.CHAPTERS) {
            if (!Chart.unlocked(each, lit)) break;
            found = each;
            if (each.quests().stream().anyMatch(quest -> !lit.contains(quest.id()))) break;
        }
        return found;
    }

    private static void show(Chart.Chapter next) {
        chapter = next;
        moved = false;
        panX = panY = 0;
    }

    public void update(ChartNetwork.State state) {
        lit.clear();
        lit.addAll(state.lit());
        claimed.clear();
        claimed.addAll(state.claimed());
        note = state.note();
        dawn = state.dawn();
    }

    /** Whether the pinned star is one that shows the way to a fortress. */
    public static boolean fortressPinned() {
        return pinned != null && FortressWay.STARS.contains(pinned);
    }

    static void unpin() {
        pinned = null;
    }

    // ---- state for tests

    public boolean isLit(String id) {
        return lit.contains(id);
    }

    public boolean isClaimed(String id) {
        return claimed.contains(id);
    }

    public String chapter() {
        return chapter.id();
    }

    public int dawn() {
        return dawn;
    }

    /** How many lines a star's description takes at this size. The panel along the bottom has room for three. */
    public int descriptionLines(String id) {
        return description(Chart.find(id), detailWidth()).size();
    }

    /** The middle of a star of the shown chapter, in window pixels. */
    public int[] starInWindow(String id) {
        int[] at = centre(Chart.find(id));
        return new int[] {at[0] * scale, at[1] * scale};
    }

    /** The middle of a chapter's name in the list, in window pixels. */
    public int[] chapterInWindow(String id) {
        for (Entry entry : entries()) {
            if (entry.key().equals("chapter." + id)) return new int[] {(4 + sideWidth() / 2) * scale, (entry.y() + 4) * scale};
        }
        throw new IllegalArgumentException(id);
    }

    // ---- layout, all in units

    @Override
    protected void init() {
        int gui = (int) minecraft.getWindow().getGuiScale();
        int fit = Math.min(width * gui / SKY_WIDTH, height * gui / SKY_HEIGHT);
        // Never more than the game's own scale, and never below two pixels a unit unless the game is at one
        scale = Math.min(gui, Math.max(fit, 2));
        factor = (float) scale / gui;
        w = (int) (width / factor);
        h = (int) (height / factor);
        if (!moved) focus();
        clampPan();
    }

    private boolean compact() {
        return h < 320;
    }

    private int sideWidth() {
        return compact() ? 112 : 132;
    }

    private int detailHeight() {
        return compact() ? 88 : 94;
    }

    private int mapX0() {
        return 4 + sideWidth() + 2;
    }

    private int mapX1() {
        return w - 2;
    }

    private int mapY0() {
        return 36;
    }

    private int mapY1() {
        return h - detailHeight() - 6;
    }

    /** One line of the list on the left: a group's heading or a chapter, and its top. */
    private record Entry(String key, boolean heading, int y) {}

    private List<Entry> entries() {
        List<Entry> entries = new ArrayList<>();
        int y = compact() ? 26 : 30, step = compact() ? 13 : 16;
        for (String[] group : GROUPS) {
            y += compact() ? 2 : 4;
            entries.add(new Entry("group." + group[0], true, y));
            y += step;
            for (int i = 1; i < group.length; i++) {
                entries.add(new Entry("chapter." + group[i], false, y));
                y += step;
            }
        }
        return entries;
    }

    /** The written chapter behind a line of the list, or null for the ones still to come. */
    private static Chart.Chapter written(String key) {
        for (Chart.Chapter each : Chart.CHAPTERS) {
            if (key.equals("chapter." + each.id())) return each;
        }
        return null;
    }

    /** The box round every star of the chapter, measured from the first one: left, top, right, bottom. */
    private static int[] bounds() {
        int[] box = {0, 0, 0, 0};
        for (Chart.Quest quest : chapter.quests()) {
            int x = (int) Math.round(quest.x() * COLUMN), y = (int) Math.round(quest.y() * ROW);
            box[0] = Math.min(box[0], x - NODE / 2 - 3);
            box[1] = Math.min(box[1], y - NODE / 2 - 3);
            box[2] = Math.max(box[2], x + NODE / 2 + 3);
            box[3] = Math.max(box[3], y + NODE / 2 + 3);
        }
        return box;
    }

    private int originX() {
        int[] box = bounds();
        boolean fits = box[2] - box[0] <= mapX1() - mapX0();
        return fits ? (mapX0() + mapX1() - box[0] - box[2]) / 2 : mapX0() - box[0] - (int) Math.round(panX);
    }

    private int originY() {
        int[] box = bounds();
        boolean fits = box[3] - box[1] <= mapY1() - mapY0();
        return fits ? (mapY0() + mapY1() - box[1] - box[3]) / 2 : mapY0() - box[1] - (int) Math.round(panY);
    }

    private int[] centre(Chart.Quest quest) {
        return new int[] {originX() + (int) Math.round(quest.x() * COLUMN), originY() + (int) Math.round(quest.y() * ROW)};
    }

    private void clampPan() {
        int[] box = bounds();
        panX = Mth.clamp(panX, 0, Math.max(0, box[2] - box[0] - (mapX1() - mapX0())));
        panY = Mth.clamp(panY, 0, Math.max(0, box[3] - box[1] - (mapY1() - mapY0())));
    }

    /** Puts the first open star in the middle of a map that does not fit. */
    private void focus() {
        Chart.Quest quest = next();
        int[] box = bounds();
        panX = quest.x() * COLUMN - box[0] - (mapX1() - mapX0()) / 2.0;
        panY = quest.y() * ROW - box[1] - (mapY1() - mapY0()) / 2.0;
    }

    private Chart.Quest next() {
        return chapter.quests().stream().filter(quest -> Chart.open(quest, lit)).findFirst().orElse(chapter.quests().getLast());
    }

    /** The star of the shown chapter with this id, or null. */
    private static Chart.Quest here(String id) {
        return chapter.quests().stream().filter(quest -> quest.id().equals(id)).findFirst().orElse(null);
    }

    /** Whether clicking a claimed star would give another relic. */
    private boolean relicDue(Chart.Quest quest) {
        return Chart.owesRelic(quest, lit, claimed) && ChartItems.held(minecraft.player.getInventory(), quest.relic()) == 0;
    }

    private boolean waiting(Chart.Quest quest) {
        return lit.contains(quest.id()) && (!claimed.contains(quest.id()) || relicDue(quest));
    }

    private Chart.Quest starAt(double x, double y) {
        if (x < mapX0() || x >= mapX1() || y < mapY0() || y >= mapY1()) return null;
        for (Chart.Quest quest : chapter.quests()) {
            int[] at = centre(quest);
            if (Math.abs(x - at[0]) <= 13 && Math.abs(y - at[1]) <= 13) return quest;
        }
        return null;
    }

    // ---- input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double x = event.x() / factor, y = event.y() / factor;
        Chart.Quest quest = starAt(x, y);
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            if (quest != null) {
                if (Chart.open(quest, lit)) ClientPlayNetworking.send(new ChartNetwork.Request(ChartNetwork.HAND_IN, quest.id()));
                else if (waiting(quest)) ClientPlayNetworking.send(new ChartNetwork.Request(ChartNetwork.CLAIM, quest.id()));
                return true;
            }
            if (x >= 4 && x < 4 + sideWidth()) {
                for (Entry entry : entries()) {
                    Chart.Chapter picked = written(entry.key());
                    if (picked != null && picked != chapter && y >= entry.y() - 3 && y < entry.y() + 11 && Chart.unlocked(picked, lit)) {
                        show(picked);
                        focus();
                        clampPan();
                        note = "";
                    }
                }
                return true;
            }
            dragging = x >= mapX0() && y >= mapY0() && y < mapY1();
            return true;
        }
        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT && quest != null) {
            pinned = quest.id().equals(pinned) ? null : quest.id();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!dragging) return super.mouseDragged(event, dx, dy);
        panX -= dx / factor;
        panY -= dy / factor;
        moved = true;
        clampPan();
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = false;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        // The wheel moves the map up and down, or sideways when it is only too wide
        int[] box = bounds();
        boolean tall = box[3] - box[1] > mapY1() - mapY0();
        if (scrollX != 0 || !tall || minecraft.hasShiftDown()) panX -= (scrollX != 0 ? scrollX : scrollY) * ROW;
        else panY -= scrollY * ROW;
        moved = true;
        clampPan();
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (StarseedSkiesClient.STAR_CHART.matches(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false; // the server has to keep running to answer
    }

    // ---- drawing

    private static Identifier texture(String name) {
        return StarseedSkies.id("textures/gui/chart/" + name + ".png");
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        float cover = Math.max((float) w / SKY_WIDTH, (float) h / SKY_HEIGHT);
        int width = Mth.ceil(SKY_WIDTH * cover), height = Mth.ceil(SKY_HEIGHT * cover);
        g.pose().pushMatrix();
        g.pose().scale(factor, factor);
        g.blit(RenderPipelines.GUI_TEXTURED, SKY, (w - width) / 2, (h - height) / 2, 0, 0, width, height,
                SKY_WIDTH, SKY_HEIGHT, SKY_WIDTH, SKY_HEIGHT);
        g.pose().popMatrix();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        Chart.Quest hovered = starAt(mouseX / factor, mouseY / factor);
        Chart.Quest pin = pinned == null ? null : here(pinned);
        g.pose().pushMatrix();
        g.pose().scale(factor, factor);
        map(g, hovered, pin);
        chapters(g);
        header(g);
        detail(g, hovered != null ? hovered : pin != null ? pin : next());
        g.pose().popMatrix();
    }

    private void map(GuiGraphicsExtractor g, Chart.Quest hovered, Chart.Quest pin) {
        g.enableScissor(mapX0(), mapY0(), mapX1(), mapY1());
        for (Chart.Quest quest : chapter.quests()) {
            Chart.Quest parent = quest.parent() == null ? null : here(quest.parent()); // none for a parent in the chapter before
            if (parent == null) continue;
            int[] from = centre(parent), to = centre(quest);
            boolean done = lit.contains(quest.id()), next = Chart.open(quest, lit);
            line(g, from, to, done ? TEAL : next ? PEACH : FAINT, done ? 2 : 1, next);
        }
        for (Chart.Quest quest : chapter.quests()) {
            int[] at = centre(quest);
            String state = lit.contains(quest.id()) ? "lit" : Chart.open(quest, lit) ? "open" : "locked";
            g.blit(RenderPipelines.GUI_TEXTURED, texture((quest.big() ? "node_big_" : "node_") + state), at[0] - NODE / 2,
                    at[1] - NODE / 2, 0, 0, NODE, NODE, NODE, NODE);
            g.item(new ItemStack(ChartItems.of(quest.icon())), at[0] - 8, at[1] - 8);
        }
        g.nextStratum(); // above the items
        for (Chart.Quest quest : chapter.quests()) {
            int[] at = centre(quest);
            if (!lit.contains(quest.id()) && !Chart.open(quest, lit)) g.fill(at[0] - 8, at[1] - 8, at[0] + 8, at[1] + 8, DIM);
            // A reward is waiting
            if (waiting(quest)) {
                g.blit(RenderPipelines.GUI_TEXTURED, REWARD, at[0] + 3, at[1] - 19, 0, 0, 16, 16, 32, 32, 32, 32);
            }
        }
        if (pin != null) brackets(g, centre(pin), GOLD);
        if (hovered != null) brackets(g, centre(hovered), WHITE);
        g.disableScissor();
    }

    private static void brackets(GuiGraphicsExtractor g, int[] at, int colour) {
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                int x = at[0] + (sx < 0 ? -17 : 16), y = at[1] + (sy < 0 ? -17 : 16);
                g.fill(Math.min(x, x - sx * 5), y, Math.max(x, x - sx * 5) + 1, y + 1, colour);
                g.fill(x, Math.min(y, y - sy * 5), x + 1, Math.max(y, y - sy * 5) + 1, colour);
            }
        }
    }

    /** A straight line of single units, {@code thick} wide, dashed for the way to the next star. */
    private static void line(GuiGraphicsExtractor g, int[] from, int[] to, int colour, int thick, boolean dashed) {
        int dx = to[0] - from[0], dy = to[1] - from[1], steps = Math.max(Math.abs(dx), Math.abs(dy));
        for (int i = 0; i <= steps; i++) {
            if (dashed && i % 6 >= 3) continue;
            int x = from[0] + Math.round((float) dx * i / Math.max(1, steps)), y = from[1] + Math.round((float) dy * i / Math.max(1, steps));
            g.fill(x, y, x + thick, y + thick, colour);
        }
    }

    private void panel(GuiGraphicsExtractor g, int x, int y, int width, int height) {
        g.fill(x, y, x + width, y + height, EDGE);
        g.fill(x + 1, y + 1, x + width - 1, y + height - 1, PANEL);
    }

    private static Component words(String key, Object... values) {
        return Component.translatable("screen.starseed_skies.chart." + key, values);
    }

    private void chapters(GuiGraphicsExtractor g) {
        panel(g, 4, 4, sideWidth(), h - 8);
        g.text(font, words("title"), 14, 12, PEACH, true);
        for (Entry entry : entries()) {
            if (entry.heading()) {
                g.text(font, words(entry.key()), 12, entry.y(), TEAL, true);
                continue;
            }
            Chart.Chapter each = written(entry.key());
            boolean open = each != null && Chart.unlocked(each, lit);
            if (each == chapter) g.fill(9, entry.y() - 3, sideWidth() - 2, entry.y() + 11, 0x3C2FD6CF);
            g.text(font, words(entry.key()), compact() ? 14 : 18, entry.y(), open ? WHITE : GREY, true);
            if (open) {
                String count = litIn(each) + "/" + each.quests().size();
                g.text(font, count, sideWidth() - 4 - font.width(count), entry.y(), GREY, true);
            }
        }
    }

    private int litIn(Chart.Chapter each) {
        return (int) each.quests().stream().filter(quest -> lit.contains(quest.id())).count();
    }

    private void header(GuiGraphicsExtractor g) {
        int x = mapX0() + 12, total = chapter.quests().size(), done = litIn(chapter);
        g.text(font, words("chapter." + chapter.id()), x, 12, WHITE, true);
        g.text(font, words("lit", done, total), x, 24, GREY, true);
        int bar = compact() ? 90 : 156, left = w - 14 - bar;
        if (dawn > 0) {
            Component words = words("new_dawn", dawn);
            g.text(font, words, left - 10 - font.width(words), 15, GOLD, true);
        }
        g.fill(left, 16, left + bar, 22, 0xFF2A2350);
        g.fill(left, 16, left + bar * done / total, 22, TEAL);
    }

    private int detailWidth() {
        return w - mapX0() - 12;
    }

    private List<FormattedCharSequence> description(Chart.Quest quest, int width) {
        return font.split(Component.translatable("quest.starseed_skies." + quest.id() + ".desc"), width - 56);
    }

    private void detail(GuiGraphicsExtractor g, Chart.Quest quest) {
        int x = mapX0() + 4, height = detailHeight(), y = h - height - 4, width = detailWidth();
        panel(g, x, y, width, height);
        g.pose().pushMatrix();
        g.pose().translate(x + 8, y + 10);
        g.pose().scale(2, 2);
        g.item(new ItemStack(ChartItems.of(quest.icon())), 0, 0);
        g.pose().popMatrix();

        int text = x + 48;
        String key = "quest.starseed_skies." + quest.id();
        g.text(font, Component.translatable(key), text, y + 7, PEACH, true);
        if (FortressWay.STARS.contains(quest.id())) fortress(g, x + width - 8, y);
        List<FormattedCharSequence> lines = description(quest, width);
        for (int i = 0; i < Math.min(3, lines.size()); i++) g.text(font, lines.get(i), text, y + 19 + i * 11, WHITE, true);

        int row = y + 53;
        Component needs = words(quest.needs() == null ? "needs_nothing" : "needs");
        g.text(font, needs, text, row + 4, GREY, true);
        int at = text + font.width(needs) + 6;
        if (quest.needs() != null) {
            // A tag is shown as the star's own item, which is one of its members
            ItemStack stack = new ItemStack(ChartItems.of(quest.needs().startsWith("#") ? quest.icon() : quest.needs()));
            g.item(stack, at, row);
            g.text(font, "x" + quest.count(), at + 19, row + 4, WHITE, true);
            at += 19 + font.width("x" + quest.count());
        }
        at += 24;
        // A star that only looks gives nothing, unless it took the things back when it still did that and has not returned them
        if (quest.keeps() && !waiting(quest)) {
            g.text(font, words("kept"), at, row + 4, TEAL, true);
        } else {
            g.text(font, words("reward"), at, row + 4, GREY, true);
            at += font.width(words("reward")) + 6;
            g.item(new ItemStack(ChartItems.of(quest.reward())), at, row);
            g.text(font, "x" + quest.rewardCount(), at + 19, row + 4, WHITE, true);
            if (quest.relic() != null) {
                g.item(new ItemStack(ChartItems.of(quest.relic())), at + 24 + font.width("x" + quest.rewardCount()), row);
            }
        }

        int bottom = y + height - 13;
        g.text(font, status(quest), text, bottom, GREY, true);
        Component hint = words("pin");
        if (!compact()) g.text(font, hint, x + width - 8 - font.width(hint), bottom, GREY, true);
    }

    /** The way to a fortress, at the right of the title's line, on the stars that need one. */
    private void fortress(GuiGraphicsExtractor g, int right, int y) {
        if (minecraft.level.dimension() != Level.NETHER) {
            Component elsewhere = words("fortress_elsewhere");
            g.text(font, elsewhere, right - font.width(elsewhere), y + 7, GREY, true);
            return;
        }
        FortressHint.Way way = FortressHint.way(1);
        if (way == null) return;
        Component words = way.found() ? words("fortress", way.blocks()) : words("fortress_none");
        int at = right - font.width(words);
        g.text(font, words, at, y + 7, way.found() ? TEAL : GREY, true);
        if (way.found()) FortressHint.arrow(g, at - 15, y + 5, 12, way.turn());
    }

    /** What the bottom line says about a star. */
    private Component status(Chart.Quest quest) {
        if (lit.contains(quest.id())) {
            if (!waiting(quest)) return words(quest.keeps() ? "shown" : "claimed");
            if (!note.isEmpty()) return Component.translatable(note);
            if (!claimed.contains(quest.id())) return words("claim");
            return words("relic_again", new ItemStack(ChartItems.of(quest.relic())).getHoverName());
        }
        if (!Chart.open(quest, lit)) return words("locked");
        if (quest.needs() == null) return words("light");
        int held = ChartItems.held(minecraft.player.getInventory(), quest.needs());
        return held >= quest.count() ? words(quest.keeps() ? "show" : "hand_in") : words("short", held, quest.count());
    }
}
