package net.starseed.boss;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ArenaShapeTest {
    private static final List<ArenaShape.Cube> CUBES = ArenaShape.cubes();

    private static boolean filled(double x, int y, double z) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        return CUBES.stream().anyMatch(cube -> cube.x() == bx && cube.y() == y && cube.z() == bz);
    }

    /** Floor underfoot and room to stand, out to {@code half} to each side and {@code high} up. */
    private static void standing(double x, double z, int half, int high) {
        for (int dx = -half; dx <= half; dx++) {
            for (int dz = -half; dz <= half; dz++) {
                assertTrue(filled(x + dx, -1, z + dz), "floor at " + (x + dx) + " " + (z + dz));
                for (int y = 0; y < high; y++) assertFalse(filled(x + dx, y, z + dz), "room at " + (x + dx) + " " + y + " " + (z + dz));
            }
        }
    }

    @Test
    void thePlayersArriveOnClearFloor() {
        standing(ArenaShape.ARRIVE_X, ArenaShape.ARRIVE_Z, 1, 3);
    }

    @Test
    void theTitanHasRoomToStand() {
        standing(ArenaShape.TITAN_X, ArenaShape.TITAN_Z, 2, 7);
    }

    @Test
    void nothingIsOutsideWhatIsClearedBeforeItIsBuilt() {
        for (ArenaShape.Cube cube : CUBES) {
            assertTrue(Math.abs(cube.x()) <= ArenaShape.REACH && Math.abs(cube.z()) <= ArenaShape.REACH
                    && cube.y() >= ArenaShape.LOWEST && cube.y() <= ArenaShape.HIGHEST, cube.toString());
        }
    }

    @Test
    void itComesOutTheSameEveryTime() {
        assertTrue(CUBES.equals(ArenaShape.cubes()));
    }
}
