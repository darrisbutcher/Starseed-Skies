package net.starseed.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class NetherRocksTest {
    private static final long SEED = 123456789L;

    private static Map<String, String> area(long seed, int fromChunk, int toChunk) {
        Map<String, String> blocks = new HashMap<>();
        for (int x = fromChunk; x <= toChunk; x++) {
            for (int z = fromChunk; z <= toChunk; z++) {
                for (NetherRocks.Block block : NetherRocks.chunk(seed, x, z)) {
                    assertEquals(x, block.x() >> 4, "outside its chunk");
                    assertEquals(z, block.z() >> 4, "outside its chunk");
                    blocks.put(block.x() + " " + block.y() + " " + block.z(), block.id());
                }
            }
        }
        return blocks;
    }

    /** A portal needs flat ground with room above it, and the player needs not to fall on arriving. */
    @Test
    void thereIsAlwaysBareGroundForThePortal() {
        for (long seed = 0; seed < 50; seed++) {
            Map<String, String> blocks = area(seed, -1, 0);
            for (int x = -7; x <= 1; x++) {
                for (int z = -5; z <= 5; z++) {
                    assertEquals("minecraft:netherrack", blocks.get(x + " " + NetherRocks.HOME_TOP + " " + z), seed + ": " + x + " " + z);
                    for (int up = 1; up <= 5; up++) assertTrue(!blocks.containsKey(x + " " + (NetherRocks.HOME_TOP + up) + " " + z));
                }
            }
        }
    }

    @Test
    void theWartStandsOnSoulSandAndNothingStandsInTheAir() {
        Map<String, String> blocks = area(SEED, -1, 0);
        for (NetherRocks.Block block : NetherRocks.homeDecorations()) {
            String under = blocks.get(block.x() + " " + (block.y() - 1) + " " + block.z());
            assertTrue(under != null, "nothing under the " + block.id() + " at " + block.x() + " " + block.z());
            if (block.id().equals("minecraft:nether_wart")) assertEquals("minecraft:soul_sand", under);
        }
    }

    @Test
    void theSameSeedMakesTheSameRocksWhicheverChunkComesFirst() {
        List<NetherRocks.Block> first = NetherRocks.chunk(SEED, 5, -7);
        NetherRocks.chunk(SEED, 4, -7);
        assertEquals(first, NetherRocks.chunk(SEED, 5, -7));
        assertTrue(!area(SEED, 3, 10).equals(area(SEED + 1, 3, 10)), "another seed, other rocks");
    }

    /** Every block a rock should have is in the chunks it lies across: none is cut off at a border. */
    @Test
    void rocksComeOutWhole() {
        Map<String, String> blocks = area(SEED, -12, 11);
        int whole = 0;
        for (int cellX = -3; cellX <= 2; cellX++) {
            for (int cellZ = -3; cellZ <= 2; cellZ++) {
                NetherRocks.Rock rock = NetherRocks.rock(SEED, cellX, cellZ);
                if (rock == null) continue;
                int r = rock.radius();
                // The middle of its top and the far ends of both widths, well inside its ragged edge
                for (int[] p : new int[][] {{0, 0}, {r - 1, 0}, {1 - r, 0}, {0, r - 1}, {0, 1 - r}}) {
                    assertTrue(blocks.containsKey((rock.x() + p[0]) + " " + rock.y() + " " + (rock.z() + p[1])), rock + " is cut");
                }
                whole++;
            }
        }
        assertTrue(whole > 10, "only " + whole + " rocks");
    }

    @Test
    void everyKindDriftsAndNoneByTheArrivalIsland() {
        EnumSet<NetherRocks.Kind> seen = EnumSet.noneOf(NetherRocks.Kind.class);
        List<NetherRocks.Rock> rocks = new ArrayList<>();
        for (int x = -10; x < 10; x++) {
            for (int z = -10; z < 10; z++) {
                NetherRocks.Rock rock = NetherRocks.rock(SEED, x, z);
                if (rock == null) continue;
                rocks.add(rock);
                seen.add(rock.kind());
                assertTrue(Math.hypot(rock.x(), rock.z()) >= NetherRocks.CLEARING + rock.radius(), rock + " is by the island");
                assertTrue(rock.y() >= 34 && rock.y() < 98, rock + " height");
            }
        }
        assertEquals(EnumSet.allOf(NetherRocks.Kind.class), seen);
        assertTrue(rocks.size() > 200, "a sky with " + rocks.size() + " rocks in 400 cells");
    }
}
