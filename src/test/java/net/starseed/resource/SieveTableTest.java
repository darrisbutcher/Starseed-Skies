package net.starseed.resource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class SieveTableTest {
    @Test
    void luckiestRollFindsEverything() {
        assertEquals(SieveTable.GRAVEL.size(), SieveTable.roll(SieveTable.GRAVEL, () -> 0.0).size());
    }

    @Test
    void unluckiestRollFindsNothing() {
        assertEquals(List.of(), SieveTable.roll(SieveTable.DIRT, () -> 0.999999));
    }

    @Test
    void everyChanceIsARealChance() {
        for (List<SieveTable.Drop> table : List.of(SieveTable.GRAVEL, SieveTable.DIRT)) {
            for (SieveTable.Drop drop : table) assertTrue(drop.chance() > 0 && drop.chance() <= 1, drop.item());
        }
    }
}
