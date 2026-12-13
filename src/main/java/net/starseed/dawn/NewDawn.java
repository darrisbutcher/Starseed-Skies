package net.starseed.dawn;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * What finishing a world gives the next one. Each finished world is one Dawn, up to {@link #MOST}; a world keeps the number it was made
 * with. Plain Java, so it is tested without the game.
 */
public final class NewDawn {
    public static final int MOST = 5;

    public static int starseeds(int dawn) {
        return 2 + 2 * dawn;
    }

    public static int boneMeal(int dawn) {
        return 12 + 8 * dawn;
    }

    public static int bread(int dawn) {
        return 8 + 4 * dawn;
    }

    public static int sieveClicks(int dawn) {
        return 8 - dawn;
    }

    /** How much faster trees and the Auto Sieve are: 0.15 for each Dawn. */
    public static double faster(int dawn) {
        return 0.15 * dawn;
    }

    /** The ticks something that normally takes {@code normal} takes. */
    public static int ticks(int normal, int dawn) {
        return (int) Math.round(normal / (1 + faster(dawn)));
    }

    /** How many worlds have been finished, as the file says. None if there is no file, or nothing sensible in it. */
    public static int read(Path file) {
        try {
            return clamp(Integer.parseInt(Files.readString(file, StandardCharsets.UTF_8).strip()));
        } catch (IOException | NumberFormatException e) {
            return 0;
        }
    }

    /** Counts one more finished world, and says how many that makes. */
    public static int count(Path file) throws IOException {
        int dawn = clamp(read(file) + 1);
        Files.createDirectories(file.toAbsolutePath().getParent());
        Files.writeString(file, dawn + "\n", StandardCharsets.UTF_8);
        return dawn;
    }

    private static int clamp(int dawn) {
        return Math.max(0, Math.min(MOST, dawn));
    }

    private NewDawn() {}
}
