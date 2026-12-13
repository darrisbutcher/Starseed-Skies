package net.starseed.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Where the rocks of the void Nether are, and what each is made of. Plain Java with ids as strings, so it is tested without the game.
 *
 * <p>Every block comes from the world's seed and its own place alone, so a rock that lies across several chunks comes out whole.
 */
public final class NetherRocks {
    /** The island a portal lands on: in the middle of the Nether, its top layer at this height. */
    public static final int HOME_TOP = 63, HOME_RADIUS = 12;
    /** One rock at most in each square of this many blocks, and none nearer the middle than the clearing. */
    public static final int CELL = 40, CLEARING = 32;
    public static final double CHANCE = 0.7;

    public enum Kind {
        QUARTZ("minecraft:netherrack", "minecraft:nether_quartz_ore", 0.08),
        GOLD("minecraft:netherrack", "minecraft:nether_gold_ore", 0.08),
        SOUL("minecraft:soul_sand", "minecraft:glowstone", 0.15),
        DARK("minecraft:blackstone", "minecraft:ancient_debris", 0.02);

        public final String body, speck;
        public final double chance;

        Kind(String body, String speck, double chance) {
            this.body = body;
            this.speck = speck;
            this.chance = chance;
        }
    }

    /** A lump around ({@code x}, {@code y}, {@code z}), its flat top at {@code y}. */
    public record Rock(Kind kind, int x, int y, int z, int radius) {}

    public record Block(int x, int y, int z, String id) {}

    /** The rock of one cell, or null. */
    public static Rock rock(long seed, int cellX, int cellZ) {
        Random random = new Random(mix(seed, cellX, 0, cellZ));
        if (random.nextDouble() >= CHANCE) return null;
        double which = random.nextDouble();
        Kind kind = which < 0.35 ? Kind.QUARTZ : which < 0.60 ? Kind.GOLD : which < 0.85 ? Kind.SOUL : Kind.DARK;
        int radius = 3 + random.nextInt(4);
        int x = cellX * CELL + radius + random.nextInt(CELL - 2 * radius);
        int z = cellZ * CELL + radius + random.nextInt(CELL - 2 * radius);
        if (Math.hypot(x, z) < CLEARING + radius) return null;
        return new Rock(kind, x, 34 + random.nextInt(64), z, radius);
    }

    /** Everything solid in one chunk: the arrival island and the drifting rocks, without the wart and glowstone on top of the island. */
    public static List<Block> chunk(long seed, int chunkX, int chunkZ) {
        List<Block> blocks = new ArrayList<>();
        int minX = chunkX * 16, minZ = chunkZ * 16;
        for (int cellX = Math.floorDiv(minX, CELL) - 1; cellX <= Math.floorDiv(minX + 15, CELL) + 1; cellX++) {
            for (int cellZ = Math.floorDiv(minZ, CELL) - 1; cellZ <= Math.floorDiv(minZ + 15, CELL) + 1; cellZ++) {
                Rock rock = rock(seed, cellX, cellZ);
                if (rock != null) lump(blocks, seed, rock, minX, minZ);
            }
        }
        home(blocks, seed, minX, minZ);
        return blocks;
    }

    private static void lump(List<Block> blocks, long seed, Rock rock, int minX, int minZ) {
        int r = rock.radius();
        for (int x = Math.max(minX, rock.x() - r); x <= Math.min(minX + 15, rock.x() + r); x++) {
            for (int z = Math.max(minZ, rock.z() - r); z <= Math.min(minZ + 15, rock.z() + r); z++) {
                for (int y = rock.y() - r; y <= rock.y(); y++) {
                    int dx = x - rock.x(), dy = y - rock.y(), dz = z - rock.z();
                    if (Math.sqrt(dx * dx + dy * dy * 1.6 + dz * dz) > r + noise(seed, x, y, z) * 0.6 - 0.3) continue;
                    boolean speck = noise(~seed, x, y, z) < rock.kind().chance;
                    blocks.add(new Block(x, y, z, speck ? rock.kind().speck : rock.kind().body));
                }
            }
        }
    }

    /** The arrival island. West of the middle is left bare for the portal; soul sand with wart lies to the east. */
    private static void home(List<Block> blocks, long seed, int minX, int minZ) {
        for (int x = Math.max(minX, -HOME_RADIUS); x <= Math.min(minX + 15, HOME_RADIUS); x++) {
            for (int z = Math.max(minZ, -HOME_RADIUS); z <= Math.min(minZ + 15, HOME_RADIUS); z++) {
                double out = Math.hypot(x, z);
                if (out > HOME_RADIUS + noise(seed, x, 0, z) * 0.8 - 0.4) continue;
                int depth = (int) Math.round(2 + (HOME_RADIUS - out) * 0.6 + noise(seed, x, 1, z) * 2);
                for (int y = HOME_TOP - depth; y <= HOME_TOP; y++) {
                    String id = "minecraft:netherrack";
                    if (y == HOME_TOP && soulPatch(x, z)) id = "minecraft:soul_sand";
                    else if (y == HOME_TOP && magma(x, z)) id = "minecraft:magma_block";
                    else if (y < HOME_TOP && noise(~seed, x, y, z) < 0.05) id = "minecraft:nether_quartz_ore";
                    blocks.add(new Block(x, y, z, id));
                }
            }
        }
    }

    public static boolean soulPatch(int x, int z) {
        return x >= 3 && x <= 6 && z >= -2 && z <= 2;
    }

    private static boolean magma(int x, int z) {
        return z == 7 && (x == -1 || x == 0);
    }

    /** What stands on the island: wart on the soul sand and a pile of glowstone to the north. */
    public static List<Block> homeDecorations() {
        List<Block> blocks = new ArrayList<>();
        for (int[] p : new int[][] {{3, -1}, {3, 1}, {4, 0}, {5, -1}, {5, 1}, {6, 0}}) {
            blocks.add(new Block(p[0], HOME_TOP + 1, p[1], "minecraft:nether_wart"));
        }
        for (int[] p : new int[][] {{-2, -7}, {-1, -7}, {-1, -8}}) {
            blocks.add(new Block(p[0], HOME_TOP + 1, p[1], "minecraft:glowstone"));
        }
        return blocks;
    }

    /** A number from 0 (included) to 1 that is always the same for this seed and place. */
    private static double noise(long seed, int x, int y, int z) {
        return (mix(seed, x, y, z) >>> 11) * 0x1.0p-53;
    }

    private static long mix(long seed, int x, int y, int z) {
        long h = seed;
        for (int part : new int[] {x, y, z}) {
            h += 0x9E3779B97F4A7C15L + part;
            h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
            h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
            h ^= h >>> 31;
        }
        return h;
    }

    private NetherRocks() {}
}
