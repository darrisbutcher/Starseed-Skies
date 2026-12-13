package net.starseed.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

class FortressWayTest {
    /** Facing south (yaw 0), the west is on the right. */
    @Test
    void turnsTheWayAPlayerWould() {
        assertEquals(0, FortressWay.turn(0, 10, 0), 0.001, "ahead");
        assertEquals(90, FortressWay.turn(-10, 0, 0), 0.001, "to the right");
        assertEquals(-90, FortressWay.turn(10, 0, 0), 0.001, "to the left");
        assertEquals(-180, FortressWay.turn(0, -10, 0), 0.001, "behind");
    }

    /** The game lets yaw run past a full turn, either way. */
    @Test
    void takesAnyYaw() {
        for (float yaw : new float[] {180, -180, 540, -900}) assertEquals(0, FortressWay.turn(0, -10, yaw), 0.001, "facing north at " + yaw);
        assertEquals(-135, FortressWay.turn(10, -10, 360), 0.001, "facing south after a whole turn, the north east is behind, to the left");
    }

    @Test
    void measuresOverTheGround() {
        assertEquals(500, FortressWay.blocks(300, -400));
        assertEquals(1, FortressWay.blocks(1, 1));
    }

    @Test
    void everyStarThatShowsTheWayExists() {
        for (String id : FortressWay.STARS) assertNotNull(Chart.find(id), id);
    }
}
