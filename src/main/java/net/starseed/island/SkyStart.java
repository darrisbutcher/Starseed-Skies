package net.starseed.island;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.io.IOException;
import java.nio.file.Path;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.LevelData;
import net.starseed.StarseedSkies;
import net.starseed.dawn.NewDawn;

/**
 * Builds the island the first time a Starseed Skies world starts, and moves the world spawn to it. Also keeps what the world knows about
 * New Dawn.
 */
public final class SkyStart {
    /** Only the Starseed Skies world type uses this biome, so it is how such a world is recognised. */
    public static final ResourceKey<Biome> STARSEA = ResourceKey.create(Registries.BIOME, StarseedSkies.id("starsea"));
    public static final BlockPos CENTRE = new BlockPos(0, 64, 0);

    public static final class Data extends SavedData {
        private static final Codec<Data> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.BOOL.fieldOf("built").forGetter(data -> data.built),
                Codec.INT.optionalFieldOf("dawn", 0).forGetter(data -> data.dawn),
                Codec.BOOL.optionalFieldOf("finished", false).forGetter(data -> data.finished)).apply(instance, Data::new));
        static final SavedDataType<Data> TYPE = new SavedDataType<>(StarseedSkies.id("sky"), Data::new, CODEC, null);

        private boolean built;
        /** How many worlds had been finished when this one was made. It does not change after. */
        private int dawn;
        /** Whether this world's own finish has been counted. */
        private boolean finished;

        Data() {}

        private Data(boolean built, int dawn, boolean finished) {
            this.built = built;
            this.dawn = dawn;
            this.finished = finished;
        }
    }

    public static boolean isSkies(MinecraftServer server) {
        return server.overworld().getBiome(CENTRE).is(STARSEA);
    }

    private static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(Data.TYPE);
    }

    /** The New Dawn this world was made with: 0 in a first world, and in worlds of other kinds. */
    public static int dawn(ServerLevel level) {
        // Only looked for: a world of another kind gets no data of ours just by having a sieve in it
        Data data = level.getServer().overworld().getDataStorage().get(Data.TYPE);
        return data == null ? 0 : data.dawn;
    }

    /** Where the count of finished worlds is kept: outside any world, in the game folder's config. */
    public static Path dawnFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("starseed_skies_new_dawn.txt");
    }

    /**
     * Counts this world as finished, once. Says how many worlds are finished now, or 0 if nothing was counted: it was counted before, this
     * is not a Starseed Skies world, or the count could not be written.
     */
    public static int finish(MinecraftServer server) {
        Data data = data(server);
        if (data.finished || !isSkies(server)) return 0;
        try {
            int dawn = NewDawn.count(dawnFile());
            data.finished = true;
            data.setDirty();
            return dawn;
        } catch (IOException e) {
            StarseedSkies.LOGGER.warn("Could not save the New Dawn count to {}", dawnFile(), e);
            return 0;
        }
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            ServerLevel overworld = server.overworld();
            if (!isSkies(server)) return;
            Data data = data(server);
            if (data.built) return;
            data.dawn = NewDawn.read(dawnFile());
            Island.build(overworld, CENTRE, data.dawn);
            server.setRespawnData(LevelData.RespawnData.of(Level.OVERWORLD, CENTRE.above(), 0.0F, 0.0F));
            overworld.getGameRules().set(GameRules.RESPAWN_RADIUS, 0, server);
            data.built = true;
            data.setDirty();
        });
    }

    private SkyStart() {}
}
