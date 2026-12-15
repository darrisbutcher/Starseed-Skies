package net.starseed.resource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SieveTableTest {
    /** However many clicks a New Dawn leaves, every one of them moves the heap and the last one empties the sieve. */
    @Test
    void everyClickShowsAndTheLastOneSifts() {
        for (int total = 1; total <= 8; total++) {
            int shown = 0;
            for (int click = 1; click < total; click++) {
                int next = SieveTable.shownAfterClick(shown, total, 8);
                assertTrue(next > shown && next < 8, total + " clicks, click " + click + " shows " + next + " after " + shown);
                shown = next;
            }
            assertEquals(8, SieveTable.shownAfterClick(shown, total, 8), total + " clicks");
        }
    }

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
    void sandSometimesHidesSugarCane() {
        SieveTable.Drop cane = SieveTable.SAND.stream().filter(drop -> drop.item().equals("minecraft:sugar_cane")).findFirst()
                .orElseThrow();
        assertEquals(0.08, cane.chance());
    }

    /** Nothing else gives these, and Nexium's gourd, bamboo and moss farms are built from them. */
    @Test
    void sievingSometimesTurnsUpWhatTheSkyHasNone() {
        assertHolds(SieveTable.GRAVEL, "minecraft:amethyst_shard", "minecraft:deepslate", "minecraft:heavy_core");
        // What no structure of a sky world can give
        assertHolds(SieveTable.SAND, "minecraft:sponge", "minecraft:diamond_nautilus_armor");
        assertHolds(SieveTable.SOUL_SAND, "minecraft:breeze_rod");
        assertHolds(SieveTable.SOUL_SOIL, "minecraft:echo_shard");
        assertHolds(SieveTable.SAND, "minecraft:cactus", "minecraft:bamboo", "minecraft:kelp", "minecraft:cocoa_beans");
        assertHolds(SieveTable.DIRT, "minecraft:moss_block", "minecraft:pumpkin_seeds", "minecraft:melon_seeds");
        assertHolds(SieveTable.CLAY, "minecraft:oak_sapling", "minecraft:mangrove_propagule");
        assertHolds(SieveTable.SOUL_SOIL, "minecraft:crimson_nylium", "minecraft:warped_nylium");
    }

    private static void assertHolds(List<SieveTable.Drop> table, String... items) {
        List<String> held = table.stream().map(SieveTable.Drop::item).toList();
        assertTrue(held.containsAll(List.of(items)), held.toString());
    }

    /** Six materials, so that no find has to share one with all the others. */
    @Test
    void everyFindIsInOneMaterialOnly() {
        List<String> all = SieveTable.ALL.stream().flatMap(List::stream).map(SieveTable.Drop::item).toList();
        assertEquals(all.size(), Set.copyOf(all).size(), all.toString());
        assertEquals(6, SieveTable.ALL.size());
    }

    @Test
    void aBetterMeshFindsWhatAStringMeshMisses() {
        // A roll of 0.039 is over amethyst's two in a hundred, and under twice that
        assertTrue(!SieveTable.roll(SieveTable.GRAVEL, () -> 0.039).contains("minecraft:amethyst_shard"));
        assertTrue(SieveTable.roll(SieveTable.GRAVEL, MeshTier.DIAMOND.strength, () -> 0.039).contains("minecraft:amethyst_shard"));
        double before = 0;
        for (MeshTier tier : MeshTier.values()) {
            assertTrue(tier.strength > before, tier.getSerializedName());
            before = tier.strength;
        }
    }

    @Test
    void everyChanceIsARealChance() {
        for (List<SieveTable.Drop> table : SieveTable.ALL) {
            for (SieveTable.Drop drop : table) assertTrue(drop.chance() > 0 && drop.chance() <= 1, drop.item());
        }
    }
}
