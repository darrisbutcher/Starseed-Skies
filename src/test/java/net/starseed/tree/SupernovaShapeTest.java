package net.starseed.tree;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;

class SupernovaShapeTest {
    @Test
    void noPlaceHoldsTwoThings() {
        List<SupernovaShape.At> all = new ArrayList<>(SupernovaShape.LOGS);
        all.addAll(SupernovaShape.LEAVES);
        all.add(SupernovaShape.HEART);
        assertEquals(all.size(), new HashSet<>(all).size());
    }

    @Test
    void theHeartHangsFromTheCrown() {
        SupernovaShape.At heart = SupernovaShape.HEART;
        // Two leaves of stem above it, and the crown above those
        for (int up = 1; up <= 3; up++) {
            assertTrue(SupernovaShape.LEAVES.contains(new SupernovaShape.At(heart.x(), heart.y() + up, heart.z())), up + " above");
        }
        assertFalse(SupernovaShape.LEAVES.contains(new SupernovaShape.At(heart.x(), heart.y() - 1, heart.z())), "nothing below");
    }

    @Test
    void theTrunkStandsWhereTheSeedWas() {
        assertTrue(SupernovaShape.LOGS.contains(new SupernovaShape.At(0, 0, 0)));
        assertTrue(SupernovaShape.needed().contains(SupernovaShape.HEART), "no room for the heart, no tree");
        assertTrue(SupernovaShape.LEAVES.size() > 400, "a great crown: " + SupernovaShape.LEAVES.size());
    }
}
