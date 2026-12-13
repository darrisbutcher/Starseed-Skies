package net.starseed.dawn;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class NewDawnTest {
    @TempDir
    Path folder;

    @Test
    void aFirstWorldIsAsItAlwaysWas() {
        assertEquals(2, NewDawn.starseeds(0));
        assertEquals(12, NewDawn.boneMeal(0));
        assertEquals(8, NewDawn.bread(0));
        assertEquals(8, NewDawn.sieveClicks(0));
        assertEquals(40, NewDawn.ticks(40, 0));
    }

    @Test
    void eachDawnAddsALittle() {
        assertEquals(4, NewDawn.starseeds(1));
        assertEquals(20, NewDawn.boneMeal(1));
        assertEquals(12, NewDawn.bread(1));
        assertEquals(7, NewDawn.sieveClicks(1));
        assertEquals(35, NewDawn.ticks(40, 1));
    }

    @Test
    void theMostThereIs() {
        assertEquals(12, NewDawn.starseeds(NewDawn.MOST));
        assertEquals(52, NewDawn.boneMeal(NewDawn.MOST));
        assertEquals(28, NewDawn.bread(NewDawn.MOST));
        assertEquals(3, NewDawn.sieveClicks(NewDawn.MOST));
        assertEquals(23, NewDawn.ticks(40, NewDawn.MOST));
    }

    @Test
    void finishedWorldsAreCountedUpToFive() throws IOException {
        Path file = folder.resolve("config").resolve("dawn.txt");
        assertEquals(0, NewDawn.read(file), "no file yet");
        for (int world = 1; world <= NewDawn.MOST; world++) assertEquals(world, NewDawn.count(file));
        assertEquals(NewDawn.MOST, NewDawn.count(file), "no higher");
        assertEquals(NewDawn.MOST, NewDawn.read(file));
    }

    @Test
    void aFileThatMakesNoSenseIsNoDawn() throws IOException {
        Path file = folder.resolve("dawn.txt");
        for (String[] held : new String[][] {{"", "0"}, {"seven", "0"}, {"-3", "0"}, {"99", "5"}, {" 2 \r\n", "2"}}) {
            Files.writeString(file, held[0]);
            assertEquals(Integer.parseInt(held[1]), NewDawn.read(file), "'" + held[0] + "'");
        }
    }
}
