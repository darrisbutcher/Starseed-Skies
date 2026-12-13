package net.starseed;

import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import net.starseed.island.SkyStart;
import net.starseed.quest.ChartNetwork;
import net.starseed.quest.NexiumBook;
import net.starseed.quest.StarChartItem;
import net.starseed.resource.HammerEvents;

public class StarseedSkies implements ModInitializer {
    public static final String MOD_ID = "starseed_skies";

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModContent.register();
        HammerEvents.register();
        SkyStart.register();
        ChartNetwork.register();
        NexiumBook.register();
        StarChartItem.giveOnFirstJoin(ModContent.STAR_CHART);
    }
}
