package net.starseed.quest;

import java.util.Set;

/** The stars that show the way to a fortress, and the arithmetic of that way. */
public final class FortressWay {
    /** Fortress Fire and Three Skulls: what they ask for is only found in a fortress. */
    public static final Set<String> STARS = Set.of("blaze", "skulls");

    /**
     * How far to turn to face a spot {@code dx} blocks east and {@code dz} south, while looking along {@code yaw}: degrees clockwise, from
     * -180 up to 180. The game's yaw is 0 facing south and grows clockwise.
     */
    public static float turn(double dx, double dz, float yaw) {
        double turn = (Math.toDegrees(Math.atan2(-dx, dz)) - yaw) % 360;
        if (turn >= 180) turn -= 360;
        if (turn < -180) turn += 360;
        return (float) turn;
    }

    /** The distance over the ground, in whole blocks. Height is left out: a fortress spreads over a lot of it. */
    public static int blocks(double dx, double dz) {
        return (int) Math.round(Math.hypot(dx, dz));
    }

    private FortressWay() {}
}
