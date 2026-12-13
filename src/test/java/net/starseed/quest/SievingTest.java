package net.starseed.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.starseed.resource.MeshTier;
import net.starseed.resource.SieveTable;
import org.junit.jupiter.api.Test;

class SievingTest {
    private static final List<Chart.Quest> STARS = Chart.SIEVING.quests();

    @Test
    void everyFindHasItsStarOnItsOwnWheel() {
        for (String[] wheel : new String[][] {{"sift_gravel", "minecraft:gravel"}, {"sift_dirt", "minecraft:dirt"}}) {
            List<SieveTable.Drop> table = wheel[0].equals("sift_gravel") ? SieveTable.GRAVEL : SieveTable.DIRT;
            List<Chart.Quest> finds = STARS.stream().filter(quest -> wheel[0].equals(quest.parent()) && !quest.keeps()).toList();
            assertEquals(table.stream().map(SieveTable.Drop::item).toList(), finds.stream().map(Chart.Quest::needs).toList(), wheel[0]);
            for (Chart.Quest find : finds) {
                assertEquals(wheel[1], find.reward(), find.id() + " pays what it was sifted from");
                assertTrue(find.count() > 0 && find.rewardCount() > 0, find.id());
            }
        }
        assertEquals(30, STARS.size());
    }

    /** The hubs and the row of tools only look, and the map is open from the start. */
    @Test
    void theHubsAndToolsAreOnlyShown() {
        assertEquals(10, STARS.stream().filter(Chart.Quest::keeps).count());
        assertTrue(Chart.unlocked(Chart.SIEVING, Set.of()));
        assertEquals("sift_sieve", Chart.find("sift_autosieve").parent(), "the Auto Sieve does not wait for a diamond mesh");
    }

    @Test
    void theRarestFindsBringStardust() {
        for (Chart.Quest quest : STARS) {
            if (quest.keeps()) continue;
            assertEquals(chance(quest) <= 0.03 ? 2 : 0, quest.stardust(), quest.id());
        }
    }

    @Test
    void everyStarCanBeReachedAndHasAnIdOfItsOwn() {
        Set<String> lit = new HashSet<>();
        for (int pass = 0; pass < STARS.size(); pass++) {
            for (Chart.Quest quest : STARS) {
                if (Chart.open(quest, lit)) lit.add(quest.id());
            }
        }
        assertEquals(STARS.size(), lit.size());
        for (Chart.Quest quest : STARS) assertEquals(quest, Chart.find(quest.id()), "another map has " + quest.id());
    }

    /** As the story's maps: no star on another, and nothing to drag at the chart's own size, where there are 500 by 224 units. */
    @Test
    void theMapFitsTheScreen() {
        for (Chart.Quest a : STARS) {
            for (Chart.Quest b : STARS) {
                if (a != b) assertTrue(Math.hypot((a.x() - b.x()) * 44, (a.y() - b.y()) * 36) >= 32, a.id() + " overlaps " + b.id());
            }
        }
        long wide = STARS.stream().mapToLong(q -> Math.round(q.x() * 44)).max().orElseThrow()
                - STARS.stream().mapToLong(q -> Math.round(q.x() * 44)).min().orElseThrow();
        long tall = STARS.stream().mapToLong(q -> Math.round(q.y() * 36)).max().orElseThrow()
                - STARS.stream().mapToLong(q -> Math.round(q.y() * 36)).min().orElseThrow();
        assertTrue(wide + 38 <= 500, wide + 38 + " wide");
        assertTrue(tall + 38 <= 224, tall + 38 + " tall");
    }

    /** What a star's description says of the chances is what the sieve does. */
    @Test
    void everyStarHasANameAndTrueChances() throws IOException {
        String words = Files.readString(Path.of("src/main/resources/assets/starseed_skies/lang/en_us.json"));
        for (Chart.Quest quest : STARS) {
            assertTrue(words.contains("\"quest.starseed_skies." + quest.id() + "\""), quest.id() + " has no name");
            String key = "\"quest.starseed_skies." + quest.id() + ".desc\"";
            assertTrue(words.contains(key), quest.id() + " has no description");
            if (quest.keeps()) continue;
            String line = words.substring(words.indexOf(key), words.indexOf('\n', words.indexOf(key)));
            long string = Math.round(chance(quest) * 100);
            double diamond = chance(quest) * MeshTier.DIAMOND.strength;
            assertTrue(line.contains(" " + string + " in 100 with string"), line);
            assertTrue(line.contains(diamond >= 1 ? "every time with diamond" : Math.round(diamond * 100) + " in 100 with diamond"), line);
        }
    }

    private static double chance(Chart.Quest quest) {
        List<SieveTable.Drop> table = quest.parent().equals("sift_gravel") ? SieveTable.GRAVEL : SieveTable.DIRT;
        return table.stream().filter(drop -> drop.item().equals(quest.needs())).findFirst().orElseThrow().chance();
    }
}
