package net.starseed.boss;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import net.starseed.quest.Chart;

/**
 * What the altar takes to call the titan. The heart goes on the altar; the rest go on pedestals about it, any offering on any pedestal.
 * The heart, the nether stars and the Nexium blocks are used up. The chapter stars stay where they are. Plain Java with ids as strings.
 */
public final class Offerings {
    public static final String HEART = "starseed_skies:supernova_heart";
    public static final String NETHER_STAR = "minecraft:nether_star", NEXIUM_BLOCK = "nexium:nexium_block";
    public static final int NETHER_STARS = 4, NEXIUM_BLOCKS = 4;

    /** The star each chapter of the chart gives once every one of its stars is lit, in the order of {@link Chart#CHAPTERS}. */
    public static final List<String> STARS = Chart.CHAPTERS.stream().map(chapter -> "starseed_skies:" + chapter.id() + "_star").toList();

    /** Whether every star of the chapter at this place in {@link Chart#CHAPTERS} is among the lit ones. */
    public static boolean complete(Set<String> lit, int chapter) {
        return Chart.CHAPTERS.get(chapter).quests().stream().allMatch(quest -> lit.contains(quest.id()));
    }

    /** Where the pedestals stand, as x and z from the altar: eight in a ring about it, and five further out. */
    public static final List<int[]> PLACES = List.of(new int[] {0, -3}, new int[] {2, -2}, new int[] {3, 0}, new int[] {2, 2},
            new int[] {0, 3}, new int[] {-2, 2}, new int[] {-3, 0}, new int[] {-2, -2}, new int[] {0, -5}, new int[] {5, -2},
            new int[] {3, 4}, new int[] {-3, 4}, new int[] {-5, -2});

    /** Something not yet set out, and how many more of it. */
    public record Want(String item, int count) {}

    /** What is still to be set out, given what is on the altar (null for nothing) and on the pedestals. */
    public static List<Want> wanting(String onAltar, List<String> onPedestals) {
        List<Want> wanting = new ArrayList<>();
        if (!HEART.equals(onAltar)) wanting.add(new Want(HEART, 1));
        need(wanting, onPedestals, NETHER_STAR, NETHER_STARS);
        need(wanting, onPedestals, NEXIUM_BLOCK, NEXIUM_BLOCKS);
        for (String star : STARS) need(wanting, onPedestals, star, 1);
        return wanting;
    }

    private static void need(List<Want> wanting, List<String> on, String item, int count) {
        int short_ = count - Collections.frequency(on, item);
        if (short_ > 0) wanting.add(new Want(item, short_));
    }

    private Offerings() {}
}
