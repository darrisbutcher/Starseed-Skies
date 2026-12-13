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

    /** Nothing else gives these, and Nexium's gourd, bamboo and moss farms are built from them. */
    @Test
    void sievingSometimesTurnsUpWhatTheSkyHasNone() {
        List<String> gravel = SieveTable.GRAVEL.stream().map(SieveTable.Drop::item).toList();
        List<String> dirt = SieveTable.DIRT.stream().map(SieveTable.Drop::item).toList();
        assertTrue(gravel.containsAll(List.of("minecraft:clay_ball", "minecraft:amethyst_shard", "minecraft:kelp")), gravel.toString());
        assertTrue(dirt.containsAll(List.of("minecraft:cactus", "minecraft:bamboo", "minecraft:moss_block")), dirt.toString());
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
        for (List<SieveTable.Drop> table : List.of(SieveTable.GRAVEL, SieveTable.DIRT)) {
            for (SieveTable.Drop drop : table) assertTrue(drop.chance() > 0 && drop.chance() <= 1, drop.item());
        }
    }
}
