package net.starseed.gametest.client;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.phys.AABB;
import net.starseed.ModContent;
import net.starseed.StarseedSkies;

/**
 * Creatures in a real Starseed world. The game's own spawner is asked again and again about a pasture, a dark room and a dark
 * pool away from the island, until everything a chapter's farms are built from has turned up. Then bone meal grows flowers, and
 * a Starwood beside one grows a bee nest.
 */
public class CreaturesClientTest implements FabricClientGameTest {
    /** Far enough from the island, where the player stands, for anything to appear. */
    private static final int PASTURE_Y = 65, ROOM_Y = 55, POOL_Y = 56;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        try (TestSingleplayerContext world = ctx.worldBuilder().adjustSettings(creator -> creator.getNormalPresetList().stream()
                .filter(entry -> entry.preset().unwrapKey().map(key -> key.identifier().equals(StarseedSkies.id("starseed"))).orElse(false))
                .findFirst()
                .ifPresentOrElse(creator::setWorldType, () -> {
                    throw new AssertionError("Starseed Skies is not in the world type list");
                })).create()) {
            ctx.waitTicks(40);
            for (String command : new String[] {"gamemode creative @a", "difficulty normal", "time set midnight", // a full moon
                    "fill 40 64 -8 55 64 7 grass_block",
                    "fill 40 54 20 55 59 35 stone hollow",
                    "fill 40 54 -36 55 59 -21 stone hollow", "fill 41 55 -35 54 58 -22 water"}) {
                world.getServer().runCommand(command);
            }
            ctx.waitTicks(60); // for the light to settle
            world.getServer().runOnServer(server -> {
                ServerLevel level = server.overworld();
                appear(level, MobCategory.CREATURE, new BlockPos(40, PASTURE_Y, -8), EntityTypes.COW, EntityTypes.SHEEP,
                        EntityTypes.PIG, EntityTypes.CHICKEN, EntityTypes.HORSE, EntityTypes.FROG);
                appear(level, MobCategory.MONSTER, new BlockPos(41, ROOM_Y, 21), EntityTypes.ZOMBIE, EntityTypes.ZOMBIE_VILLAGER,
                        EntityTypes.SKELETON, EntityTypes.SPIDER, EntityTypes.CREEPER, EntityTypes.ENDERMAN, EntityTypes.WITCH,
                        EntityTypes.SLIME);
                BlockPos pool = new BlockPos(41, POOL_Y, -35);
                appear(level, MobCategory.MONSTER, pool, EntityTypes.DROWNED, EntityTypes.GUARDIAN);
                appear(level, MobCategory.WATER_CREATURE, pool, EntityTypes.SQUID);
                appear(level, MobCategory.WATER_AMBIENT, pool, EntityTypes.COD, EntityTypes.SALMON);
                flowers(level);
                bees(level);
            });
        }
    }

    /** Asks the spawner about places in the 14 by 14 from {@code corner} until each of {@code wanted} has appeared. */
    private static void appear(ServerLevel level, MobCategory category, BlockPos corner, EntityType<?>... wanted) {
        Set<EntityType<?>> missing = new HashSet<>(List.of(wanted));
        RandomSource random = level.getRandom();
        AABB around = new AABB(corner).inflate(32, 8, 32);
        level.getEntitiesOfClass(Mob.class, around).forEach(Mob::discard);
        for (int attempt = 0; attempt < 40_000 && !missing.isEmpty(); attempt++) {
            NaturalSpawner.spawnCategoryForPosition(category, level, corner.offset(random.nextInt(14), 0, random.nextInt(14)));
            for (Mob mob : level.getEntitiesOfClass(Mob.class, around)) {
                missing.remove(mob.getType());
                mob.discard();
            }
        }
        if (!missing.isEmpty()) throw new AssertionError("never appeared as " + category + ": " + missing);
    }

    private static void flowers(ServerLevel level) {
        BlockPos middle = new BlockPos(48, PASTURE_Y, 0);
        for (int use = 0; use < 40; use++) BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), level, middle.below());
        boolean grown = BlockPos.betweenClosedStream(middle.offset(-8, 0, -8), middle.offset(7, 1, 7))
                .anyMatch(pos -> level.getBlockState(pos).is(BlockTags.SMALL_FLOWERS));
        if (!grown) throw new AssertionError("bone meal grew no flowers");
    }

    /** A nest comes to one tree in twenty grown beside a flower, so grow Starwoods there until it does. */
    private static void bees(ServerLevel level) {
        BlockPos at = new BlockPos(48, PASTURE_Y, 0);
        SaplingBlock seed = (SaplingBlock) ModContent.STAR_SAPLING;
        for (int tree = 0; tree < 400; tree++) {
            for (BlockPos pos : BlockPos.betweenClosed(at.offset(-4, 0, -4), at.offset(4, 10, 4))) {
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
            level.setBlockAndUpdate(at.below(), Blocks.GRASS_BLOCK.defaultBlockState());
            level.setBlockAndUpdate(at.below().east(2), Blocks.GRASS_BLOCK.defaultBlockState());
            level.setBlockAndUpdate(at.east(2), Blocks.DANDELION.defaultBlockState());
            level.setBlockAndUpdate(at, seed.defaultBlockState());
            for (int stage = 0; stage < 2; stage++) seed.advanceTree(level, at, level.getBlockState(at), level.getRandom());
            if (level.getBlockState(at).is(seed)) throw new AssertionError("the Starwood did not grow");
            if (BlockPos.betweenClosedStream(at.offset(-2, 0, -2), at.offset(2, 8, 2))
                    .anyMatch(pos -> level.getBlockState(pos).is(Blocks.BEE_NEST))) return;
        }
        throw new AssertionError("400 Starwoods beside a flower and no bee nest");
    }
}
