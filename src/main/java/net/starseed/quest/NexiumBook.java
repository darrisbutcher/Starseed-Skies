package net.starseed.quest;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.nexium.quest.Quests;
import net.starseed.island.SkyStart;

/**
 * Nexium has its own quest book, which pays a random Nexium item per quest. In a Starseed Skies world that would skip the skyblock's steps,
 * so its quests never finish or pay out there. Other worlds are left alone. The switch is one flag for the whole game, so it is set again
 * each time a world starts.
 */
public final class NexiumBook {
    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> Quests.setEnabled(!SkyStart.isSkies(server)));
    }

    private NexiumBook() {}
}
