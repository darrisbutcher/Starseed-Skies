package net.starseed.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ChartTest {
    private static final List<Chart.Quest> ALL = Chart.CHAPTERS.stream().flatMap(chapter -> chapter.quests().stream()).toList();

    @Test
    void everyStarCanBeReached() {
        Set<String> lit = new HashSet<>();
        for (int pass = 0; pass < ALL.size(); pass++) {
            for (Chart.Quest quest : ALL) {
                if (Chart.open(quest, lit)) lit.add(quest.id());
            }
        }
        // A missing parent or a loop would leave a star dark; a repeated id would leave the set short
        assertEquals(ALL.size(), lit.size());
    }

    @Test
    void starsDoNotOverlap() {
        for (Chart.Chapter chapter : Chart.CHAPTERS) {
            for (Chart.Quest a : chapter.quests()) {
                for (Chart.Quest b : chapter.quests()) {
                    if (a == b) continue;
                    double apart = Math.hypot((a.x() - b.x()) * 44, (a.y() - b.y()) * 36);
                    assertTrue(apart >= 32, a.id() + " overlaps " + b.id());
                }
            }
        }
    }

    /** At the chart's own size the map area is 500 by 224 units, so no chapter has to be dragged about there. */
    @Test
    void everyMapFitsTheScreen() {
        for (Chart.Chapter chapter : Chart.CHAPTERS) {
            double left = chapter.quests().stream().mapToDouble(q -> q.x() * 44).min().orElseThrow();
            double right = chapter.quests().stream().mapToDouble(q -> q.x() * 44).max().orElseThrow();
            double top = chapter.quests().stream().mapToDouble(q -> q.y() * 36).min().orElseThrow();
            double bottom = chapter.quests().stream().mapToDouble(q -> q.y() * 36).max().orElseThrow();
            assertTrue(right - left + 38 <= 500, chapter.id() + " is " + (right - left + 38) + " wide");
            assertTrue(bottom - top + 38 <= 224, chapter.id() + " is " + (bottom - top + 38) + " tall");
        }
    }

    @Test
    void countsMakeSense() {
        for (Chart.Quest quest : ALL) {
            assertEquals(quest.needs() != null, quest.count() > 0, quest.id());
            assertTrue(quest.rewardCount() > 0, quest.id());
        }
    }

    @Test
    void noStarAsksForWhatCannotBeMadeAgain() {
        // The chest's bread and bone meal are all there is early on, and a star keeps what it is given
        for (Chart.Quest quest : Chart.DRIFTWOOD) {
            assertTrue(!"minecraft:bread".equals(quest.needs()) && !"minecraft:bone_meal".equals(quest.needs()), quest.id());
        }
    }

    /** Until the diamond tree grows only the gates give diamonds, so a star before it that took one could leave a player stuck. */
    @Test
    void noStarAsksForDiamondsBeforeTheirTreeCanGrow() {
        for (Chart.Chapter chapter : Chart.CHAPTERS.subList(0, 3)) {
            for (Chart.Quest quest : chapter.quests()) {
                assertTrue(quest.needs() == null || !(quest.needs().contains("diamond") || quest.needs().contains("netherite")), quest.id());
            }
        }
        // In chapter IV the tree comes first: the stars that take its nuggets, or netherite, are all behind it
        for (String id : new String[] {"diamonds", "netherite"}) assertTrue(behind(Chart.find(id), "diamondbloom"), id);
    }

    private static boolean behind(Chart.Quest quest, String earlier) {
        for (Chart.Quest at = quest; at.parent() != null; at = Chart.find(at.parent())) {
            if (at.parent().equals(earlier)) return true;
        }
        return false;
    }

    /** A farm or the Auto Sieve is hundreds of blocks of work, so the star that asks for one only looks. */
    @Test
    void theBigMachinesAreNeverTaken() {
        for (Chart.Quest quest : ALL) {
            if (quest.needs() == null || !(quest.needs().endsWith("_farm") || quest.needs().endsWith(":auto_sieve"))) continue;
            assertTrue(quest.keeps(), quest.id());
        }
    }

    /** The rows above and below the last chapter's are gear worth far more than the star: none of it is taken. */
    @Test
    void theLastChapterTakesOnlyFromItsMiddleRow() {
        for (Chart.Quest quest : Chart.SUPERNOVA) {
            if (quest.y() != 0) assertTrue(quest.keeps(), quest.id());
        }
        assertFalse(Chart.find(Chart.LAST).keeps(), "the last star takes the heart");
        assertEquals("starseed_skies:supernova_heart", Chart.find(Chart.LAST).needs());
        assertTrue(behind(Chart.find(Chart.LAST), "novaseed"), "after the seed");
    }

    @Test
    void eachLaterChapterIsOpenedByARelicFromTheOneBefore() {
        for (int i = 1; i < Chart.CHAPTERS.size(); i++) {
            Chart.Quest first = Chart.CHAPTERS.get(i).quests().getFirst();
            Chart.Quest gate = Chart.find(first.parent());
            assertTrue(Chart.CHAPTERS.get(i - 1).quests().contains(gate), first.id() + " does not follow the chapter before");
            assertEquals(gate.relic(), first.needs(), first.id() + " takes what its gate hands out");
        }
    }

    @Test
    void aRelicIsOwedOnlyFromTheClaimUntilItIsUsed() {
        Chart.Quest gate = Chart.find("gate");
        Set<String> none = Set.of();
        assertFalse(Chart.owesRelic(gate, Set.of("gate"), none), "not claimed yet");
        assertTrue(Chart.owesRelic(gate, Set.of("gate"), Set.of("gate")), "claimed and unused");
        assertFalse(Chart.owesRelic(gate, Set.of("gate", "relic"), Set.of("gate")), "used");
        assertFalse(Chart.owesRelic(Chart.find("start"), Set.of("start"), Set.of("start")), "no relic at all");
        // The Ember Gate gave nothing when some players claimed it; it owes them the relic it gives now
        Chart.Quest ember = Chart.find("embergate");
        assertTrue(Chart.owesRelic(ember, Set.of("embergate"), Set.of("embergate")), "claimed before there was a relic");
        assertFalse(Chart.owesRelic(ember, Set.of("embergate", "spark"), Set.of("embergate")), "used");
    }

    @Test
    void aChapterOpensWithItsGate() {
        Chart.Chapter ember = Chart.CHAPTERS.get(1);
        assertTrue(Chart.unlocked(Chart.CHAPTERS.getFirst(), Set.of()));
        assertFalse(Chart.unlocked(ember, Set.of()));
        assertTrue(Chart.unlocked(ember, Set.of("gate")));
        assertFalse(Chart.unlocked(Chart.CHAPTERS.get(2), Set.of("gate")));
        assertTrue(Chart.unlocked(Chart.CHAPTERS.get(2), Set.of("gate", "embergate")));
    }

    @Test
    void everyStarHasAName() throws IOException {
        String words = Files.readString(Path.of("src/main/resources/assets/starseed_skies/lang/en_us.json"));
        for (Chart.Quest quest : ALL) {
            assertTrue(words.contains("\"quest.starseed_skies." + quest.id() + "\""), quest.id() + " has no name");
            assertTrue(words.contains("\"quest.starseed_skies." + quest.id() + ".desc\""), quest.id() + " has no description");
        }
        for (Chart.Chapter chapter : Chart.CHAPTERS) {
            assertTrue(words.contains("\"screen.starseed_skies.chart.chapter." + chapter.id() + "\""), chapter.id() + " has no name");
        }
    }
}
