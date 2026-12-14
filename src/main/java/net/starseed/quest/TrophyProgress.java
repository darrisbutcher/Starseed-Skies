package net.starseed.quest;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.ServerStatsCounter;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.starseed.StarseedSkies;
import net.starseed.boss.ChapterStars;
import net.starseed.island.SkyStart;

/**
 * What lights the Trophies map, and what the world has grown for the Star Trees. Trees and sifting are counted for the whole world; everything else is each player's own. A slot that has
 * lit stays lit.
 */
public final class TrophyProgress {
    private static final AttachmentType<List<String>> LIT = list("trophies_lit");
    private static final AttachmentType<List<String>> CLAIMED = list("trophies_claimed");
    private static final AttachmentType<List<String>> FARMS = list("farms_had");

    private static AttachmentType<List<String>> list(String name) {
        return AttachmentRegistry.create(StarseedSkies.id(name), builder -> builder.persistent(Codec.STRING.listOf()).copyOnDeath());
    }

    /** What the world has done: kept with it, in Starseed Skies worlds only. */
    public static final class World extends SavedData {
        private static final Codec<World> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.optionalFieldOf("sifted", 0).forGetter(world -> world.sifted),
                Codec.INT.optionalFieldOf("trees", 0).forGetter(world -> world.trees),
                Codec.STRING.listOf().optionalFieldOf("orchard", List.of()).forGetter(world -> List.copyOf(world.orchard)))
                .apply(instance, World::new));
        static final SavedDataType<World> TYPE = new SavedDataType<>(StarseedSkies.id("trophies"), World::new, CODEC, null);

        private int sifted, trees;
        /** The seeds of the trees that have grown here. */
        private final Set<String> orchard = new LinkedHashSet<>();

        World() {}

        private World(int sifted, int trees, List<String> orchard) {
            this.sifted = sifted;
            this.trees = trees;
            this.orchard.addAll(orchard);
        }

        public int sifted() {
            return sifted;
        }

        public int trees() {
            return trees;
        }

        public Set<String> orchard() {
            return Set.copyOf(orchard);
        }
    }

    public static World world(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(World.TYPE);
    }

    /** A block has been sifted, by hand or by an Auto Sieve. */
    public static void sifted(ServerLevel level) {
        if (!SkyStart.isSkies(level.getServer())) return;
        World world = world(level.getServer());
        if (world.sifted == Integer.MAX_VALUE) return;
        world.sifted++;
        world.setDirty();
    }

    /** One of the mod's seeds has grown into its tree. */
    public static void grown(ServerLevel level, Block seed) {
        if (!SkyStart.isSkies(level.getServer())) return;
        World world = world(level.getServer());
        world.orchard.add(BuiltInRegistries.BLOCK.getKey(seed).toString());
        if (world.trees < Integer.MAX_VALUE) world.trees++;
        world.setDirty();
    }

    public static Set<String> lit(ServerPlayer player) {
        return new LinkedHashSet<>(player.getAttachedOrElse(LIT, List.of()));
    }

    public static Set<String> claimed(ServerPlayer player) {
        return new LinkedHashSet<>(player.getAttachedOrElse(CLAIMED, List.of()));
    }

    /** How far a player is with a slot, up to its target. */
    public static int value(ServerPlayer player, Trophies.Slot slot) {
        if (lit(player).contains(slot.id())) return slot.target();
        long value = switch (slot.goal()) {
            case GATE -> QuestProgress.lit(player).contains(slot.gate()) ? 1 : 0;
            case WITHER -> killed(player, EntityTypes.WITHER);
            case DRAGON -> killed(player, EntityTypes.ENDER_DRAGON);
            case ORCHARD -> Trophies.ORCHARD.stream().filter(world(player.level().getServer()).orchard::contains).count();
            case FARMS -> farms(player).size();
            case BEACON -> fullBeacon(player) ? 1 : 0;
            case SIFTED -> world(player.level().getServer()).sifted;
            case MINED -> mined(player.getStats());
            case TREES -> world(player.level().getServer()).trees;
            case TRAVELLED -> travelled(player.getStats());
            case PLACED -> placed(player.getStats());
        };
        return (int) Math.min(value, slot.target());
    }

    /** Lights whatever has been reached since the last look, and says so. */
    public static void update(ServerPlayer player) {
        noteFarms(player);
        Set<String> lit = lit(player);
        List<Trophies.Slot> now = new ArrayList<>();
        for (Trophies.Slot slot : Trophies.SLOTS) {
            if (!lit.contains(slot.id()) && value(player, slot) >= slot.target()) now.add(slot);
        }
        if (now.isEmpty()) return;
        for (Trophies.Slot slot : now) {
            lit.add(slot.id());
            player.sendSystemMessage(Component.translatable("message.starseed_skies.trophy",
                    Component.translatable("trophy.starseed_skies." + slot.id())));
        }
        player.setAttached(LIT, List.copyOf(lit));
        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /** Gives a lit slot's trophy, once. It waits while the inventory is full. */
    public static QuestProgress.Result claim(ServerPlayer player, String id) {
        Trophies.Slot slot = Trophies.find(id);
        if (slot == null || slot.reward() == null) return QuestProgress.Result.UNKNOWN;
        if (!lit(player).contains(id)) return QuestProgress.Result.LOCKED;
        Set<String> claimed = claimed(player);
        if (claimed.contains(id)) return QuestProgress.Result.ALREADY;
        ItemStack trophy = new ItemStack(ChartItems.of(slot.reward()));
        Inventory inventory = player.getInventory();
        if (inventory.getFreeSlot() < 0 && inventory.getSlotWithRemainingSpace(trophy) < 0) return QuestProgress.Result.NO_ROOM;
        inventory.add(trophy);
        claimed.add(id);
        player.setAttached(CLAIMED, List.copyOf(claimed));
        return QuestProgress.Result.DONE;
    }

    /** Remembers each kind of farm a player has had in their inventory, or has set down. */
    private static void noteFarms(ServerPlayer player) {
        Set<String> had = farms(player);
        int before = had.size();
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) continue;
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            if (Trophies.FARMS.contains(id)) had.add(id);
        }
        // One set down straight from where it was made may never be seen in the inventory
        for (String id : Trophies.FARMS) {
            Item farm = ChartItems.of(id);
            if (player.getStats().getValue(Stats.ITEM_USED.get(farm)) > 0 && BuiltInRegistries.ITEM.getKey(farm).toString().equals(id)) {
                had.add(id);
            }
        }
        if (had.size() != before) player.setAttached(FARMS, List.copyOf(had));
    }

    private static Set<String> farms(ServerPlayer player) {
        return new LinkedHashSet<>(player.getAttachedOrElse(FARMS, List.of()));
    }

    private static int killed(ServerPlayer player, EntityType<?> kind) {
        return player.getStats().getValue(Stats.ENTITY_KILLED.get(kind));
    }

    private static boolean fullBeacon(ServerPlayer player) {
        AdvancementHolder beacon = player.level().getServer().getAdvancements()
                .get(Identifier.withDefaultNamespace("nether/create_full_beacon"));
        return beacon != null && player.getAdvancements().getOrStartProgress(beacon).isDone();
    }

    private static long mined(ServerStatsCounter stats) {
        long sum = 0;
        for (Block block : BuiltInRegistries.BLOCK) sum += stats.getValue(Stats.BLOCK_MINED.get(block));
        return sum;
    }

    private static long placed(ServerStatsCounter stats) {
        long sum = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            if (item instanceof BlockItem) sum += stats.getValue(Stats.ITEM_USED.get(item));
        }
        return sum;
    }

    /** Every way of getting about, except falling. */
    private static long travelled(ServerStatsCounter stats) {
        long sum = 0;
        for (Identifier stat : BuiltInRegistries.CUSTOM_STAT) {
            if (stat.getPath().endsWith("_one_cm") && !stat.equals(Stats.FALL_ONE_CM)) {
                sum += stats.getValue(Stats.CUSTOM.get(stat));
            }
        }
        return sum;
    }

    /** Looks once a second, in Starseed Skies worlds, for trees grown and slots reached. */
    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 20 != 0 || server.getPlayerList().getPlayers().isEmpty() || !SkyStart.isSkies(server)) return;
            server.getPlayerList().getPlayers().forEach(player -> {
                QuestProgress.noticeTrees(player);
                update(player);
                ChapterStars.update(player);
            });
        });
    }

    private TrophyProgress() {}
}
