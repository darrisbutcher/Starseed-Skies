package net.starseed.boss;

import java.util.ArrayList;
import java.util.List;

/**
 * The titan's arena, as drawn in docs/previews/titan: a ring of rock with a broken wall round its edge, rings of light set in the floor,
 * four standing stones to hide behind and loose rocks drifting about it. The floor's blocks are at y = -1, so that one stands at 0.
 * Plain Java, so it is tested without the game. It comes out the same every time.
 */
public final class ArenaShape {
    public enum Piece { ROCK, WALL, RING, CRYSTAL }

    public record Cube(int x, int y, int z, Piece piece) {}

    public static final int RADIUS = 17;
    /** Everything is within this far of the middle, along x and z, and between these heights. */
    public static final int REACH = 26, LOWEST = -14, HIGHEST = 12;
    /** Where the players arrive and where the titan stands, as x and z from the middle. */
    public static final double ARRIVE_X = 0.5, ARRIVE_Z = 12.5, TITAN_X = 0.5, TITAN_Z = -4.5;

    public static List<Cube> cubes() {
        List<Cube> cubes = new ArrayList<>();
        for (int x = -RADIUS - 1; x <= RADIUS; x++) {
            for (int z = -RADIUS - 1; z <= RADIUS; z++) {
                floor(cubes, x, z);
            }
        }
        for (int sx = -1; sx <= 1; sx += 2) { // the standing stones
            for (int sz = -1; sz <= 1; sz += 2) {
                int px = sx * 8 - 1, pz = sz * 8 - 1, high = sx == sz ? 5 : 4;
                for (int x = px; x < px + 2; x++) {
                    for (int z = pz; z < pz + 2; z++) {
                        for (int y = 0; y < high - (x == px && z == pz ? 1 : 0); y++) cubes.add(new Cube(x, y, z, Piece.WALL));
                    }
                }
                cubes.add(new Cube(px + 1, high, pz + 1, Piece.CRYSTAL));
                cubes.add(new Cube(px + 1, high + 1, pz + 1, Piece.CRYSTAL));
            }
        }
        double[][] drifting = {{-22, 3, 4, 2.4}, {-19, -2, 16, 1.5}, {3, 5, -23, 2.0}, {17, 2, -15, 1.6}, {22, -3, 2, 2.2},
                {-20, 2, -7, 1.4}, {14, -2, 15, 1.8}};
        for (double[] rock : drifting) {
            int size = (int) Math.ceil(rock[3]);
            for (int x = -size; x <= size; x++) {
                for (int y = -size; y <= size; y++) {
                    for (int z = -size; z <= size; z++) {
                        if (Math.sqrt(x * x + y * y * 1.8 + z * z) > rock[3] * (0.6 + hash(x, y, z, 75) * 0.6)) continue;
                        cubes.add(new Cube((int) rock[0] + x, (int) rock[1] + y, (int) rock[2] + z,
                                hash(x, y, z, 76) < 0.06 ? Piece.CRYSTAL : Piece.WALL));
                    }
                }
            }
        }
        return cubes;
    }

    /** The column of the platform at x, z: the floor block, the rock under it and whatever of the wall stands on it. */
    private static void floor(List<Cube> cubes, int x, int z) {
        double cx = x + 0.5, cz = z + 0.5, out = Math.hypot(cx, cz), turn = Math.atan2(cz, cx);
        if (out > RADIUS + noise(turn * 4, 0, 0, 71) * 1.4 - 0.7) return;
        boolean ring = Math.abs(out - 6) < 0.55 || Math.abs(out - 11.5) < 0.55 && Math.floorMod((int) Math.floor(turn * 8), 3) != 0;
        boolean spoke = out > 6 && out < 8.6 && Math.abs(Math.sin(turn * 4)) * out < 0.6;
        cubes.add(new Cube(x, -1, z, ring || spoke ? Piece.RING : Piece.ROCK));
        int under = 1 + (int) ((RADIUS - out) * 0.5 * (0.35 + noise(x * 0.25, 0, z * 0.25, 73)));
        for (int y = 2; y <= Math.min(-LOWEST, under + 1); y++) cubes.add(new Cube(x, -y, z, Piece.ROCK));
        if (out > RADIUS - 2.1) {
            int high = (int) Math.max(0, noise(x * 0.45, 0, z * 0.45, 74) * 6 - 1.6);
            for (int y = 0; y < high; y++) cubes.add(new Cube(x, y, z, Piece.WALL));
        }
    }

    private static double hash(int x, int y, int z, int seed) {
        int h = x * 374761393 + y * 668265263 + z * 1440662683 + seed * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0x7fffffff) / (double) 0x7fffffff;
    }

    private static double noise(double x, double y, double z, int seed) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y), iz = (int) Math.floor(z);
        double fx = x - ix, fy = y - iy, fz = z - iz;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        fz = fz * fz * (3 - 2 * fz);
        double sum = 0;
        for (int i = 0; i < 8; i++) {
            int dx = i & 1, dy = i >> 1 & 1, dz = i >> 2 & 1;
            sum += hash(ix + dx, iy + dy, iz + dz, seed) * (dx == 1 ? fx : 1 - fx) * (dy == 1 ? fy : 1 - fy) * (dz == 1 ? fz : 1 - fz);
        }
        return sum;
    }

    private ArenaShape() {}
}
