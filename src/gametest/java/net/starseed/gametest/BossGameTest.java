package net.starseed.gametest;

import static net.starseed.gametest.SkiesGameTest.survivalPlayer;

import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.starseed.ModContent;
import net.starseed.StarseedSkies;
import net.starseed.boss.Arena;
import net.starseed.boss.ChapterStars;
import net.starseed.boss.OfferingBlockEntity;
import net.starseed.boss.Offerings;
import net.starseed.boss.TitanBoulder;
import net.starseed.boss.TitanEntity;
import net.starseed.quest.Chart;
import net.starseed.quest.ChartItems;

public class BossGameTest {
    private static final BlockPos ALTAR = new BlockPos(6, 2, 6);

    /** Clicks the block at {@code pos} with whatever the player holds. */
    private static void click(GameTestHelper h, ServerPlayer player, BlockPos pos, ItemStack holding) {
        player.setItemInHand(InteractionHand.MAIN_HAND, holding);
        BlockPos at = h.absolutePos(pos);
        player.gameMode.useItemOn(player, h.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
    }

    /** A test's player has no client to say it has arrived, and until one does nothing can hurt it. */
    private static void arrived(ServerPlayer player) {
        player.hasChangedDimension();
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
    }

    private static ItemStack on(GameTestHelper h, BlockPos pos) {
        return h.getBlockEntity(pos, OfferingBlockEntity.class).item();
    }

    /** A stone floor for the titan to stand on. */
    private static void floor(GameTestHelper h) {
        for (int x = 0; x < 8; x++) {
            for (int z = 0; z < 8; z++) h.setBlock(x, 1, z, Blocks.STONE);
        }
    }

    /** A player who can be hurt, standing at {@code pos} in the test. */
    private static ServerPlayer target(GameTestHelper h, BlockPos pos) {
        ServerPlayer player = survivalPlayer(h);
        Vec3 at = Vec3.atBottomCenterOf(h.absolutePos(pos));
        player.teleportTo(at.x, at.y, at.z);
        arrived(player);
        return player;
    }

    @GameTest(maxTicks = 200, padding = 32, skyAccess = true)
    public void theSlamsRingIsJumpedOver(GameTestHelper h) {
        floor(h);
        TitanEntity titan = h.spawn(ModContent.TITAN, new BlockPos(2, 2, 2));
        ServerPlayer standing = target(h, new BlockPos(7, 2, 2)), inTheAir = target(h, new BlockPos(2, 4, 7));
        titan.begin(TitanEntity.SLAM);
        h.startSequence()
                .thenExecuteAfter(TitanEntity.SLAM_OVER + 5, () -> {
                    h.assertTrue(standing.getHealth() < standing.getMaxHealth(), "the ring caught who stood");
                    h.assertTrue(inTheAir.getHealth() == inTheAir.getMaxHealth(), "and passed under who was in the air");
                    standing.discard();
                    inTheAir.discard();
                    titan.discard();
                })
                .thenSucceed();
    }

    @GameTest(maxTicks = 200, padding = 32, skyAccess = true)
    public void aBoulderHurtsWhereItLandsAndBreaksNothing(GameTestHelper h) {
        floor(h);
        TitanEntity titan = h.spawn(ModContent.TITAN, new BlockPos(2, 2, 2));
        ServerPlayer player = target(h, new BlockPos(6, 2, 6));
        TitanBoulder.launch(h.getLevel(), titan, titan.position().add(0, 5, 0), player.position().add(0, 0.5, 0), 1.0F);
        titan.discard();
        h.startSequence()
                .thenExecuteAfter(50, () -> {
                    h.assertTrue(player.getHealth() < player.getMaxHealth(), "hurt by the boulder");
                    for (int x = 0; x < 8; x++) {
                        for (int z = 0; z < 8; z++) h.assertTrue(h.getBlockState(new BlockPos(x, 1, z)).is(Blocks.STONE), "floor whole");
                    }
                    player.discard();
                })
                .thenSucceed();
    }

    @GameTest(maxTicks = 300, padding = 32, skyAccess = true)
    public void whoeverBuildsUpOutOfReachIsThrownAt(GameTestHelper h) {
        floor(h);
        TitanEntity titan = h.spawn(ModContent.TITAN, new BlockPos(2, 2, 2));
        ServerPlayer player = target(h, new BlockPos(5, 7, 2));
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(titan.move() == TitanEntity.THROW, "it throws at who is up high"))
                .thenExecute(() -> {
                    player.discard();
                    titan.discard();
                })
                .thenSucceed();
    }

    /** Left to itself it comes for whoever is there, and once angry rocks fall. */
    @GameTest(maxTicks = 400, padding = 32, skyAccess = true)
    public void theTitanAttacksOnItsOwn(GameTestHelper h) {
        floor(h);
        TitanEntity titan = h.spawn(ModContent.TITAN, new BlockPos(2, 2, 2));
        ServerPlayer player = target(h, new BlockPos(7, 2, 2));
        boolean[] slammed = {false}, fell = {false};
        h.onEachTick(() -> {
            player.setHealth(player.getMaxHealth());
            if (titan.move() == TitanEntity.SLAM) slammed[0] = true;
            if (!h.getLevel().getEntitiesOfClass(TitanBoulder.class, player.getBoundingBox().inflate(12, 30, 12)).isEmpty()
                    && titan.angry()) {
                fell[0] = true;
            }
        });
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(slammed[0], "it slams whoever stands close"))
                .thenExecute(() -> titan.setHealth(TitanEntity.HEALTH / 2))
                .thenWaitUntil(() -> h.assertTrue(fell[0], "rocks fall once it is angry"))
                .thenExecute(() -> {
                    player.discard();
                    titan.discard();
                })
                .thenSucceed();
    }

    @GameTest
    public void theAltarAndPedestalsHoldOneThingEach(GameTestHelper h) {
        BlockPos altar = new BlockPos(2, 2, 2), pedestal = new BlockPos(5, 2, 2);
        h.setBlock(altar, ModContent.ALTAR);
        h.setBlock(pedestal, ModContent.PEDESTAL);
        ServerPlayer player = survivalPlayer(h);
        player.teleportTo(h.absolutePos(altar).getX(), h.absolutePos(altar).getY(), h.absolutePos(altar).getZ() + 2);
        click(h, player, altar, new ItemStack(Items.DIRT, 3));
        h.assertTrue(on(h, altar).isEmpty(), "the altar takes nothing but the heart");
        click(h, player, pedestal, new ItemStack(Items.NETHER_STAR, 3));
        h.assertTrue(on(h, pedestal).is(Items.NETHER_STAR) && on(h, pedestal).getCount() == 1, "one star on the pedestal");
        h.assertTrue(player.getMainHandItem().getCount() == 2, "and two still in hand");
        click(h, player, pedestal, ItemStack.EMPTY);
        h.assertTrue(on(h, pedestal).isEmpty() && player.getInventory().countItem(Items.NETHER_STAR) == 1, "taken back");
        click(h, player, altar, new ItemStack(ModContent.SUPERNOVA_HEART));
        h.assertTrue(on(h, altar).is(ModContent.SUPERNOVA_HEART.asItem()), "the heart is on the altar");
        player.discard();
        h.succeed();
    }

    @GameTest
    public void theBossRecipesAndArenaLoad(GameTestHelper h) {
        var recipes = h.getLevel().getServer().getRecipeManager();
        for (String name : List.of("altar", "pedestal")) {
            h.assertTrue(recipes.byKey(ResourceKey.create(Registries.RECIPE, StarseedSkies.id(name))).isPresent(), "recipe " + name);
        }
        h.assertTrue(h.getLevel().getServer().getLevel(Arena.LEVEL) != null, "the arena's world");
        for (String id : Offerings.STARS) {
            h.assertTrue(BuiltInRegistries.ITEM.containsKey(Identifier.parse(id)), id);
        }
        h.assertTrue(BuiltInRegistries.ITEM.containsKey(Identifier.parse(Offerings.NEXIUM_BLOCK)), "Nexium's block");
        for (Block block : List.of(ModContent.ARENA_ROCK, ModContent.ARENA_WALL, ModContent.ARENA_RING, ModContent.ARENA_CRYSTAL)) {
            h.assertTrue(block.defaultBlockState().getDestroySpeed(h.getLevel(), BlockPos.ZERO) < 0, "cannot be broken: " + block);
        }
        h.succeed();
    }

    @GameTest
    public void aChaptersStarIsGivenWhenItIsAllLit(GameTestHelper h) {
        ServerPlayer player = survivalPlayer(h);
        Item star = ChartItems.of(Offerings.STARS.getFirst());
        ChapterStars.update(player);
        h.assertTrue(player.getInventory().countItem(star) == 0, "nothing for nothing");
        SkiesGameTest.walk(h, player, Chart.CHAPTERS.getFirst(), null);
        player.getInventory().clearContent();
        ChapterStars.update(player);
        ChapterStars.update(player);
        h.assertTrue(player.getInventory().countItem(star) == 1, "one star, once");
        player.getInventory().clearContent();
        BlockPos altar = new BlockPos(2, 2, 2);
        h.setBlock(altar, ModContent.ALTAR);
        click(h, player, altar, ItemStack.EMPTY);
        h.assertTrue(player.getInventory().countItem(star) == 1, "the altar gives a lost one back");
        click(h, player, altar, ItemStack.EMPTY);
        h.assertTrue(player.getInventory().countItem(star) == 1, "and no second while it is carried");
        player.discard();
        h.succeed();
    }

    /**
     * The whole fight: a lit altar takes its offerings and whoever stands by; a fall costs nothing but the offerings; the titan's death
     * pays and sends the victor home. There is one arena, so no other test fights in it.
     */
    @GameTest(maxTicks = 900, padding = 24)
    public void theAltarCallsTheTitanAndTheArenaLetsGo(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ServerLevel arena = level.getServer().getLevel(Arena.LEVEL);
        h.setBlock(ALTAR, ModContent.ALTAR);
        h.getBlockEntity(ALTAR, OfferingBlockEntity.class).set(new ItemStack(ModContent.SUPERNOVA_HEART));
        List<String> offered = new java.util.ArrayList<>();
        for (int i = 0; i < Offerings.NETHER_STARS; i++) offered.add(Offerings.NETHER_STAR);
        for (int i = 0; i < Offerings.NEXIUM_BLOCKS; i++) offered.add(Offerings.NEXIUM_BLOCK);
        offered.addAll(Offerings.STARS);
        for (int i = 0; i < offered.size(); i++) {
            BlockPos at = ALTAR.offset(Offerings.PLACES.get(i)[0], 0, Offerings.PLACES.get(i)[1]);
            h.setBlock(at, ModContent.PEDESTAL);
            h.getBlockEntity(at, OfferingBlockEntity.class).set(new ItemStack(ChartItems.of(offered.get(i))));
        }
        ServerPlayer player = survivalPlayer(h);
        Vec3 stood = Vec3.atBottomCenterOf(h.absolutePos(ALTAR.offset(1, 0, 1)));
        player.teleportTo(stood.x, stood.y, stood.z);
        player.getInventory().add(new ItemStack(Items.DIAMOND, 5));
        click(h, player, ALTAR, new ItemStack(Items.FLINT_AND_STEEL));
        h.assertTrue(player.getMainHandItem().getDamageValue() == 1, "the flint was used");
        h.startSequence()
                .thenExecuteAfter(Arena.CALLING + 20, () -> {
                    h.assertTrue(player.level() == arena, "carried to the arena");
                    h.assertTrue(player.position().distanceTo(Arena.ARRIVE) < 2, "where one arrives: " + player.position());
                    h.assertTrue(Arena.titan(arena) != null, "a titan");
                    h.assertTrue(arena.getBlockState(BlockPos.containing(Arena.ARRIVE).below()).is(ModContent.ARENA_ROCK)
                            || arena.getBlockState(BlockPos.containing(Arena.ARRIVE).below()).is(ModContent.ARENA_RING), "a floor");
                    h.assertTrue(on(h, ALTAR).isEmpty(), "the heart is spent");
                    for (int i = 0; i < offered.size(); i++) {
                        BlockPos at = ALTAR.offset(Offerings.PLACES.get(i)[0], 0, Offerings.PLACES.get(i)[1]);
                        boolean stays = Offerings.STARS.contains(offered.get(i));
                        h.assertTrue(on(h, at).isEmpty() != stays, offered.get(i) + (stays ? " stays" : " is spent"));
                    }
                })
                .thenExecuteAfter(20, () -> {
                    arrived(player);
                    player.kill(arena);
                })
                .thenExecuteAfter(10, () -> {
                    h.assertTrue(player.isAlive() && player.level() == level, "awake at home, not dead");
                    h.assertTrue(player.position().distanceTo(stood) < 2, "where they were taken from: " + player.position());
                    h.assertTrue(player.getInventory().countItem(Items.DIAMOND) == 5, "with what they carried");
                    h.assertTrue(Arena.titan(arena) == null, "and the titan is gone");
                    Arena.start(arena, List.of(player));
                })
                .thenExecuteAfter(40, () -> {
                    TitanEntity titan = Arena.titan(arena);
                    h.assertTrue(titan != null, "called again");
                    h.assertTrue(titan.getHealth() == TitanEntity.HEALTH && !titan.angry(), "whole and calm");
                    titan.setHealth(TitanEntity.HEALTH / 2);
                    h.assertTrue(titan.angry(), "angry at half");
                    titan.kill(arena);
                })
                .thenExecuteAfter(Arena.HOME_AFTER + 60, () -> {
                    h.assertTrue(player.level() == level, "sent home after the win");
                    h.assertTrue(player.getInventory().countItem(ModContent.TITAN_TROPHY.asItem()) == 1, "the trophy");
                    h.assertTrue(player.getInventory().countItem(ModContent.STARDUST) == 64, "stardust");
                    h.assertTrue(player.getInventory().countItem(Items.NETHERITE_SCRAP) == 4, "netherite scrap");
                    h.assertTrue(player.getInventory().countItem(Items.DIAMOND) == 13, "diamonds");
                    Arena.start(arena, List.of(player));
                })
                .thenExecuteAfter(30, () -> Arena.titan(arena).kill(arena))
                .thenExecuteAfter(Arena.HOME_AFTER + 60, () -> {
                    h.assertTrue(player.getInventory().countItem(ModContent.TITAN_TROPHY.asItem()) == 1, "one trophy only");
                    h.assertTrue(player.getInventory().countItem(ModContent.STARDUST) == 128, "stardust every time");
                    player.discard();
                })
                .thenSucceed();
    }

}
