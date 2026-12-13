package net.starseed.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ChartTest {
    @Test
    void everyStarCanBeReached() {
        Set<String> lit = new HashSet<>();
        for (int pass = 0; pass < Chart.DRIFTWOOD.size(); pass++) {
            for (Chart.Quest quest : Chart.DRIFTWOOD) {
                if (Chart.open(quest, lit)) lit.add(quest.id());
            }
        }
        // A missing parent or a loop would leave a star dark; a repeated id would leave the set short
        assertEquals(Chart.DRIFTWOOD.size(), lit.size());
    }

    @Test
    void starsDoNotOverlap() {
        for (Chart.Quest a : Chart.DRIFTWOOD) {
            for (Chart.Quest b : Chart.DRIFTWOOD) {
                if (a == b) continue;
                double apart = Math.hypot((a.x() - b.x()) * 44, (a.y() - b.y()) * 36);
                assertTrue(apart >= 32, a.id() + " overlaps " + b.id());
            }
        }
    }

    @Test
    void countsMakeSense() {
        for (Chart.Quest quest : Chart.DRIFTWOOD) {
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

    @Test
    void everyStarHasAName() throws IOException {
        String words = Files.readString(Path.of("src/main/resources/assets/starseed_skies/lang/en_us.json"));
        for (Chart.Quest quest : Chart.DRIFTWOOD) {
            assertTrue(words.contains("\"quest.starseed_skies." + quest.id() + "\""), quest.id() + " has no name");
            assertTrue(words.contains("\"quest.starseed_skies." + quest.id() + ".desc\""), quest.id() + " has no description");
        }
        assertNotNull(Chart.find("start"));
    }
}
