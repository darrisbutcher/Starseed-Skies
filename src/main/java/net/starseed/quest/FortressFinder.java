package net.starseed.quest;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.starseed.StarseedSkies;
import net.starseed.island.SkyStart;

/** Where the nearest Nether fortress is. Only the server knows, so a screen that shows the way has to ask. */
public final class FortressFinder {
    /** How far the search goes, counted as the game's /locate counts it. */
    private static final int REACH = 100;

    public record Ask() implements CustomPacketPayload {
        public static final Type<Ask> TYPE = new Type<>(StarseedSkies.id("fortress_ask"));
        static final StreamCodec<RegistryFriendlyByteBuf, Ask> CODEC = StreamCodec.unit(new Ask());

        @Override
        public Type<Ask> type() {
            return TYPE;
        }
    }

    /** {@code found} is false in a world that has no fortresses. */
    public record Answer(boolean found, int x, int z) implements CustomPacketPayload {
        public static final Type<Answer> TYPE = new Type<>(StarseedSkies.id("fortress_answer"));
        static final StreamCodec<RegistryFriendlyByteBuf, Answer> CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, Answer::found, ByteBufCodecs.VAR_INT, Answer::x, ByteBufCodecs.VAR_INT, Answer::z, Answer::new);

        @Override
        public Type<Answer> type() {
            return TYPE;
        }
    }

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(Ask.TYPE, Ask.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Answer.TYPE, Answer.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Ask.TYPE, (ask, context) -> {
            ServerPlayer player = context.player();
            ServerLevel level = player.level();
            if (level.dimension() != Level.NETHER || !SkyStart.isSkies(level.getServer())) return;
            BlockPos found = nearest(level, player.blockPosition());
            ServerPlayNetworking.send(player, found == null ? new Answer(false, 0, 0) : new Answer(true, found.getX(), found.getZ()));
        });
    }

    /** The nearest fortress to a spot, or null where the world makes no structures. */
    public static BlockPos nearest(ServerLevel level, BlockPos from) {
        var fortress = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(BuiltinStructures.FORTRESS);
        return level.findNearestMapStructure(HolderSet.direct(fortress), from, REACH, false);
    }

    private FortressFinder() {}
}
