package net.starseed.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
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
import net.starseed.quest.Bounties;
import net.starseed.quest.Chart;
import net.starseed.quest.ChartItems;
import net.starseed.quest.ChartNetwork;
import net.starseed.quest.FortressWay;
import net.starseed.quest.Shop;
import net.starseed.quest.Trophies;

/**
 * The star chart: chapters down the left, the chapter's stars on a map, and the star under the mouse (or the pinned one) along the bottom.
 * Click a chapter to see its map, an open star to hand its items in, a lit one to claim its reward, and right-click to pin. The Star Trees
 * are a map of stars too, a column for each tree, and the Trophies map is a wall of slots in the same frame. Nexium's one entry has four
 * maps behind it, changed by the tabs along the top, the Shop sells things for stardust on two tabs of its own, and the bounty board
 * holds six jobs that pay it.
 *
 * <p>It is laid out in its own units, each a whole number of screen pixels, so that it fits as drawn (640 by 360 units) even when the game's
 * GUI scale is large. A map that still does not fit is moved by dragging or the wheel.
 */
public class ChartScreen extends Screen {
    private static final int TEAL = 0xFF2FD6CF, PEACH = 0xFFFFB38A, WHITE = 0xFFF4EFFF, GREY = 0xFF8A84A8, GOLD = 0xFFFFD36B,
            FAINT = 0x788A84A8, PANEL = 0xE1100A26, EDGE = 0xFF6B5AA8, DIM = 0xA8140E2C;
    private static final int COLUMN = 44, ROW = 36, NODE = 32, SKY_WIDTH = 640, SKY_HEIGHT = 360;
    private static final Identifier SKY = texture("sky"), REWARD = texture("reward_marker");
    /** How far left of a Nexium map's first star the names of its rows stand. */
    private static final int ROW_NAMES = -102;
    private static final String[][] GROUPS = {{"story", "driftwood", "ember", "current", "void", "supernova"}, {"growth", "trees"},
            {"production", "sieving", "deepsieving"}, {"storage", "nexium"}, {"challenges", "trophies"}, {"trade", "shop", "bounties"}};

    /**
     * The chapter shown, where its map was left and what was pinned, kept while the game runs. Until the map is moved by hand it follows
     * the next open star.
     */
    private static Chart.Chapter chapter;
    /** Whether the Trophies map is shown instead of the stars'. */
    private static boolean wall;
    /** Whether the shop is shown instead, and which of its tabs was open last. */
    private static boolean shop;
    private static Shop.Stall stall = Shop.STALLS.getFirst();
    /** Whether the bounty board is shown instead. */
    private static boolean board;
    /** The Nexium map that was looked at last. */
    private static Chart.Chapter tab = Chart.TABS.getFirst().chapter();
    private static double panX, panY;
    private static boolean moved;
    private static String pinned;

    private final Set<String> lit = new HashSet<>(), claimed = new HashSet<>();
    private final Set<String> trophies = new HashSet<>(), trophiesClaimed = new HashSet<>();
    private List<Integer> values = List.of();
    private List<Bounties.Job> jobs = List.of();
    private int filled;
    private String note = "";
    /** The thing last asked for in the shop, or the job on the board, which is what a note about no room is about. */
    private String bought = "";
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
        if (tabOf(next) != null) tab = next;
        wall = false;
        shop = false;
        board = false;
        moved = false;
        panX = panY = 0;
    }

    /** The Nexium map this is, or null if it is another kind. */
    private static Chart.Tab tabOf(Chart.Chapter map) {
        for (Chart.Tab each : Chart.TABS) {
            if (each.chapter() == map) return each;
        }
        return null;
    }

    private boolean tabs() {
        return shop || !wall && !board && tabOf(chapter) != null;
    }

    /** The tabs along the top: the shop's, or the four Nexium maps. */
    private static List<String> tabIds() {
        return shop ? Shop.STALLS.stream().map(Shop.Stall::id).toList() : Chart.TABS.stream().map(each -> each.chapter().id()).toList();
    }

    private static Component tabName(String id) {
        return words((shop ? "stall." : "chapter.") + id);
    }

    private static String shownTab() {
        return shop ? stall.id() : chapter.id();
    }

    private static Chart.Chapter tabChapter(String id) {
        return Chart.TABS.stream().map(Chart.Tab::chapter).filter(each -> each.id().equals(id)).findFirst().orElseThrow();
    }

    private boolean tabOpen(String id) {
        return shop || Chart.unlocked(tabChapter(id), lit);
    }

    /** The left edge of a tab's name along the top, and after the last one the right edge of them all. */
    private int[] tabEdges() {
        int gap = compact() ? 12 : 20;
        List<String> ids = tabIds();
        int[] edges = new int[ids.size() + 1];
        // Clear of the line under the title at its widest, so that the tabs stay put
        int most = Chart.TABS.stream().mapToInt(shown -> shown.chapter().quests().size()).max().orElseThrow();
        Component widest = shop ? words("purse", 9999) : words("lit", most, most);
        edges[0] = mapX0() + 12 + font.width(widest) + (compact() ? 10 : 18);
        for (int i = 0; i < ids.size(); i++) edges[i + 1] = edges[i] + font.width(tabName(ids.get(i))) + gap;
        edges[ids.size()] -= gap;
        return edges;
    }

    /** The open tab under this point, or null. */
    private String tabAt(double x, double y) {
        if (!tabs() || y < 13 || y >= 29) return null;
        int[] edges = tabEdges();
        List<String> ids = tabIds();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            if (x >= edges[i] - 6 && x < edges[i] + font.width(tabName(id)) + 6 && tabOpen(id)) return id;
        }
        return null;
    }

    private void turnTo(String id) {
        if (id.equals(shownTab())) return;
        if (shop) openStall(Shop.STALLS.stream().filter(each -> each.id().equals(id)).findFirst().orElseThrow());
        else open(tabChapter(id));
    }

    /** Turns to the shop, at one of its tabs. */
    private void openStall(Shop.Stall next) {
        shop = true;
        stall = next;
        wall = false;
        board = false;
        moved = false;
        panX = panY = 0;
        note = "";
        clampPan();
    }

    /** Turns to the bounty board. */
    private void openBoard() {
        board = true;
        shop = false;
        wall = false;
        moved = false;
        panX = panY = 0;
        note = "";
        clampPan();
    }

    private BountyPage.Layout layout() {
        return BountyPage.Layout.in(mapX1() - mapX0());
    }

    /** How many of a job's thing the player carries. */
    private int held(Bounties.Job job) {
        return ChartItems.held(minecraft.player.getInventory(), job.item());
    }

    private int dust() {
        return ChartItems.held(minecraft.player.getInventory(), Shop.STARDUST);
    }

    public void update(ChartNetwork.State state) {
        lit.clear();
        lit.addAll(state.lit());
        claimed.clear();
        claimed.addAll(state.claimed());
        note = state.note();
        dawn = state.dawn();
        trophies.clear();
        trophies.addAll(state.wall().lit());
        trophiesClaimed.clear();
        trophiesClaimed.addAll(state.wall().claimed());
        values = state.wall().values();
        jobs = state.board().jobs().stream().map(Bounties::find).filter(Objects::nonNull).toList();
        filled = state.board().filled();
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
        return lit.contains(id) || trophies.contains(id);
    }

    public boolean isClaimed(String id) {
        return claimed.contains(id) || trophiesClaimed.contains(id);
    }

    public String chapter() {
        return board ? "bounties" : shop ? stall.id() : wall ? "trophies" : chapter.id();
    }

    /** The keys of the jobs on the bounty board, in their places. */
    public List<String> jobs() {
        return jobs.stream().map(Bounties.Job::key).toList();
    }

    public int bountiesFilled() {
        return filled;
    }

    /** The middle of the card in this place on the board, in window pixels. */
    public int[] bountyInWindow(int place) {
        int[] card = layout().card(place);
        return new int[] {(originX() + card[0] + layout().wide() / 2) * scale, (originY() + card[1] + 40) * scale};
    }

    /** The middle of that card's Swap, in window pixels. */
    public int[] swapInWindow(int place) {
        int[] at = layout().swapAt(font, place);
        return new int[] {(originX() + at[0]) * scale, (originY() + at[1]) * scale};
    }

    /** How far a trophy slot has come. */
    public int value(String slot) {
        int at = Trophies.SLOTS.indexOf(Trophies.find(slot));
        return at < values.size() ? values.get(at) : 0;
    }

    public int dawn() {
        return dawn;
    }

    /** How many lines a star's or a slot's description takes at this size. The panel along the bottom has room for three. */
    public int descriptionLines(String id) {
        Shop.Ware ware = Shop.find(id);
        if (ware != null) return description(ShopPage.about(ware), detailWidth()).size();
        return description(Chart.find(id) == null ? "trophy." : "quest.", id, detailWidth()).size();
    }

    /** What the shop calls a thing it sells. */
    public String wareName(String item) {
        return ShopPage.title(Shop.find(item)).getString();
    }

    /** The middle of a ware's slot on the shop's shown tab, in window pixels. */
    public int[] wareInWindow(String item) {
        int[] at = ShopPage.centre(stall, Shop.find(item));
        return new int[] {(originX() + at[0]) * scale, (originY() + at[1]) * scale};
    }

    /** The middle of a star of the shown chapter, or of a slot on the wall, in window pixels. */
    public int[] starInWindow(String id) {
        int[] at = wall ? centre(Trophies.find(id)) : centre(Chart.find(id));
        return new int[] {at[0] * scale, at[1] * scale};
    }

    /** The middle of a tab's name along the top, in window pixels. */
    public int[] tabInWindow(String id) {
        int i = tabIds().indexOf(id);
        if (i < 0) throw new IllegalArgumentException(id);
        return new int[] {(tabEdges()[i] + font.width(tabName(id)) / 2) * scale, 20 * scale};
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

    /** Whether the list on the left has to draw its lines close together to fit the window. */
    private boolean tight() {
        return h < 342;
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
        int y = tight() ? 25 : 30, step = tight() ? 11 : 16;
        for (String[] group : GROUPS) {
            y += tight() ? 0 : 4; // a small window has no height to spare between the groups
            entries.add(new Entry("group." + group[0], true, y));
            y += step;
            for (int i = 1; i < group.length; i++) {
                entries.add(new Entry("chapter." + group[i], false, y));
                y += step;
            }
        }
        return entries;
    }

    /** The written map of stars behind a line of the list, or null for the ones still to come. */
    private Chart.Chapter written(String key) {
        if (key.equals("chapter.nexium")) return Chart.unlocked(tab, lit) ? tab : Chart.TABS.getFirst().chapter();
        for (Chart.Chapter each : Chart.MAPS) {
            if (key.equals("chapter." + each.id())) return each;
        }
        return null;
    }

    /** How far apart the wall's columns and rows are. */
    private int across() {
        return compact() ? 70 : 82;
    }

    private int down() {
        return compact() ? 60 : 68;
    }

    /** How far apart the shown map's columns of stars are: the Star Trees need more room than a chapter. */
    private int column() {
        return chapter != Chart.TREES ? COLUMN : compact() ? 56 : 60;
    }

    private int rise() {
        return chapter != Chart.TREES ? ROW : compact() ? 42 : 44;
    }

    /** The box round every star of the chapter, measured from the first one: left, top, right, bottom. */
    private int[] bounds() {
        if (shop) return ShopPage.bounds(font, stall);
        if (board) return layout().bounds();
        // The wall has the rows' names to the left of it and the slots' names under them
        if (wall) return new int[] {-across() / 2 - 47, -NODE / 2 - 3, across() * 4 + across() / 2, down() * 2 + 30};
        int[] box = {0, 0, 0, 0};
        for (Chart.Quest quest : chapter.quests()) {
            int x = (int) Math.round(quest.x() * column()), y = (int) Math.round(quest.y() * rise());
            box[0] = Math.min(box[0], x - NODE / 2 - 3);
            box[1] = Math.min(box[1], y - NODE / 2 - 3);
            box[2] = Math.max(box[2], x + NODE / 2 + 3);
            box[3] = Math.max(box[3], y + NODE / 2 + 3);
        }
        if (chapter == Chart.TREES) box[3] += 12; // the trees' names under them
        if (tabOf(chapter) != null) box[0] = Math.min(box[0], ROW_NAMES); // the rows' names to the left of them
        if (sievingMap()) box[1] = Math.min(box[1], -Chart.WHEEL - 22); // the wheels' names over them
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
        return new int[] {originX() + (int) Math.round(quest.x() * column()), originY() + (int) Math.round(quest.y() * rise())};
    }

    private int[] centre(Trophies.Slot slot) {
        return new int[] {originX() + slot.column() * across(), originY() + slot.row() * down()};
    }

    private void clampPan() {
        int[] box = bounds();
        panX = Mth.clamp(panX, 0, Math.max(0, box[2] - box[0] - (mapX1() - mapX0())));
        panY = Mth.clamp(panY, 0, Math.max(0, box[3] - box[1] - (mapY1() - mapY0())));
    }

    /** Puts the first open star in the middle of a map that does not fit. */
    private void focus() {
        if (wall || shop || board) {
            panX = panY = 0;
            return;
        }
        Chart.Quest quest = next();
        int[] box = bounds();
        panX = quest.x() * column() - box[0] - (mapX1() - mapX0()) / 2.0;
        panY = quest.y() * rise() - box[1] - (mapY1() - mapY0()) / 2.0;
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

    /** Whether a slot has a trophy to hand out. */
    private boolean waiting(Trophies.Slot slot) {
        return slot.reward() != null && trophies.contains(slot.id()) && !trophiesClaimed.contains(slot.id());
    }

    private Trophies.Slot slotAt(double x, double y) {
        if (!wall || x < mapX0() || x >= mapX1() || y < mapY0() || y >= mapY1()) return null;
        for (Trophies.Slot slot : Trophies.SLOTS) {
            int[] at = centre(slot);
            if (Math.abs(x - at[0]) <= 13 && Math.abs(y - at[1]) <= 13) return slot;
        }
        return null;
    }

    private Shop.Ware wareAt(double x, double y) {
        if (!shop || x < mapX0() || x >= mapX1() || y < mapY0() || y >= mapY1()) return null;
        return ShopPage.wareAt(stall, x - originX(), y - originY());
    }

    /** The place on the board of the card under this point, or -1. */
    private int placeAt(double x, double y) {
        if (!board || x < mapX0() || x >= mapX1() || y < mapY0() || y >= mapY1()) return -1;
        int place = layout().at(x - originX(), y - originY());
        return place < jobs.size() ? place : -1;
    }

    private boolean onSwap(int place, double x, double y) {
        return place >= 0 && layout().onSwap(font, place, x - originX(), y - originY());
    }

    private Chart.Quest starAt(double x, double y) {
        if (wall || shop || board || x < mapX0() || x >= mapX1() || y < mapY0() || y >= mapY1()) return null;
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
        Trophies.Slot slot = slotAt(x, y);
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            String turned = tabAt(x, y);
            if (turned != null) {
                turnTo(turned);
                return true;
            }
            Shop.Ware ware = wareAt(x, y);
            if (ware != null) {
                if (dust() >= ware.price()) {
                    bought = ware.item();
                    note = "";
                    ClientPlayNetworking.send(new ChartNetwork.Request(ChartNetwork.BUY, ware.item()));
                }
                return true;
            }
            int place = placeAt(x, y);
            if (place >= 0) {
                Bounties.Job job = jobs.get(place);
                boolean swap = onSwap(place, x, y);
                if (swap ? dust() >= Bounties.SWAP_COST : held(job) >= job.count()) {
                    bought = job.key();
                    note = "";
                    ClientPlayNetworking.send(new ChartNetwork.Request(swap ? ChartNetwork.SWAP : ChartNetwork.BOUNTY, job.key()));
                }
                return true;
            }
            if (slot != null) {
                if (waiting(slot)) ClientPlayNetworking.send(new ChartNetwork.Request(ChartNetwork.TROPHY, slot.id()));
                return true;
            }
            if (quest != null) {
                if (Chart.open(quest, lit)) ClientPlayNetworking.send(new ChartNetwork.Request(ChartNetwork.HAND_IN, quest.id()));
                else if (waiting(quest)) ClientPlayNetworking.send(new ChartNetwork.Request(ChartNetwork.CLAIM, quest.id()));
                return true;
            }
            if (x >= 4 && x < 4 + sideWidth()) {
                for (Entry entry : entries()) {
                    if (y < entry.y() - (tight() ? 1 : 3) || y >= entry.y() + (tight() ? 10 : 11)) continue;
                    Chart.Chapter picked = written(entry.key());
                    if (picked != null && (shop || wall || board || picked != chapter) && Chart.unlocked(picked, lit)) {
                        open(picked);
                    } else if (!board && entry.key().equals("chapter.bounties")) {
                        openBoard();
                    } else if (!wall && entry.key().equals("chapter.trophies")) {
                        wall = true;
                        shop = false;
                        board = false;
                        moved = false;
                        focus();
                        clampPan();
                        note = "";
                    } else if (!shop && entry.key().equals("chapter.shop")) {
                        openStall(stall);
                    }
                }
                return true;
            }
            dragging = x >= mapX0() && y >= mapY0() && y < mapY1();
            return true;
        }
        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT && (quest != null || slot != null)) {
            String id = quest != null ? quest.id() : slot.id();
            pinned = id.equals(pinned) ? null : id;
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    /** Turns to another map of stars. */
    private void open(Chart.Chapter next) {
        show(next);
        focus();
        clampPan();
        note = "";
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
        g.pose().pushMatrix();
        g.pose().scale(factor, factor);
        if (board) {
            double x = mouseX / factor, y = mouseY / factor;
            int hovered = placeAt(x, y);
            boolean onSwap = onSwap(hovered, x, y);
            boardMap(g, hovered, onSwap);
            chapters(g);
            header(g);
            if (!jobs.isEmpty()) detail(g, jobs.get(hovered >= 0 ? hovered : readiest()), onSwap);
        } else if (shop) {
            Shop.Ware hovered = wareAt(mouseX / factor, mouseY / factor);
            shopMap(g, hovered);
            chapters(g);
            header(g);
            detail(g, hovered != null ? hovered : stall.wares().getFirst());
        } else if (wall) {
            Trophies.Slot hovered = slotAt(mouseX / factor, mouseY / factor);
            Trophies.Slot pin = pinned == null ? null : Trophies.find(pinned);
            wallMap(g, hovered, pin);
            chapters(g);
            header(g);
            detail(g, hovered != null ? hovered : pin != null ? pin : nextSlot());
        } else {
            Chart.Quest hovered = starAt(mouseX / factor, mouseY / factor);
            Chart.Quest pin = pinned == null ? null : here(pinned);
            map(g, hovered, pin);
            chapters(g);
            header(g);
            detail(g, hovered != null ? hovered : pin != null ? pin : next());
        }
        g.pose().popMatrix();
    }

    private void boardMap(GuiGraphicsExtractor g, int hovered, boolean onSwap) {
        g.enableScissor(mapX0(), mapY0(), mapX1(), mapY1());
        BountyPage.Layout layout = layout();
        for (int place = 0; place < jobs.size(); place++) {
            int[] card = layout.card(place);
            Bounties.Job job = jobs.get(place);
            BountyPage.draw(g, font, layout, job, originX() + card[0], originY() + card[1], held(job), place == hovered,
                    place == hovered && onSwap);
        }
        g.disableScissor();
    }

    /** The place of the first job that can be handed in, which the panel describes when nothing is pointed at, or else the first. */
    private int readiest() {
        for (int place = 0; place < jobs.size(); place++) {
            if (held(jobs.get(place)) >= jobs.get(place).count()) return place;
        }
        return 0;
    }

    private void shopMap(GuiGraphicsExtractor g, Shop.Ware hovered) {
        g.enableScissor(mapX0(), mapY0(), mapX1(), mapY1());
        ShopPage.draw(g, font, stall, originX(), originY(), dust());
        if (hovered != null) {
            int[] at = ShopPage.centre(stall, hovered);
            brackets(g, new int[] {originX() + at[0], originY() + at[1]}, WHITE);
        }
        g.disableScissor();
    }

    /** The first slot still dark, which the panel describes when nothing is pointed at. */
    private Trophies.Slot nextSlot() {
        return Trophies.SLOTS.stream().filter(slot -> !trophies.contains(slot.id())).findFirst().orElse(Trophies.SLOTS.getFirst());
    }

    private void wallMap(GuiGraphicsExtractor g, Trophies.Slot hovered, Trophies.Slot pin) {
        g.enableScissor(mapX0(), mapY0(), mapX1(), mapY1());
        for (Trophies.Slot slot : Trophies.SLOTS) {
            int[] at = centre(slot);
            String state = trophies.contains(slot.id()) ? "lit" : "locked";
            g.blit(RenderPipelines.GUI_TEXTURED, texture((slot.row() == 0 ? "node_big_" : "node_") + state), at[0] - NODE / 2,
                    at[1] - NODE / 2, 0, 0, NODE, NODE, NODE, NODE);
            g.item(new ItemStack(ChartItems.of(slot.icon())), at[0] - 8, at[1] - 8);
        }
        g.nextStratum(); // above the items
        for (Trophies.Slot slot : Trophies.SLOTS) {
            int[] at = centre(slot);
            boolean done = trophies.contains(slot.id());
            if (!done) g.fill(at[0] - 8, at[1] - 8, at[0] + 8, at[1] + 8, DIM);
            if (waiting(slot)) g.blit(RenderPipelines.GUI_TEXTURED, REWARD, at[0] + 3, at[1] - 19, 0, 0, 16, 16, 32, 32, 32, 32);
            Component name = Component.translatable("trophy.starseed_skies." + slot.id());
            g.text(font, name, at[0] - font.width(name) / 2, at[1] + 20, done ? WHITE : GREY, true);
        }
        for (int row = 0; row < Trophies.ROWS.size(); row++) {
            g.text(font, words("row." + Trophies.ROWS.get(row)), originX() - across() / 2 - 47, originY() + row * down() - 4, TEAL, true);
        }
        if (pin != null) brackets(g, centre(pin), GOLD);
        if (hovered != null) brackets(g, centre(hovered), WHITE);
        g.disableScissor();
    }

    private void map(GuiGraphicsExtractor g, Chart.Quest hovered, Chart.Quest pin) {
        g.enableScissor(mapX0(), mapY0(), mapX1(), mapY1());
        for (Chart.Quest quest : chapter.quests()) {
            Chart.Quest parent = quest.parent() == null ? null : here(quest.parent()); // none for a parent in the chapter before
            if (parent == null || Chart.HUBS.contains(parent.id())) continue;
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
        if (chapter == Chart.TREES) treeWords(g);
        if (sievingMap()) sievingWords(g);
        if (tabOf(chapter) != null) rowNames(g, tabOf(chapter));
        if (pin != null) brackets(g, centre(pin), GOLD);
        if (hovered != null) brackets(g, centre(hovered), WHITE);
        g.disableScissor();
    }

    /** What only the Star Trees have: how many each harvest asks for, as a stack shows its count, and each tree's name. */
    private void treeWords(GuiGraphicsExtractor g) {
        for (Chart.Quest quest : chapter.quests()) {
            int[] at = centre(quest);
            if (Chart.grows(quest)) {
                Component name = words("tree." + quest.id().substring("grow_".length()));
                boolean reached = quest.parent() == null || lit.contains(quest.parent());
                g.text(font, name, at[0] - font.width(name) / 2, at[1] + 20, reached ? WHITE : GREY, true);
            } else {
                String count = String.valueOf(quest.count());
                boolean reached = lit.contains(quest.id()) || Chart.open(quest, lit);
                g.text(font, count, at[0] + 13 - font.width(count), at[1] + 3, reached ? WHITE : GREY, true);
            }
        }
    }

    /** What only the Nexium maps have: the names of their rows. */
    private void rowNames(GuiGraphicsExtractor g, Chart.Tab shown) {
        for (int row = 0; row < shown.rows().size(); row++) {
            g.text(font, words("row." + shown.rows().get(row)), originX() + ROW_NAMES, originY() + row * ROW - 4, TEAL, true);
        }
    }

    private static boolean sievingMap() {
        return chapter == Chart.SIEVING || chapter == Chart.DEEP_SIEVING;
    }

    /** What only the Sieving maps have: how many of each find they ask for, and the names of their wheels. */
    private void sievingWords(GuiGraphicsExtractor g) {
        for (Chart.Quest quest : chapter.quests()) {
            int[] at = centre(quest);
            if (quest.keeps()) {
                if (!quest.big()) continue; // a tool, not the middle of a wheel
                Component name = Component.translatable("quest.starseed_skies." + quest.id());
                g.text(font, name, at[0] - 76, originY() - Chart.WHEEL - 22, TEAL, true);
                continue;
            }
            String count = String.valueOf(quest.count());
            boolean reached = lit.contains(quest.id()) || Chart.open(quest, lit);
            g.text(font, count, at[0] + 13 - font.width(count), at[1] + 3, reached ? WHITE : GREY, true);
        }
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
            boolean isWall = entry.key().equals("chapter.trophies"), isShop = entry.key().equals("chapter.shop");
            boolean isBoard = entry.key().equals("chapter.bounties");
            boolean open = isWall || isShop || isBoard || each != null && Chart.unlocked(each, lit);
            if (board ? isBoard : shop ? isShop : wall ? isWall : each == chapter) {
                g.fill(9, entry.y() - (tight() ? 1 : 3), sideWidth() - 2, entry.y() + (tight() ? 10 : 11), 0x3C2FD6CF);
            }
            g.text(font, words(entry.key()), compact() ? 14 : 18, entry.y(), open ? WHITE : GREY, true);
            if (open && !isShop && !isBoard) { // the shop and the bounty board have nothing to count
                String count;
                if (isWall) {
                    count = trophies.size() + "/" + Trophies.SLOTS.size();
                } else if (tabOf(each) != null) { // the one entry counts all four maps
                    count = Chart.TABS.stream().mapToInt(shown -> litIn(shown.chapter())).sum() + "/"
                            + Chart.TABS.stream().mapToInt(shown -> shown.chapter().quests().size()).sum();
                } else {
                    count = litIn(each) + "/" + each.quests().size();
                }
                g.text(font, count, sideWidth() - 4 - font.width(count), entry.y(), GREY, true);
            }
        }
    }

    private int litIn(Chart.Chapter each) {
        return (int) each.quests().stream().filter(quest -> lit.contains(quest.id())).count();
    }

    private void header(GuiGraphicsExtractor g) {
        if (board) {
            boardHeader(g);
            return;
        }
        int x = mapX0() + 12, total = wall ? Trophies.SLOTS.size() : chapter.quests().size();
        int done = wall ? trophies.size() : litIn(chapter);
        if (shop) {
            g.text(font, words("shop_title"), x, 12, WHITE, true);
            g.text(font, words("purse", dust()), x, 24, GREY, true);
        } else {
            g.text(font, words(tabs() ? "chapter.nexium" : "chapter." + chapter()), x, 12, WHITE, true);
            g.text(font, words(wall ? "wall_lit" : "lit", done, total), x, 24, GREY, true);
        }
        int bar = compact() ? 90 : 156, left = w - 14 - bar;
        boolean room = true;
        if (tabs()) {
            tabNames(g);
            // The shop has no progress to show, and a small window has no room for the bar beside the tabs
            room = !shop && left >= tabEdges()[tabIds().size()] + 10;
        }
        if (dawn > 0) {
            Component words = words("new_dawn", dawn);
            if (tabs()) g.text(font, words, w - 14 - font.width(words), 27, GOLD, true); // the tabs are where it usually stands
            else g.text(font, words, left - 10 - font.width(words), 15, GOLD, true);
        }
        if (!room) return;
        g.fill(left, 16, left + bar, 22, 0xFF2A2350);
        g.fill(left, 16, left + bar * done / total, 22, TEAL);
    }

    /** The board has no progress to show: it counts the jobs filled instead. */
    private void boardHeader(GuiGraphicsExtractor g) {
        g.text(font, words("chapter.bounties"), mapX0() + 12, 12, WHITE, true);
        g.text(font, words("purse", dust()), mapX0() + 12, 24, GREY, true);
        Component done = words(filled == 1 ? "filled_one" : "filled", filled);
        g.text(font, done, w - 14 - font.width(done), 17, GREY, true);
        if (dawn > 0) {
            Component words = words("new_dawn", dawn);
            g.text(font, words, w - 14 - font.width(words), 27, GOLD, true);
        }
    }

    /** A job on the board: what it pays, whether a click would fill it, and what Swap costs. */
    private void detail(GuiGraphicsExtractor g, Bounties.Job job, boolean onSwap) {
        int x = mapX0() + 4, y = h - detailHeight() - 4, text = x + 48, row = y + 53, bottom = y + detailHeight() - 13;
        int right = x + detailWidth() - 8;
        ItemStack stack = BountyPage.stack(job);
        about(g, words("many", stack.getHoverName(), job.count()), description(words("bounty_about"), detailWidth()), stack);

        g.text(font, words("reward"), text, row + 4, GREY, true);
        int at = text + font.width(words("reward")) + 6;
        g.item(new ItemStack(ChartItems.of(Shop.STARDUST)), at, row);
        g.text(font, "x" + job.pay(), at + 19, row + 4, WHITE, true);

        int held = held(job);
        boolean ready = held >= job.count(), refused = !note.isEmpty() && job.key().equals(bought);
        Component status = refused ? Component.translatable(note)
                : ready ? words("bounty_ready") : words("bounty_short", job.count() - held);
        g.text(font, status, right - font.width(status), row + 4, refused ? ShopPage.SHORT : ready ? TEAL : GREY, true);

        int dust = dust();
        if (onSwap) {
            boolean can = dust >= Bounties.SWAP_COST;
            Component swap = can ? words("swap_now", Bounties.SWAP_COST) : words("short_dust", Bounties.SWAP_COST - dust);
            g.text(font, swap, text, bottom, can ? WHITE : ShopPage.SHORT, true);
        } else {
            Component hint = words("swap_hint", Bounties.SWAP_COST);
            if (text + font.width(hint) > right) hint = words("swap_hint_short", Bounties.SWAP_COST);
            g.text(font, hint, text, bottom, GREY, true);
        }
    }

    /** The maps behind the list's one Nexium entry, or the shop's. */
    private void tabNames(GuiGraphicsExtractor g) {
        int[] edges = tabEdges();
        List<String> ids = tabIds();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            boolean here = id.equals(shownTab());
            int wide = font.width(tabName(id));
            if (here) {
                g.fill(edges[i] - 6, 13, edges[i] + wide + 6, 28, 0x3C2FD6CF);
                g.fill(edges[i] - 6, 28, edges[i] + wide + 6, 29, TEAL);
            }
            g.text(font, tabName(id), edges[i], 17, here ? WHITE : tabOpen(id) ? GREY : FAINT, true);
        }
    }

    private int detailWidth() {
        return w - mapX0() - 12;
    }

    private List<FormattedCharSequence> description(String kind, String id, int width) {
        return description(Component.translatable(kind + "starseed_skies." + id + ".desc"), width);
    }

    private List<FormattedCharSequence> description(Component words, int width) {
        return font.split(words, width - 56);
    }

    /** The panel along the bottom, with the icon, name and description that a star and a slot both have. */
    private void about(GuiGraphicsExtractor g, String kind, String id, String icon) {
        about(g, Component.translatable(kind + "starseed_skies." + id), description(kind, id, detailWidth()),
                new ItemStack(ChartItems.of(icon)));
    }

    private void about(GuiGraphicsExtractor g, Component name, List<FormattedCharSequence> lines, ItemStack icon) {
        int x = mapX0() + 4, height = detailHeight(), y = h - height - 4, width = detailWidth();
        panel(g, x, y, width, height);
        g.pose().pushMatrix();
        g.pose().translate(x + 8, y + 10);
        g.pose().scale(2, 2);
        g.item(icon, 0, 0);
        g.pose().popMatrix();

        g.text(font, name, x + 48, y + 7, PEACH, true);
        for (int i = 0; i < Math.min(3, lines.size()); i++) g.text(font, lines.get(i), x + 48, y + 19 + i * 11, WHITE, true);
    }

    /** A thing in the shop: its price, what the player holds and whether a click would buy it. */
    private void detail(GuiGraphicsExtractor g, Shop.Ware ware) {
        int x = mapX0() + 4, y = h - detailHeight() - 4, text = x + 48, row = y + 53, bottom = y + detailHeight() - 13;
        Component name = ShopPage.title(ware);
        if (ware.count() > 1) name = words("many", name, ware.count());
        about(g, name, description(ShopPage.about(ware), detailWidth()), ShopPage.stack(ware));

        g.text(font, words("price"), text, row + 4, GREY, true);
        int at = text + font.width(words("price")) + 6;
        g.item(new ItemStack(ChartItems.of(Shop.STARDUST)), at, row);
        g.text(font, "x" + ware.price(), at + 19, row + 4, WHITE, true);

        int dust = dust();
        boolean can = dust >= ware.price();
        Component status = !note.isEmpty() && ware.item().equals(bought) ? Component.translatable(note)
                : can ? words("buy") : words("short_dust", ware.price() - dust);
        g.text(font, words("you_have", dust), text, bottom, GREY, true);
        g.text(font, status, x + detailWidth() - 8 - font.width(status), bottom, can ? GREY : ShopPage.SHORT, true);
    }

    /** The bottom line of the panel: what there is to do, and how to pin. */
    private void foot(GuiGraphicsExtractor g, Component status, Component hint) {
        int x = mapX0() + 4, height = detailHeight(), y = h - height - 4, bottom = y + height - 13;
        g.text(font, status, x + 48, bottom, GREY, true);
        if (!compact()) g.text(font, hint, x + detailWidth() - 8 - font.width(hint), bottom, GREY, true);
    }

    private void detail(GuiGraphicsExtractor g, Trophies.Slot slot) {
        int x = mapX0() + 4, y = h - detailHeight() - 4, text = x + 48, row = y + 53;
        about(g, "trophy.", slot.id(), slot.icon());
        boolean done = trophies.contains(slot.id());
        if (slot.target() > 1) {
            int value = done ? slot.target() : value(slot.id());
            Component progress = slot.goal() == Trophies.Goal.TRAVELLED
                    ? words("kilometres", kilometres(value), String.valueOf(slot.target() / Trophies.KILOMETRE))
                    : words("of", number(value), number(slot.target()));
            g.text(font, progress, text, row + 4, WHITE, true);
            int left = text + Math.max(font.width(progress) + 12, 100), bar = compact() ? 90 : 156;
            g.fill(left, row + 5, left + bar, row + 11, 0xFF2A2350);
            g.fill(left, row + 5, left + (int) ((long) bar * value / slot.target()), row + 11, TEAL);
        } else if (slot.reward() != null) {
            g.text(font, words("reward"), text, row + 4, GREY, true);
            g.item(new ItemStack(ChartItems.of(slot.reward())), text + font.width(words("reward")) + 6, row);
        } else if (slot.goal() == Trophies.Goal.GATE) {
            g.text(font, words("from_new_dawn"), text, row + 4, GREY, true);
        }

        Component status;
        if (waiting(slot)) status = note.isEmpty() ? words("claim_trophy") : Component.translatable(note);
        else if (done) status = words(slot.reward() == null ? "shown" : "claimed");
        else status = words("by_itself");
        foot(g, status, words("pin_slot"));
    }

    private static String number(int value) {
        return String.format(Locale.ROOT, "%,d", value);
    }

    /** Centimetres as kilometres with one decimal, rounded down so as not to say a haul is done before it is. */
    private static String kilometres(int centimetres) {
        int tenths = centimetres / (Trophies.KILOMETRE / 10);
        return tenths / 10 + "." + tenths % 10;
    }

    private void detail(GuiGraphicsExtractor g, Chart.Quest quest) {
        if (chapter == Chart.TREES) {
            treeDetail(g, quest);
            return;
        }
        if (Chart.paysForShowing(quest)) {
            showDetail(g, quest);
            return;
        }
        if (sievingMap() && !quest.keeps()) { // a find, which is handed in as a harvest is
            about(g, "quest.", quest.id(), quest.icon());
            handIn(g, quest);
            return;
        }
        int x = mapX0() + 4, y = h - detailHeight() - 4, width = detailWidth(), text = x + 48;
        about(g, "quest.", quest.id(), quest.icon());
        if (FortressWay.STARS.contains(quest.id())) fortress(g, x + width - 8, y);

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

        foot(g, status(quest), words("pin"));
    }

    /** A Nexium star: what it looks for, which stays the player's, and the stardust it pays for that. */
    private void showDetail(GuiGraphicsExtractor g, Chart.Quest quest) {
        int x = mapX0() + 4, y = h - detailHeight() - 4, text = x + 48, row = y + 53, bottom = y + detailHeight() - 13;
        about(g, "quest.", quest.id(), quest.icon());
        g.text(font, words("needs"), text, row + 4, GREY, true);
        int at = text + font.width(words("needs")) + 6;
        // A tag is shown as the star's own item, which is one of its members
        g.item(new ItemStack(ChartItems.of(quest.needs().startsWith("#") ? quest.icon() : quest.needs())), at, row);
        g.text(font, "x" + quest.count(), at + 19, row + 4, WHITE, true);
        g.text(font, words("kept"), at + 19 + font.width("x" + quest.count()) + 24, row + 4, TEAL, true);

        Component status = status(quest);
        int right = x + detailWidth() - 8 - font.width(status);
        ItemStack reward = new ItemStack(ChartItems.of(quest.reward()));
        int wide = font.width(words("reward")) + 6, paid = 19 + font.width("x" + quest.rewardCount());
        boolean labelled = text + wide + paid + 8 <= right; // a small window drops the word when the line is full
        if (labelled) g.text(font, words("reward"), text, bottom, GREY, true);
        pays(g, quest, reward, labelled ? text + wide : text, bottom - 4);
        g.text(font, status, right, bottom, GREY, true);
    }

    /** A tree's own star shows how its seed is made; its harvests are handed in. */
    private void treeDetail(GuiGraphicsExtractor g, Chart.Quest quest) {
        about(g, "quest.", quest.id(), quest.icon());
        if (Chart.grows(quest)) {
            recipe(g, quest.icon(), mapX0() + 52, h - detailHeight() - 4 + 53);
            foot(g, status(quest), words("pin"));
            return;
        }
        handIn(g, quest);
    }

    /** For a star that takes a lot of one thing: how far the inventory goes towards it, and what it pays. */
    private void handIn(GuiGraphicsExtractor g, Chart.Quest quest) {
        int x = mapX0() + 4, y = h - detailHeight() - 4, text = x + 48, row = y + 53, bottom = y + detailHeight() - 13;
        boolean done = lit.contains(quest.id());
        int held = done ? quest.count() : Math.min(quest.count(), ChartItems.held(minecraft.player.getInventory(), quest.needs()));
        Component progress = done ? words("handed_in", quest.count()) : words("short", held, quest.count());
        g.text(font, progress, text, row + 4, WHITE, true);
        int left = text + Math.max(font.width(progress) + 12, 100), bar = compact() ? 60 : 156;
        g.fill(left, row + 5, left + bar, row + 11, 0xFF2A2350);
        g.fill(left, row + 5, left + (int) ((long) bar * held / quest.count()), row + 11, TEAL);

        boolean gathering = Chart.open(quest, lit) && held < quest.count();
        ItemStack reward = new ItemStack(ChartItems.of(quest.reward()));
        if (compact()) { // too narrow for the reward and the status on one line
            pays(g, quest, reward, left + bar + 8, row);
            if (!gathering) g.text(font, status(quest), text, bottom, GREY, true);
            return;
        }
        g.text(font, words("reward"), text, bottom, GREY, true);
        pays(g, quest, reward, text + font.width(words("reward")) + 6, bottom - 4);
        Component status = gathering ? words("pin") : status(quest);
        g.text(font, status, x + detailWidth() - 8 - font.width(status), bottom, GREY, true);
    }

    /** The reward as items with their counts, and the stardust that comes with it; {@code y} is the items' top. */
    private void pays(GuiGraphicsExtractor g, Chart.Quest quest, ItemStack reward, int x, int y) {
        g.item(reward, x, y);
        g.text(font, "x" + quest.rewardCount(), x + 19, y + 4, WHITE, true);
        if (quest.stardust() == 0) return;
        int at = x + 24 + font.width("x" + quest.rewardCount());
        g.item(new ItemStack(ChartItems.of("starseed_skies:stardust")), at, y);
        g.text(font, "x" + quest.stardust(), at + 19, y + 4, WHITE, true);
    }

    /** The seed's recipe as a line of items, or where a Starseed comes from. */
    private void recipe(GuiGraphicsExtractor g, String seed, int x, int row) {
        List<String> parts = Chart.SEEDS.get(seed);
        if (parts == null) {
            g.text(font, words("starseed_from"), x, row + 4, GREY, true);
            return;
        }
        g.text(font, words("seed"), x, row + 4, GREY, true);
        int at = x + font.width(words("seed")) + 6;
        for (int i = 0; i < parts.size();) {
            int count = 1;
            while (i + count < parts.size() && parts.get(i + count).equals(parts.get(i))) count++;
            g.item(new ItemStack(ChartItems.of(parts.get(i))), at, row);
            at += 17;
            if (count > 1) {
                g.text(font, "x" + count, at + 1, row + 4, WHITE, true);
                at += font.width("x" + count) + 3;
            }
            i += count;
            if (i < parts.size() && parts.size() <= 5) { // the last tree has too many for plus signs
                g.text(font, "+", at + 2, row + 4, WHITE, true);
                at += 12;
            }
        }
        g.text(font, "=", at + 2, row + 4, WHITE, true);
        g.item(new ItemStack(ChartItems.of(seed)), at + 12, row);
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
        if (Chart.grows(quest)) {
            if (lit.contains(quest.id())) return words("grown");
            if (Chart.open(quest, lit)) return words("grows");
            return words("opens_with", words("chapter." + Chart.openedBy(quest.parent()).id()));
        }
        if (lit.contains(quest.id())) {
            if (!waiting(quest)) return words(quest.keeps() && !Chart.paysForShowing(quest) ? "shown" : "claimed");
            if (!note.isEmpty()) return Component.translatable(note);
            if (!claimed.contains(quest.id())) return words("claim");
            return words("relic_again", new ItemStack(ChartItems.of(quest.relic())).getHoverName());
        }
        if (!Chart.open(quest, lit)) {
            // A Nexium star that waits for a chapter rather than for a star of its own map says which
            Chart.Chapter opens = Chart.paysForShowing(quest) && here(quest.parent()) == null ? Chart.openedBy(quest.parent()) : null;
            return opens == null ? words("locked") : words("opens_with", words("chapter." + opens.id()));
        }
        if (quest.needs() == null) return words("light");
        int held = ChartItems.held(minecraft.player.getInventory(), quest.needs());
        if (held < quest.count()) return words("short", held, quest.count());
        return words(Chart.paysForShowing(quest) ? "show_one" : quest.keeps() ? "show" : "hand_in");
    }
}
