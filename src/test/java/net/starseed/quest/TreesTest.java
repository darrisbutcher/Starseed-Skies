package net.starseed.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

class TreesTest {
    private static final List<Chart.Quest> STARS = Chart.TREES.quests();

    @Test
    void sevenTreesHaveThreeHarvestsAndTheLastHasNone() {
        assertEquals(29, STARS.size());
        assertEquals(8, STARS.stream().filter(Chart::grows).count());
        for (Chart.Quest quest : STARS) {
            if (Chart.grows(quest)) {
                assertNull(quest.needs(), quest.id());
                assertEquals(0, quest.count(), quest.id());
            } else {
                assertNotNull(quest.needs(), quest.id());
                assertTrue(quest.count() > 0 && quest.rewardCount() > 0 && !quest.keeps(), quest.id());
            }
        }
    }

    /** Progress and pins go by id, so none may be shared with a story star or a trophy slot. */
    @Test
    void treeStarsHaveIdsOfTheirOwn() {
        Set<String> ids = new HashSet<>();
        for (Chart.Chapter map : Chart.MAPS) {
            for (Chart.Quest quest : map.quests()) assertTrue(ids.add(quest.id()), "twice: " + quest.id());
        }
        for (Trophies.Slot slot : Trophies.SLOTS) assertTrue(!ids.contains(slot.id()), "also a slot: " + slot.id());
    }

    /** Each column opens with a chapter, and each harvest follows the one below it. */
    @Test
    void columnsOpenWithTheChapterThatBringsTheirTree() {
        for (Chart.Quest quest : STARS) {
            if (!Chart.grows(quest)) {
                Chart.Quest below = Chart.find(quest.parent());
                assertEquals(quest.x(), below.x(), quest.id());
                assertEquals(quest.y(), below.y() - 1, quest.id());
            } else if (quest.parent() != null) {
                assertNotNull(Chart.openedBy(quest.parent()), quest.id() + " waits for a star that opens nothing");
            }
        }
        assertEquals("ember", Chart.openedBy(Chart.find("grow_ironbloom").parent()).id());
        assertEquals("void", Chart.openedBy(Chart.find("grow_diamondbloom").parent()).id());
        assertEquals("supernova", Chart.openedBy(Chart.find("grow_supernova").parent()).id());
    }

    /** At 60 units a column and 44 a row, with the names under them, the trees fit the 500 by 224 map without dragging. */
    @Test
    void theTreesFitTheScreen() {
        double wide = STARS.stream().mapToDouble(Chart.Quest::x).max().orElseThrow() * 60 + 38;
        double tall = -STARS.stream().mapToDouble(Chart.Quest::y).min().orElseThrow() * 44 + 38 + 12;
        assertTrue(wide <= 500, wide + " wide");
        assertTrue(tall <= 224, tall + " tall");
    }

    @Test
    void everySeedTreeButTheFirstHasItsRecipe() {
        for (Chart.Quest quest : STARS) {
            if (!Chart.grows(quest)) continue;
            assertEquals(!quest.id().equals("grow_starwood"), Chart.SEEDS.containsKey(quest.icon()), quest.id());
        }
    }

    @Test
    void everyTreeStarHasAName() throws IOException {
        String words = Files.readString(Path.of("src/main/resources/assets/starseed_skies/lang/en_us.json"));
        for (Chart.Quest quest : STARS) {
            assertTrue(words.contains("\"quest.starseed_skies." + quest.id() + "\""), quest.id() + " has no name");
            assertTrue(words.contains("\"quest.starseed_skies." + quest.id() + ".desc\""), quest.id() + " has no description");
            if (!Chart.grows(quest)) continue;
            String column = quest.id().substring("grow_".length());
            assertTrue(words.contains("\"screen.starseed_skies.chart.tree." + column + "\""), column + " has no column name");
        }
    }
}
