package net.starseed.quest;

import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.starseed.StarseedSkies;
import net.starseed.island.SkyStart;

/** What passes between the star chart screen and the server. The server decides everything; the screen only asks. */
public final class ChartNetwork {
    public static final int OPEN = 0, HAND_IN = 1, CLAIM = 2, TROPHY = 3, BUY = 4, BOUNTY = 5, SWAP = 6;

    /**
     * {@code quest} is a star's or a slot's id; for {@link #BUY} the item's; and for {@link #BOUNTY} and {@link #SWAP} the key of a
     * job on the board.
     */
    public record Request(int action, String quest) implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(StarseedSkies.id("chart_request"));
        static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Request::action, ByteBufCodecs.stringUtf8(64), Request::quest, Request::new);

        @Override
        public Type<Request> type() {
            return TYPE;
        }
    }

    /** The Trophies map: its lit and claimed slots, and how far each of {@link Trophies#SLOTS} has come, in that order. */
    public record Wall(List<String> lit, List<String> claimed, List<Integer> values) {
        static final StreamCodec<RegistryFriendlyByteBuf, Wall> CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(64).apply(ByteBufCodecs.list(64)), Wall::lit,
                ByteBufCodecs.stringUtf8(64).apply(ByteBufCodecs.list(64)), Wall::claimed,
                ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(64)), Wall::values,
                Wall::new);
    }

    /** The bounty board: the keys of the jobs on it, in their places, and how many jobs the player has filled. */
    public record Board(List<String> jobs, int filled) {
        static final StreamCodec<RegistryFriendlyByteBuf, Board> CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(64).apply(ByteBufCodecs.list(16)), Board::jobs,
                ByteBufCodecs.VAR_INT, Board::filled,
                Board::new);
    }

    /**
     * {@code open} makes the client show the chart. {@code note} is a translation key to show on it, or empty. {@code dawn} is the New Dawn
     * of the world.
     */
    public record State(boolean open, List<String> lit, List<String> claimed, String note, int dawn, Wall wall, Board board)
            implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(StarseedSkies.id("chart_state"));
        static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, State::open,
                ByteBufCodecs.stringUtf8(64).apply(ByteBufCodecs.list(512)), State::lit,
                ByteBufCodecs.stringUtf8(64).apply(ByteBufCodecs.list(512)), State::claimed,
                ByteBufCodecs.stringUtf8(128), State::note,
                ByteBufCodecs.VAR_INT, State::dawn,
                Wall.CODEC, State::wall,
                Board.CODEC, State::board,
                State::new);

        @Override
        public Type<State> type() {
            return TYPE;
        }
    }

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(Request.TYPE, Request.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(State.TYPE, State.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Request.TYPE, (request, context) -> handle(context.player(), request));
    }

    /** The chart belongs to Starseed Skies worlds. Anywhere else this says so over the hotbar and returns false. */
    public static boolean allowed(ServerPlayer player) {
        if (SkyStart.isSkies(player.level().getServer())) return true;
        player.sendOverlayMessage(Component.translatable("screen.starseed_skies.chart.other_world"));
        return false;
    }

    private static void handle(ServerPlayer player, Request request) {
        if (!allowed(player)) return;
        String note = "";
        if (request.action() == HAND_IN) QuestProgress.handIn(player, request.quest());
        if (request.action() == CLAIM && QuestProgress.claim(player, request.quest()) == QuestProgress.Result.NO_ROOM) {
            note = "screen.starseed_skies.chart.no_room";
        }
        if (request.action() == TROPHY && TrophyProgress.claim(player, request.quest()) == QuestProgress.Result.NO_ROOM) {
            note = "screen.starseed_skies.chart.no_room";
        }
        if (request.action() == BUY && ShopSales.buy(player, request.quest()) == QuestProgress.Result.NO_ROOM) {
            note = "screen.starseed_skies.chart.no_room";
        }
        if (request.action() == BOUNTY && BountyBoard.handIn(player, request.quest()) == QuestProgress.Result.NO_ROOM) {
            note = "screen.starseed_skies.chart.no_room";
        }
        if (request.action() == SWAP) BountyBoard.swap(player, request.quest());
        send(player, request.action() == OPEN, note);
    }

    public static void send(ServerPlayer player, boolean open, String note) {
        QuestProgress.noticeTrees(player); // so that the trees and the wall are as of now
        TrophyProgress.update(player);
        Wall wall = new Wall(List.copyOf(TrophyProgress.lit(player)), List.copyOf(TrophyProgress.claimed(player)),
                Trophies.SLOTS.stream().map(slot -> TrophyProgress.value(player, slot)).toList());
        Board board = new Board(BountyBoard.jobs(player).stream().map(Bounties.Job::key).toList(), BountyBoard.filled(player));
        ServerPlayNetworking.send(player, new State(open, List.copyOf(QuestProgress.lit(player)),
                List.copyOf(QuestProgress.claimed(player)), note, SkyStart.dawn(player.level()), wall, board));
    }

    private ChartNetwork() {}
}
