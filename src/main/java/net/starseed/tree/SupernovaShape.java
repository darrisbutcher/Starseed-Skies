package net.starseed.tree;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * The shape of the grown Supernova tree, as places relative to the seed: a two by two trunk with roots and branches, a wide crown, and the
 * heart hanging under the front of it. It is the same every time, the tree of docs/previews/supernova. Plain Java, so it is tested without
 * the game.
 */
public final class SupernovaShape {
    public record At(int x, int y, int z) {}

    public static final At HEART = new At(4, 7, 4);
    /** What the heart hangs from, from just above it to the crown. */
    private static final List<At> STEM = List.of(new At(4, 8, 4), new At(4, 9, 4));
    public static final List<At> LOGS = logs();
    public static final List<At> LEAVES = leaves();

    /** The places that have to be free for the seed to grow: the wood, the heart and its stem. Other leaves fill what room there is. */
    public static List<At> needed() {
        List<At> needed = new ArrayList<>(LOGS);
        needed.add(HEART);
        needed.addAll(STEM);
        return needed;
    }

    private static List<At> logs() {
        List<At> logs = new ArrayList<>();
        for (int y = 0; y <= 9; y++) {
            for (int x = 0; x <= 1; x++) {
                for (int z = 0; z <= 1; z++) logs.add(new At(x, y, z));
            }
        }
        for (int[] at : new int[][] {
                {-1, 0, 0}, {0, 0, 2}, {2, 0, 1}, {1, 0, -1}, {-1, 1, 1}, {2, 1, 0}, // roots
                {-1, 8, 0}, {-2, 9, 0}, {-3, 10, 0}, {2, 8, 1}, {3, 9, 1}, {4, 10, 1}, // branches
                {0, 9, -1}, {0, 10, -2}, {1, 9, 2}, {1, 10, 3}}) {
            logs.add(new At(at[0], at[1], at[2]));
        }
        return List.copyOf(logs);
    }

    private static List<At> leaves() {
        Set<At> leaves = new LinkedHashSet<>();
        Random random = new Random(29);
        for (int x = -7; x <= 8; x++) {
            for (int z = -7; z <= 8; z++) {
                for (int y = 8; y <= 17; y++) {
                    double dx = (x - 0.5) / 6.4, dy = (y - 12) / 4.6, dz = (z - 0.5) / 6.4;
                    if (dx * dx + dy * dy + dz * dz > 1.0 + random.nextDouble() * 0.16 - 0.1) continue;
                    if (y == 8 && random.nextInt(3) == 0) continue; // a ragged underside
                    leaves.add(new At(x, y, z));
                }
            }
        }
        leaves.addAll(STEM);
        leaves.removeAll(LOGS);
        return List.copyOf(leaves);
    }

    private SupernovaShape() {}
}
