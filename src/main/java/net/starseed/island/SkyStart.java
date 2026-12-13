package net.starseed.island;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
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

/** Builds the island the first time a Starseed Skies world starts, and moves the world spawn to it. */
public final class SkyStart {
    /** Only the Starseed Skies world type uses this biome, so it is how such a world is recognised. */
    public static final ResourceKey<Biome> STARSEA = ResourceKey.create(Registries.BIOME, StarseedSkies.id("starsea"));
    public static final BlockPos CENTRE = new BlockPos(0, 64, 0);

    public static final class Data extends SavedData {
        private static final Codec<Data> CODEC = Codec.BOOL.fieldOf("built").xmap(Data::new, data -> data.built).codec();
        static final SavedDataType<Data> TYPE = new SavedDataType<>(StarseedSkies.id("sky"), Data::new, CODEC, null);

        private boolean built;

        Data() {}

        private Data(boolean built) {
            this.built = built;
        }
    }

    public static boolean isSkies(MinecraftServer server) {
        return server.overworld().getBiome(CENTRE).is(STARSEA);
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            ServerLevel overworld = server.overworld();
            if (!isSkies(server)) return;
            Data data = overworld.getDataStorage().computeIfAbsent(Data.TYPE);
            if (data.built) return;
            Island.build(overworld, CENTRE);
            server.setRespawnData(LevelData.RespawnData.of(Level.OVERWORLD, CENTRE.above(), 0.0F, 0.0F));
            overworld.getGameRules().set(GameRules.RESPAWN_RADIUS, 0, server);
            data.built = true;
            data.setDirty();
        });
    }

    private SkyStart() {}
}
