package net.starseed.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import net.starseed.resource.MeshTier;
import net.starseed.resource.SieveTable;
import org.junit.jupiter.api.Test;

class SievingTest {
    private static final List<Chart.Chapter> MAPS = List.of(Chart.SIEVING, Chart.DEEP_SIEVING);
    private static final List<Chart.Quest> STARS = MAPS.stream().flatMap(map -> map.quests().stream()).toList();

    /** The middle of each wheel, the block it stands for and what that block holds. */
    private static final Map<String, String> BLOCKS = Map.of("sift_gravel", "minecraft:gravel", "sift_sand", "minecraft:sand",
            "sift_dirt", "minecraft:dirt", "sift_clay", "minecraft:clay", "sift_soulsand", "minecraft:soul_sand",
            "sift_soulsoil", "minecraft:soul_soil");
    private static final Map<String, List<SieveTable.Drop>> TABLES = Map.of("sift_gravel", SieveTable.GRAVEL, "sift_sand",
            SieveTable.SAND, "sift_dirt", SieveTable.DIRT, "sift_clay", SieveTable.CLAY, "sift_soulsand", SieveTable.SOUL_SAND,
            "sift_soulsoil", SieveTable.SOUL_SOIL);

    @Test
    void everyFindHasItsStarOnItsOwnWheel() {
        TABLES.forEach((hub, table) -> {
            List<Chart.Quest> finds = STARS.stream().filter(quest -> hub.equals(quest.parent()) && !quest.keeps()).toList();
            assertEquals(table.stream().map(SieveTable.Drop::item).toList(), finds.stream().map(Chart.Quest::needs).toList(), hub);
            assertEquals(BLOCKS.get(hub), Chart.find(hub).needs(), hub);
            for (Chart.Quest find : finds) {
                assertEquals(BLOCKS.get(hub), find.reward(), find.id() + " pays what it was sifted from");
                assertTrue(find.count() > 0 && find.rewardCount() > 0, find.id());
            }
        });
        assertEquals(37, Chart.SIEVING.quests().size());
        assertEquals(26, Chart.DEEP_SIEVING.quests().size());
    }

    /** The middles of the wheels and the row of tools only look, and both maps are open from the start. */
    @Test
    void theHubsAndToolsAreOnlyShown() {
        assertEquals(11, Chart.SIEVING.quests().stream().filter(Chart.Quest::keeps).count());
        assertEquals(3, Chart.DEEP_SIEVING.quests().stream().filter(Chart.Quest::keeps).count());
        for (Chart.Chapter map : MAPS) assertTrue(Chart.unlocked(map, Set.of()), map.id());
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
    void theMapsFitTheScreen() {
        for (Chart.Chapter map : MAPS) {
            for (Chart.Quest a : map.quests()) {
                for (Chart.Quest b : map.quests()) {
                    if (a == b) continue;
                    assertTrue(Math.hypot((a.x() - b.x()) * 44, (a.y() - b.y()) * 36) >= 32, a.id() + " overlaps " + b.id());
                }
            }
            long wide = span(map.quests().stream().map(quest -> Math.round(quest.x() * 44)));
            long tall = span(map.quests().stream().map(quest -> Math.round(quest.y() * 36)));
            assertTrue(wide + 38 <= 500, map.id() + " is " + (wide + 38) + " wide");
            assertTrue(tall + 38 <= 224, map.id() + " is " + (tall + 38) + " tall");
        }
    }

    private static long span(Stream<Long> along) {
        var numbers = along.mapToLong(Long::longValue).summaryStatistics();
        return numbers.getMax() - numbers.getMin();
    }

    /** What a star's description says of the chances is what the sieve does. */
    @Test
    void everyStarHasANameAndTrueChances() throws IOException {
        String words = Files.readString(Path.of("src/main/resources/assets/starseed_skies/lang/en_us.json"));
        for (Chart.Chapter map : MAPS) {
            assertTrue(words.contains("\"screen.starseed_skies.chart.chapter." + map.id() + "\""), map.id() + " has no name");
        }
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
        return TABLES.get(quest.parent()).stream().filter(drop -> drop.item().equals(quest.needs())).findFirst().orElseThrow().chance();
    }
}
