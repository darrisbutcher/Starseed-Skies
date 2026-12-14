package net.starseed.boss;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.starseed.ModContent;
import net.starseed.StarseedSkies;

/**
 * The fight, from the lighting of the altar to the way home. It is fought in a world of its own, one fight at a time. Whoever falls there
 * keeps everything and wakes where they were taken from; the titan is gone and the offerings are spent.
 */
public final class Arena {
    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, StarseedSkies.id("arena"));
    /** The height a player stands at: the floor's blocks are one below. */
    public static final int FLOOR = 64;
    public static final Vec3 ARRIVE = new Vec3(ArenaShape.ARRIVE_X, FLOOR, ArenaShape.ARRIVE_Z);
    public static final Vec3 TITAN_STANDS = new Vec3(ArenaShape.TITAN_X, FLOOR, ArenaShape.TITAN_Z);
    /** How long the altar's light runs before it takes anyone, and how long the victors have before they are sent back. */
    public static final int CALLING = 60, HOME_AFTER = 200;
    /** How near the altar a player must stand to be taken along. */
    private static final double TAKES = 8;
    private static final int EXPERIENCE = 500;

    /** Where a player was taken from. */
    private record Home(ResourceKey<Level> level, Vec3 at, float yaw) {
        static final Codec<Home> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceKey.codec(Registries.DIMENSION).fieldOf("level").forGetter(Home::level),
                Vec3.CODEC.fieldOf("at").forGetter(Home::at),
                Codec.FLOAT.fieldOf("yaw").forGetter(Home::yaw)).apply(instance, Home::new));
    }

    private static final AttachmentType<Home> HOME = AttachmentRegistry.create(StarseedSkies.id("arena_home"),
            builder -> builder.persistent(Home.CODEC).copyOnDeath());
    /** What a player has won and not yet been handed. */
    private static final AttachmentType<List<ItemStack>> WINNINGS = AttachmentRegistry.create(StarseedSkies.id("titan_winnings"),
            builder -> builder.persistent(ItemStack.CODEC.listOf()).copyOnDeath());
    /** Whether a player has had the titan's trophy. */
    private static final AttachmentType<Boolean> FELLED = AttachmentRegistry.create(StarseedSkies.id("titan_felled"),
            builder -> builder.persistent(Codec.BOOL).copyOnDeath());

    /** What the arena's world knows of the fight in it. */
    public static final class State extends SavedData {
        private static final Codec<State> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                UUIDUtil.CODEC.optionalFieldOf("titan").forGetter(state -> Optional.ofNullable(state.titan)),
                Codec.INT.optionalFieldOf("home_in", 0).forGetter(state -> state.homeIn)).apply(instance, State::new));
        static final SavedDataType<State> TYPE = new SavedDataType<>(StarseedSkies.id("arena"), State::new, CODEC, null);

        /** The titan being fought, or null when there is no fight. */
        private UUID titan;
        private int homeIn;

        State() {}

        private State(Optional<UUID> titan, int homeIn) {
            this.titan = titan.orElse(null);
            this.homeIn = homeIn;
        }
    }

    /** An altar that has been lit and has not taken anyone yet. */
    private record Calling(ResourceKey<Level> level, BlockPos altar, UUID caller) {}

    private static Calling calling;
    private static int callingTicks;
    /** Who fell this tick, and is to be sent home at its end. */
    private static final Set<UUID> fallen = new HashSet<>();
    /** How long a fight has gone on with no titan to be found. */
    private static int missing;

    private static State state(ServerLevel arena) {
        return arena.getDataStorage().computeIfAbsent(State.TYPE);
    }

    /** The titan being fought, or null when there is none. */
    public static TitanEntity titan(ServerLevel arena) {
        UUID id = state(arena).titan;
        return id != null && arena.getEntity(id) instanceof TitanEntity titan && titan.isAlive() ? titan : null;
    }

    /** Whether a titan found in the arena is the one being fought. Any other is left over from a fight that ended. */
    static boolean current(ServerLevel arena, Entity titan) {
        return titan.getUUID().equals(state(arena).titan);
    }

    /**
     * Whether the altar could not be answered now because a titan is already called. A fight nobody is left in does not count: the next
     * lighting ends it.
     */
    private static boolean busy(MinecraftServer server) {
        ServerLevel arena = server.getLevel(LEVEL);
        return calling != null || arena != null && !TitanEntity.fighters(arena).isEmpty();
    }

    /** The altar is lit. Says why nothing comes of it, or starts its light. */
    public static boolean light(ServerPlayer player, ServerLevel level, BlockPos altar) {
        String refusal = null;
        if (level.dimension().equals(LEVEL) || player.level().getServer().getLevel(LEVEL) == null) refusal = "nowhere";
        else if (level.getDifficulty() == Difficulty.PEACEFUL) refusal = "peaceful";
        else if (busy(level.getServer())) refusal = "busy";
        if (refusal != null) {
            player.sendSystemMessage(Component.translatable("message.starseed_skies.altar." + refusal));
            return false;
        }
        List<Offerings.Want> wanting = wanting(level, altar);
        if (!wanting.isEmpty()) {
            tell(player, wanting);
            markPlaces(level, altar);
            return false;
        }
        calling = new Calling(level.dimension(), altar.immutable(), player.getUUID());
        callingTicks = CALLING;
        level.playSound(null, altar, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 3.0F, 0.6F);
        return true;
    }

    /** Tells a player what is still to be set out. */
    static void tell(ServerPlayer player, List<Offerings.Want> wanting) {
        MutableComponent list = Component.empty();
        for (int i = 0; i < wanting.size(); i++) {
            Offerings.Want want = wanting.get(i);
            if (i > 0) list.append(", ");
            list.append(want.count() + " x ")
                    .append(new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(want.item()))).getHoverName());
        }
        player.sendSystemMessage(Component.translatable("message.starseed_skies.altar.wants", list));
    }

    /** Shows where pedestals are still to be built. */
    private static void markPlaces(ServerLevel level, BlockPos altar) {
        for (int[] place : Offerings.PLACES) {
            BlockPos at = altar.offset(place[0], 0, place[1]);
            if (level.getBlockState(at).is(ModContent.PEDESTAL)) continue;
            level.sendParticles(new DustParticleOptions(0x2FD6CF, 1.5F), at.getX() + 0.5, at.getY() + 0.6, at.getZ() + 0.5, 20, 0.2, 0.3,
                    0.2, 0);
        }
    }

    /** What is still wanted by the altar at {@code altar}. */
    public static List<Offerings.Want> wanting(ServerLevel level, BlockPos altar) {
        String onAltar = id(level, altar);
        List<String> onPedestals = new ArrayList<>();
        for (int[] place : Offerings.PLACES) {
            String item = id(level, altar.offset(place[0], 0, place[1]));
            if (item != null) onPedestals.add(item);
        }
        return Offerings.wanting(onAltar, onPedestals);
    }

    /** The id of what the altar or pedestal at {@code at} holds, or null. */
    private static String id(ServerLevel level, BlockPos at) {
        if (!(level.getBlockEntity(at) instanceof OfferingBlockEntity offering) || offering.item().isEmpty()) return null;
        return BuiltInRegistries.ITEM.getKey(offering.item().getItem()).toString();
    }

    /** Uses up the heart, the nether stars and the Nexium blocks. The chapter stars stay where they are. */
    private static void spend(ServerLevel level, BlockPos altar) {
        Map<String, Integer> owed = new LinkedHashMap<>(Map.of(Offerings.NETHER_STAR, Offerings.NETHER_STARS,
                Offerings.NEXIUM_BLOCK, Offerings.NEXIUM_BLOCKS));
        ((OfferingBlockEntity) level.getBlockEntity(altar)).set(ItemStack.EMPTY);
        for (int[] place : Offerings.PLACES) {
            BlockPos at = altar.offset(place[0], 0, place[1]);
            String item = id(level, at);
            if (item == null || owed.getOrDefault(item, 0) == 0) continue;
            owed.merge(item, -1, Integer::sum);
            ((OfferingBlockEntity) level.getBlockEntity(at)).set(ItemStack.EMPTY);
        }
    }

    private static void tickCalling(MinecraftServer server) {
        ServerLevel level = server.getLevel(calling.level());
        BlockPos altar = calling.altar();
        if (level == null) {
            calling = null;
            return;
        }
        if (--callingTicks > 0) {
            beams(level, altar);
            return;
        }
        UUID caller = calling.caller();
        calling = null;
        ServerPlayer lit = server.getPlayerList().getPlayer(caller);
        List<ServerPlayer> taken = new ArrayList<>();
        for (ServerPlayer player : TitanEntity.fighters(level)) {
            Vec3 away = player.position().subtract(Vec3.atBottomCenterOf(altar));
            if (Math.hypot(away.x, away.z) <= TAKES && Math.abs(away.y) < 6 || player == lit) taken.add(player);
        }
        if (taken.isEmpty()) return;
        List<Offerings.Want> wanting = wanting(level, altar);
        if (!wanting.isEmpty()) {
            taken.forEach(player -> tell(player, wanting));
            return;
        }
        spend(level, altar);
        start(server.getLevel(LEVEL), taken);
    }

    private static void beams(ServerLevel level, BlockPos altar) {
        DustParticleOptions light = new DustParticleOptions(0x8FF5EE, 0.5F);
        double reach = 1.0 - callingTicks / (double) CALLING;
        if (callingTicks % 3 == 0) { // light that runs from each pedestal in to the altar
            for (int[] place : Offerings.PLACES) {
                int steps = (int) (Math.hypot(place[0], place[1]) * 5 * Math.min(reach * 1.5, 1));
                for (int step = 0; step <= steps; step++) {
                    double t = step / (Math.hypot(place[0], place[1]) * 5);
                    level.sendParticles(light, altar.getX() + 0.5 + place[0] * (1 - t), altar.getY() + 1.1,
                            altar.getZ() + 0.5 + place[1] * (1 - t), 1, 0, 0, 0, 0);
                }
            }
        }
        level.sendParticles(ParticleTypes.END_ROD, altar.getX() + 0.5, altar.getY() + 1.5 + reach * 6, altar.getZ() + 0.5, 2, 0.04, 0.6,
                0.04, 0.005);
    }

    /** Builds the arena, stands the titan in it and carries the players there. */
    public static void start(ServerLevel arena, List<ServerPlayer> players) {
        build(arena);
        State state = state(arena);
        TitanEntity titan = new TitanEntity(ModContent.TITAN, arena);
        titan.snapTo(TITAN_STANDS, 0.0F, 0.0F);
        state.titan = titan.getUUID();
        state.homeIn = 0;
        state.setDirty();
        missing = 0;
        for (ServerPlayer player : players) {
            player.setAttached(HOME, new Home(player.level().dimension(), player.position(), player.getYRot()));
            player.teleport(new TeleportTransition(arena, ARRIVE, Vec3.ZERO, 180.0F, 0.0F, TeleportTransition.DO_NOTHING));
            player.sendSystemMessage(Component.translatable("message.starseed_skies.titan.rises"));
        }
        arena.addFreshEntity(titan);
        arena.playSound(null, BlockPos.containing(TITAN_STANDS), SoundEvents.WARDEN_EMERGE, SoundSource.HOSTILE, 4.0F, 0.7F);
    }

    /** Clears away whatever the last fight left, and builds the arena afresh. */
    private static void build(ServerLevel arena) {
        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        for (ArenaShape.Cube cube : ArenaShape.cubes()) {
            Block block = switch (cube.piece()) {
                case ROCK -> ModContent.ARENA_ROCK;
                case WALL -> ModContent.ARENA_WALL;
                case RING -> ModContent.ARENA_RING;
                case CRYSTAL -> ModContent.ARENA_CRYSTAL;
            };
            blocks.put(new BlockPos(cube.x(), FLOOR + cube.y(), cube.z()), block.defaultBlockState());
        }
        int reach = ArenaShape.REACH + 4;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                for (int y = FLOOR + ArenaShape.LOWEST; y <= FLOOR + ArenaShape.HIGHEST + 20; y++) {
                    at.set(x, y, z);
                    BlockState wanted = blocks.getOrDefault(at, Blocks.AIR.defaultBlockState());
                    if (arena.getBlockState(at) != wanted) arena.setBlock(at, wanted, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }
        AABB all = new AABB(-reach, arena.getMinY(), -reach, reach, FLOOR + 64, reach);
        arena.getEntitiesOfClass(Entity.class, all, entity -> !(entity instanceof Player)).forEach(Entity::discard);
    }

    /** The titan has fallen: everyone still standing is given their winnings, and a while to look about them. */
    static void won(ServerLevel level, TitanEntity titan) {
        if (!level.dimension().equals(LEVEL) || !current(level, titan)) return;
        State state = state(level);
        state.titan = null;
        state.homeIn = HOME_AFTER;
        state.setDirty();
        level.getEntities(ModContent.BOULDER, boulder -> true).forEach(Entity::discard);
        for (ServerPlayer player : TitanEntity.fighters(level)) {
            List<ItemStack> winnings = new ArrayList<>(player.getAttachedOrElse(WINNINGS, List.of()));
            if (!player.getAttachedOrElse(FELLED, false)) {
                winnings.add(new ItemStack(ModContent.TITAN_TROPHY));
                player.setAttached(FELLED, true);
            }
            winnings.add(new ItemStack(ModContent.STARDUST, 64));
            winnings.add(new ItemStack(Items.DIAMOND, 8));
            winnings.add(new ItemStack(Items.EMERALD, 8));
            winnings.add(new ItemStack(Items.NETHERITE_SCRAP, 4));
            player.setAttached(WINNINGS, List.copyOf(winnings));
            player.giveExperiencePoints(EXPERIENCE);
            player.sendSystemMessage(Component.translatable("message.starseed_skies.titan.falls", HOME_AFTER / 20));
        }
        level.playSound(null, titan.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 4.0F, 1.0F);
    }

    /** Takes a player back to where they were, or to the world's spawn, and hands them what they won. */
    private static void sendHome(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        Home home = player.getAttached(HOME);
        ServerLevel level = home == null ? null : server.getLevel(home.level());
        Vec3 at = home == null ? null : home.at();
        float yaw = home == null ? 0 : home.yaw();
        if (level == null) {
            level = server.overworld();
            at = Vec3.atBottomCenterOf(server.getRespawnData().pos());
        }
        player.stopRiding();
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        player.teleport(new TeleportTransition(level, at, Vec3.ZERO, yaw, 0.0F, TeleportTransition.DO_NOTHING));
        player.removeAttached(HOME);
        for (ItemStack won : player.getAttachedOrElse(WINNINGS, List.of())) {
            player.getInventory().placeItemBackInInventory(won.copy(), Prediction.SERVER_ONLY);
        }
        player.removeAttached(WINNINGS);
    }

    /** The fight is over without a winner: the titan and its rocks are gone. */
    private static void end(ServerLevel arena) {
        arena.getEntities(ModContent.TITAN, titan -> true).forEach(Entity::discard);
        arena.getEntities(ModContent.BOULDER, boulder -> true).forEach(Entity::discard);
        State state = state(arena);
        state.titan = null;
        state.homeIn = 0;
        state.setDirty();
    }

    private static void tick(MinecraftServer server) {
        if (calling != null) tickCalling(server);
        ServerLevel arena = server.getLevel(LEVEL);
        if (arena == null) return;
        if (!fallen.isEmpty()) {
            for (UUID id : fallen) {
                ServerPlayer player = server.getPlayerList().getPlayer(id);
                if (player == null || player.level() != arena) continue;
                sendHome(player);
                player.sendSystemMessage(Component.translatable("message.starseed_skies.titan.struck"));
            }
            fallen.clear();
            if (TitanEntity.fighters(arena).isEmpty()) end(arena);
        }
        if (server.getTickCount() % 20 != 0) return;
        List<ServerPlayer> players = TitanEntity.fighters(arena);
        if (players.isEmpty()) return;
        State state = state(arena);
        if (state.titan != null) {
            missing = arena.getEntities(ModContent.TITAN, titan -> titan.isAlive()).isEmpty() ? missing + 20 : 0;
            if (missing >= 100) end(arena);
        } else if (state.homeIn > 0) {
            state.homeIn -= 20;
            state.setDirty();
        } else {
            players.forEach(Arena::sendHome);
        }
    }

    /** Registers what is saved on players, and watches over the fight. */
    public static void register() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !fallen.contains(entity.getUUID()));
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayer player) || !player.level().dimension().equals(LEVEL)) return true;
            player.setHealth(player.getMaxHealth());
            player.removeAllEffects();
            player.clearFire();
            fallen.add(player.getUUID());
            return false;
        });
        ServerTickEvents.END_SERVER_TICK.register(Arena::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            calling = null;
            fallen.clear();
            missing = 0;
        });
    }

    private Arena() {}
}
