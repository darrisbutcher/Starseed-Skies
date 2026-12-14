package net.starseed.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BountiesTest {
    @Test
    void everyJobCanBeFoundByItsKeyAndPaysUpToOneStack() {
        assertEquals(Bounties.JOBS.size(), Bounties.JOBS.stream().map(Bounties.Job::key).distinct().count());
        for (Bounties.Job job : Bounties.JOBS) {
            assertSame(job, Bounties.find(job.key()));
            assertTrue(job.pay() > 0 && job.pay() <= 64, job.key());
            assertTrue(job.count() > 0, job.key());
            assertTrue(job.chapter() >= 1 && job.chapter() <= Chart.CHAPTERS.size(), job.key());
        }
        assertNull(Bounties.find("minecraft:nether_star*1"));
    }

    @Test
    void theStoryOpensTheChapters() {
        assertEquals(1, Bounties.chapter(Set.of()));
        assertEquals(2, Bounties.chapter(Set.of("gate")));
        assertEquals(5, Bounties.chapter(Set.of("gate", "embergate", "currentgate", "voidgate")));
    }

    /** A board is six jobs for six different things, none from a chapter still to come, however often it is swapped. */
    @Test
    void theBoardNeverRepeatsAThingOrRunsAhead() {
        Random random = new Random(1);
        for (int chapter = 1; chapter <= Chart.CHAPTERS.size(); chapter++) {
            List<Bounties.Job> board = new ArrayList<>();
            while (board.size() < Bounties.SIZE) board.add(Bounties.pick(random::nextInt, chapter, board));
            for (int swap = 0; swap < 2000; swap++) {
                int at = random.nextInt(Bounties.SIZE);
                Bounties.Job next = Bounties.pick(random::nextInt, chapter, board);
                assertTrue(next.chapter() <= chapter, next.key() + " at chapter " + chapter);
                assertTrue(board.stream().noneMatch(job -> job.item().equals(next.item())), next.key() + " is up already");
                board.set(at, next);
            }
        }
    }

    @Test
    void laterJobsPayMore() {
        double before = 0;
        for (int chapter = 1; chapter <= Chart.CHAPTERS.size(); chapter++) {
            int now = chapter;
            double average = Bounties.JOBS.stream().filter(job -> job.chapter() == now).mapToInt(Bounties.Job::pay).average()
                    .orElseThrow();
            assertTrue(average > before, "chapter " + chapter + " pays " + average);
            before = average;
        }
    }

    /** Nothing bought in the shop, as it is or through the furnace, pays for itself on the board. */
    @Test
    void theShopCannotBeHandedBackAtAProfit() {
        Map<String, String> smelted = Map.of("minecraft:glass", "minecraft:sand");
        for (Bounties.Job job : Bounties.JOBS) {
            Shop.Ware ware = Shop.find(smelted.getOrDefault(job.item(), job.item()));
            if (ware == null) continue;
            double cost = (double) ware.price() * job.count() / ware.count();
            assertTrue(job.pay() < cost, job.key() + " pays " + job.pay() + " and costs " + cost);
        }
    }

    @Test
    void thereAreWords() throws IOException {
        String words = Files.readString(Path.of("src/main/resources/assets/starseed_skies/lang/en_us.json"));
        for (String key : List.of("chapter.bounties", "swap", "bounty_ready", "bounty_gathering", "bounty_about", "bounty_short",
                "swap_now", "swap_hint", "swap_hint_short", "filled", "filled_one")) {
            assertTrue(words.contains("\"screen.starseed_skies.chart." + key + "\""), key);
        }
    }
}
