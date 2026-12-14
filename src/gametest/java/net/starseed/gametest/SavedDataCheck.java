package net.starseed.gametest;

import java.util.List;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.impl.attachment.AttachmentRegistryImpl;
import net.starseed.StarseedSkies;

/**
 * Looks, as a server starts and before anyone can join it, for what the mod saves on a player. Fabric throws away saved data whose
 * kind it has not heard of yet, so a kind registered later is lost when the player file is read.
 */
public class SavedDataCheck implements ModInitializer {
    private static final List<String> KINDS = List.of("stars_lit", "stars_claimed", "trophies_lit", "trophies_claimed", "farms_had",
            "star_chart_given", "bounty_board", "bounties_filled", "chapter_stars", "arena_home", "titan_winnings", "titan_felled");

    /** The kinds that were not there as the server started, or null if no server has. */
    static volatile List<String> missing;

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> missing = KINDS.stream()
                .filter(kind -> AttachmentRegistryImpl.get(StarseedSkies.id(kind)) == null).toList());
    }
}
