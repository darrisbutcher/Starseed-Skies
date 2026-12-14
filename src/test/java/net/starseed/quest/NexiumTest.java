package net.starseed.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class NexiumTest {
    private static final List<Chart.Chapter> MAPS = Chart.TABS.stream().map(Chart.Tab::chapter).toList();
    private static final List<Chart.Quest> STARS = MAPS.stream().flatMap(map -> map.quests().stream()).toList();

    @Test
    void thereAreFourMaps() {
        assertEquals(List.of("storage", "power", "farms", "gear"), MAPS.stream().map(Chart.Chapter::id).toList());
        assertEquals(List.of(42, 31, 27, 52), MAPS.stream().map(map -> map.quests().size()).toList());
        assertEquals(List.of(260, 254, 134, 510), MAPS.stream()
                .map(map -> map.quests().stream().mapToInt(Chart.Quest::rewardCount).sum()).toList());
        for (Chart.Chapter map : MAPS) assertTrue(Chart.MAPS.contains(map), map.id());
    }

    /** A star looks at one of its thing, leaves it with the player and pays stardust, and no other map's stars are like that. */
    @Test
    void everyStarShowsItsThingForStardust() {
        for (Chart.Quest quest : STARS) {
            assertTrue(quest.id().startsWith("nx_"), quest.id());
            assertTrue(Chart.paysForShowing(quest), quest.id());
            assertEquals(1, quest.count(), quest.id());
            assertTrue(Set.of(2, 4, 8, 16).contains(quest.rewardCount()), quest.id());
            assertEquals(0, quest.stardust(), quest.id());
            assertNull(quest.relic(), quest.id());
            assertEquals(quest.id().equals("nx_drawer") ? "#nexium:drawers" : quest.icon(), quest.needs(), quest.id());
        }
        for (Chart.Chapter map : Chart.MAPS) {
            if (MAPS.contains(map)) continue;
            for (Chart.Quest quest : map.quests()) assertFalse(Chart.paysForShowing(quest), quest.id());
        }
    }

    /** A star waits for the gate of the chapter before its own, or for a star of its own map, and every one can be reached. */
    @Test
    void starsOpenWithTheChapters() {
        List<String> gates = List.of("gate", "embergate", "currentgate", "voidgate");
        for (Chart.Chapter map : MAPS) {
            Set<String> here = new HashSet<>();
            for (Chart.Quest quest : map.quests()) here.add(quest.id());
            Set<String> lit = new HashSet<>(gates);
            for (boolean more = true; more;) {
                more = false;
                for (Chart.Quest quest : map.quests()) {
                    if (Chart.open(quest, lit)) more = lit.add(quest.id());
                }
            }
            for (Chart.Quest quest : map.quests()) {
                assertTrue(lit.contains(quest.id()), quest.id() + " can never be lit");
                String parent = quest.parent();
                if (parent != null && !here.contains(parent)) assertNotNull(Chart.openedBy(parent), quest.id());
            }
        }
        assertEquals(List.of(true, false, false, true), unlocked(Set.of()), "Storage and Gear are there from the start");
        assertEquals(List.of(true, true, false, true), unlocked(Set.of("gate")), "Power comes with chapter II");
        assertEquals(List.of(true, true, true, true), unlocked(Set.of("gate", "embergate")), "Farms come with chapter III");
        assertTrue(Chart.open(Chart.find("nx_drawer"), Set.of()));
        assertFalse(Chart.open(Chart.find("nx_compacting_drawer"), Set.of()), "a ladder lights one after another");
        assertFalse(Chart.open(Chart.find("nx_auto_torch_module"), Set.of("gate")), "the modules wait for the Backpack");
        assertTrue(Chart.open(Chart.find("nx_auto_torch_module"), Set.of("gate", "nx_backpack")));
    }

    private static List<Boolean> unlocked(Set<String> lit) {
        return MAPS.stream().map(map -> Chart.unlocked(map, lit)).toList();
    }

    /** The map's area is 500 by 224 units; the rows' names stand 102 units left of the first star of a row. */
    @Test
    void theMapsFitTheScreen() {
        for (Chart.Tab tab : Chart.TABS) {
            List<Chart.Quest> stars = tab.chapter().quests();
            double left = Math.min(-102, stars.stream().mapToDouble(quest -> quest.x() * 44 - 19).min().orElseThrow());
            double right = stars.stream().mapToDouble(quest -> quest.x() * 44 + 19).max().orElseThrow();
            double tall = stars.stream().mapToDouble(quest -> quest.y() * 36).max().orElseThrow()
                    - stars.stream().mapToDouble(quest -> quest.y() * 36).min().orElseThrow();
            assertTrue(right - left <= 500, tab.chapter().id() + " is " + (right - left) + " wide");
            assertTrue(tall + 38 <= 224, tab.chapter().id() + " is " + (tall + 38) + " tall");
            assertEquals(tab.rows().size() - 1, tall / 36, tab.chapter().id() + " names another number of rows");
            for (int i = 0; i < stars.size(); i++) {
                for (int j = i + 1; j < stars.size(); j++) {
                    Chart.Quest a = stars.get(i), b = stars.get(j);
                    assertTrue(Math.hypot((a.x() - b.x()) * 44, (a.y() - b.y()) * 36) >= 32, a.id() + " overlaps " + b.id());
                }
            }
        }
    }

    @Test
    void everythingHasWords() throws IOException {
        String words = Files.readString(Path.of("src/main/resources/assets/starseed_skies/lang/en_us.json"));
        for (Chart.Tab tab : Chart.TABS) {
            assertTrue(words.contains("\"screen.starseed_skies.chart.chapter." + tab.chapter().id() + "\""), tab.chapter().id());
            for (String row : tab.rows()) assertTrue(words.contains("\"screen.starseed_skies.chart.row." + row + "\""), row);
        }
        for (Chart.Quest quest : STARS) {
            assertTrue(words.contains("\"quest.starseed_skies." + quest.id() + "\""), quest.id() + " has no name");
            assertTrue(words.contains("\"quest.starseed_skies." + quest.id() + ".desc\""), quest.id() + " has no description");
        }
    }
}
