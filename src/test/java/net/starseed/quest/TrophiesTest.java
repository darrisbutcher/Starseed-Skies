package net.starseed.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TrophiesTest {
    @Test
    void theWallIsThreeRowsOfFiveWithNothingSharingAPlace() {
        Set<String> places = new HashSet<>();
        for (Trophies.Slot slot : Trophies.SLOTS) {
            assertTrue(slot.column() >= 0 && slot.column() < 5 && slot.row() >= 0 && slot.row() < Trophies.ROWS.size(), slot.id());
            places.add(slot.column() + " " + slot.row());
        }
        assertEquals(15, Trophies.SLOTS.size());
        assertEquals(15, places.size());
    }

    /** A slot can be pinned like a star, so no slot may share a star's id. */
    @Test
    void slotsHaveIdsOfTheirOwn() {
        Set<String> ids = new HashSet<>();
        for (Trophies.Slot slot : Trophies.SLOTS) {
            assertTrue(ids.add(slot.id()), "twice: " + slot.id());
            assertNull(Chart.find(slot.id()), "also a star: " + slot.id());
        }
    }

    @Test
    void theTopRowIsTheFiveGates() {
        List<Trophies.Slot> gates = Trophies.SLOTS.stream().filter(slot -> slot.row() == 0).toList();
        for (int chapter = 0; chapter < Chart.CHAPTERS.size(); chapter++) {
            Trophies.Slot slot = gates.get(chapter);
            Chart.Quest star = Chart.find(slot.gate());
            assertNotNull(star, slot.id());
            assertTrue(Chart.CHAPTERS.get(chapter).quests().contains(star), slot.id() + " watches another chapter");
        }
        // The last star hands its own trophy out; the four before are claimed on the wall
        assertNull(gates.get(4).reward());
        assertEquals(Chart.find(Chart.LAST).reward(), gates.get(4).icon());
        for (Trophies.Slot slot : gates.subList(0, 4)) assertNotNull(slot.reward(), slot.id());
    }

    @Test
    void everyTargetCanBeReached() {
        for (Trophies.Slot slot : Trophies.SLOTS) assertTrue(slot.target() > 0, slot.id());
        assertEquals(7, Trophies.ORCHARD.size());
        assertEquals(Trophies.FARMS.size(), new HashSet<>(Trophies.FARMS).size());
        Trophies.Slot farmhand = Trophies.find("farmhand");
        // Some farms need creatures a Starseed world never has, so this asks for far fewer than there are
        assertTrue(farmhand.target() <= Trophies.FARMS.size() / 2);
    }
}
