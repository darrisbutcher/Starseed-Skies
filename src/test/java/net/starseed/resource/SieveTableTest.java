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

    /** There is none in the world otherwise, and Nexium's filters and patterns need it. */
    @Test
    void dirtSometimesHidesSugarCane() {
        SieveTable.Drop cane = SieveTable.DIRT.stream().filter(drop -> drop.item().equals("minecraft:sugar_cane")).findFirst()
                .orElseThrow();
        assertEquals(0.03, cane.chance());
    }

    @Test
    void everyChanceIsARealChance() {
        for (List<SieveTable.Drop> table : List.of(SieveTable.GRAVEL, SieveTable.DIRT)) {
            for (SieveTable.Drop drop : table) assertTrue(drop.chance() > 0 && drop.chance() <= 1, drop.item());
        }
    }
}
