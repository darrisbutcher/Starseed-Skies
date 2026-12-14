package net.starseed;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.starseed.boss.Arena;
import net.starseed.boss.ChapterStars;
import net.starseed.island.SkyStart;
import net.starseed.quest.BountyBoard;
import net.starseed.quest.ChartNetwork;
import net.starseed.quest.FortressFinder;
import net.starseed.quest.NexiumBook;
import net.starseed.quest.QuestProgress;
import net.starseed.quest.StarChartItem;
import net.starseed.quest.TrophyProgress;
import net.starseed.resource.FrameEvents;
import net.starseed.resource.HammerEvents;
import net.starseed.world.VoidNetherGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StarseedSkies implements ModInitializer {
    public static final String MOD_ID = "starseed_skies";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModContent.register();
        HammerEvents.register();
        FrameEvents.register();
        Registry.register(BuiltInRegistries.CHUNK_GENERATOR, id("void_nether"), VoidNetherGenerator.CODEC);
        SkyStart.register();
        ChartNetwork.register();
        QuestProgress.register();
        BountyBoard.register();
        ChapterStars.register();
        Arena.register();
        FortressFinder.register();
        TrophyProgress.register();
        NexiumBook.register();
        StarChartItem.giveOnFirstJoin(ModContent.STAR_CHART);
    }
}
