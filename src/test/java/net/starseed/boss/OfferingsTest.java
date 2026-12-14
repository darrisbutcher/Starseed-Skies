package net.starseed.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.starseed.quest.Chart;
import org.junit.jupiter.api.Test;

class OfferingsTest {
    /** Everything the thirteen pedestals must hold. */
    private static List<String> full() {
        List<String> on = new ArrayList<>();
        for (int i = 0; i < Offerings.NETHER_STARS; i++) on.add(Offerings.NETHER_STAR);
        for (int i = 0; i < Offerings.NEXIUM_BLOCKS; i++) on.add(Offerings.NEXIUM_BLOCK);
        on.addAll(Offerings.STARS);
        return on;
    }

    @Test
    void thereIsAPedestalForEveryOfferingAndNoMore() {
        assertEquals(full().size(), Offerings.PLACES.size());
        assertEquals(Offerings.PLACES.size(), Offerings.PLACES.stream().map(at -> at[0] + "," + at[1]).distinct().count());
        assertFalse(Offerings.PLACES.stream().anyMatch(at -> at[0] == 0 && at[1] == 0), "none where the altar is");
    }

    @Test
    void theAltarIsContentWithTheHeartAndAllOfThem() {
        assertEquals(List.of(), Offerings.wanting(Offerings.HEART, full()));
    }

    @Test
    void itNamesWhatIsStillWanted() {
        List<String> on = full();
        on.remove(Offerings.NETHER_STAR);
        on.remove(Offerings.NETHER_STAR);
        on.remove("starseed_skies:void_star");
        assertEquals(List.of(new Offerings.Want(Offerings.HEART, 1), new Offerings.Want(Offerings.NETHER_STAR, 2),
                new Offerings.Want("starseed_skies:void_star", 1)), Offerings.wanting(null, on));
    }

    @Test
    void thereIsAStarForEachChapterOfTheStory() {
        assertEquals(List.of("starseed_skies:driftwood_star", "starseed_skies:ember_star", "starseed_skies:current_star",
                "starseed_skies:void_star", "starseed_skies:supernova_star"), Offerings.STARS);
    }

    @Test
    void aChaptersStarIsEarnedOnlyByAllOfIt() {
        Set<String> lit = new HashSet<>();
        Chart.CHAPTERS.get(0).quests().forEach(quest -> lit.add(quest.id()));
        assertTrue(Offerings.complete(lit, 0));
        assertFalse(Offerings.complete(lit, 1), "the next chapter's is not");
        lit.remove(Chart.CHAPTERS.get(0).quests().getLast().id());
        assertFalse(Offerings.complete(lit, 0), "one star short");
    }
}
