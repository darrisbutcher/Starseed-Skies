package net.starseed.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import net.starseed.resource.MeshTier;
import net.starseed.resource.SieveTable;
import org.junit.jupiter.api.Test;

class ShopTest {
    private static final Shop.Stall KEEPSAKES = Shop.STALLS.get(0), SUPPLIES = Shop.STALLS.get(1);
    private static final List<Shop.Ware> WARES = Shop.STALLS.stream().flatMap(stall -> stall.wares().stream()).toList();

    @Test
    void thereAreTwoTabsAndEachThingIsSoldOnce() {
        assertEquals(List.of("keepsakes", "supplies"), Shop.STALLS.stream().map(Shop.Stall::id).toList());
        assertEquals(46, KEEPSAKES.wares().size());
        assertEquals(23, SUPPLIES.wares().size());
        assertEquals(WARES.size(), WARES.stream().map(Shop.Ware::item).distinct().count());
        for (Shop.Ware ware : WARES) assertSame(ware, Shop.find(ware.item()));
        assertNull(Shop.find("minecraft:nether_star"));
    }

    @Test
    void keepsakesHaveAPriceForEachKind() {
        assertKind("_armor_trim_smithing_template", 15, 64);
        assertKind("_pottery_sherd", 23, 16);
        assertKind("music_disc_", 7, 48);
        assertEquals(64, Shop.find("minecraft:heart_of_the_sea").price());
    }

    private static void assertKind(String part, int howMany, int price) {
        List<Shop.Ware> kind = KEEPSAKES.wares().stream().filter(ware -> ware.item().contains(part)).toList();
        assertEquals(howMany, kind.size(), part);
        for (Shop.Ware ware : kind) {
            assertEquals(price, ware.price(), ware.item());
            assertEquals(1, ware.count(), ware.item());
        }
    }

    /** Stardust comes out of dirt, so nothing on sale may sift into as much stardust as it cost. */
    @Test
    void nothingPaysForItself() {
        Map<String, List<SieveTable.Drop>> sifted = Map.of("minecraft:gravel", SieveTable.GRAVEL, "minecraft:sand", SieveTable.SAND,
                "minecraft:dirt", SieveTable.DIRT, "minecraft:clay", SieveTable.CLAY, "minecraft:soul_sand", SieveTable.SOUL_SAND,
                "minecraft:soul_soil", SieveTable.SOUL_SOIL);
        for (Shop.Ware ware : WARES) {
            double back = sifted.getOrDefault(ware.item(), List.of()).stream().filter(drop -> drop.item().equals(Shop.STARDUST))
                    .mapToDouble(drop -> ware.count() * Math.min(1, drop.chance() * MeshTier.DIAMOND.strength)).sum();
            assertTrue(back < ware.price(), ware.item() + " gives " + back);
        }
    }

    /** The map beside the list is 500 by 224 units in a full window, and the longest row name takes about 66 of them. */
    @Test
    void eachTabFitsTheMap() {
        for (Shop.Stall stall : Shop.STALLS) {
            int wide = stall.wares().stream().mapToInt(Shop.Ware::column).max().orElseThrow() * stall.step() + 28;
            assertTrue(wide + 66 <= 500, stall.id() + " is " + wide + " wide");
            assertTrue(stall.rows().getLast().y() + 42 <= 224, stall.id() + " is too tall");
            assertTrue(stall.step() >= 24, stall.id());
        }
    }

    @Test
    void thereAreWords() throws IOException {
        String words = Files.readString(Path.of("src/main/resources/assets/starseed_skies/lang/en_us.json"));
        for (Shop.Stall stall : Shop.STALLS) {
            assertTrue(words.contains("\"screen.starseed_skies.chart.stall." + stall.id() + "\""), stall.id());
            for (Shop.Row row : stall.rows()) {
                if (row.name().isEmpty()) continue;
                assertTrue(words.contains("\"screen.starseed_skies.chart.shop_row." + row.name() + "\""), row.name());
            }
        }
        for (Shop.Ware ware : WARES) {
            String path = ware.item().substring(ware.item().indexOf(':') + 1);
            assertTrue(words.contains("\"shop.starseed_skies." + path + "\""), ware.item() + " has no words");
        }
    }
}
