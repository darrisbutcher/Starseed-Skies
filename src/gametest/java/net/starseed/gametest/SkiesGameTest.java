package net.starseed.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.item.ItemEntity;
import net.starseed.ModContent;
import net.starseed.StarseedSkies;
import net.starseed.island.Island;
import net.nexium.quest.QuestBook;
import net.nexium.quest.Quests;
import net.starseed.island.SkyStart;
import net.starseed.quest.Chart;
import net.starseed.quest.ChartItems;
import net.starseed.quest.QuestProgress;
import net.starseed.resource.SieveBlock;

public class SkiesGameTest {
    private static ServerPlayer survivalPlayer(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        CommonListenerCookie cookie =
                CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "test-mock-player"), false);
        ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        return player;
    }

    @GameTest
    public void nexiumAndTheWorldTypeAreThere(GameTestHelper h) {
        h.assertTrue(BuiltInRegistries.ITEM.containsKey(Identifier.parse("nexium:oak_drawer_1x1")), "Nexium is loaded");
        var access = h.getLevel().registryAccess();
        h.assertTrue(access.lookupOrThrow(Registries.WORLD_PRESET).containsKey(StarseedSkies.id("starseed")), "world type");
        h.assertTrue(access.lookupOrThrow(Registries.BIOME).containsKey(SkyStart.STARSEA.identifier()), "star sea biome");
        h.succeed();
    }

    @GameTest
    public void everyRecipeLoads(GameTestHelper h) {
        var recipes = h.getLevel().getServer().getRecipeManager();
        for (String name : List.of("wooden_crook", "stone_crook", "wooden_hammer", "stone_hammer", "sieve", "string_mesh",
                "cobblestone_from_pebbles", "stone_sapling")) {
            h.assertTrue(recipes.byKey(ResourceKey.create(Registries.RECIPE, StarseedSkies.id(name))).isPresent(), "recipe " + name);
        }
        h.succeed();
    }

    @GameTest
    public void islandHasSoilAndAStartingChest(GameTestHelper h) {
        BlockPos centre = new BlockPos(4, 5, 4);
        Island.build(h.getLevel(), h.absolutePos(centre));
        h.assertTrue(h.getBlockState(centre).is(Blocks.GRASS_BLOCK), "grass in the middle");
        ChestBlockEntity chest = h.getBlockEntity(Island.chestPos(centre), ChestBlockEntity.class);
        h.assertTrue(chest.getItem(11).is(ModContent.STAR_SAPLING.asItem()), "starseeds in the chest");
        h.succeed();
    }

    // Open sky: the barrier ceiling a test gets otherwise is too low for a tree
    @GameTest(padding = 8, skyAccess = true)
    public void starseedGrowsIntoATree(GameTestHelper h) {
        BlockPos pos = new BlockPos(4, 2, 4);
        h.setBlock(pos.below(), Blocks.DIRT);
        h.setBlock(pos, ModContent.STAR_SAPLING);
        SaplingBlock sapling = (SaplingBlock) ModContent.STAR_SAPLING;
        ServerLevel level = h.getLevel();
        for (int stage = 0; stage < 2; stage++) {
            BlockState state = h.getBlockState(pos);
            sapling.advanceTree(level, h.absolutePos(pos), state, level.getRandom());
        }
        h.assertTrue(h.getBlockState(pos).is(ModContent.STAR_LOG), "trunk grew where the seed was");
        h.succeed();
    }

    /** What 300 breaks of a leaf block drop, with the given tool. */
    private static Set<String> leafDrops(GameTestHelper h, Block leaves, ItemStack tool) {
        BlockPos pos = h.absolutePos(new BlockPos(1, 1, 1));
        Set<String> found = new HashSet<>();
        for (int i = 0; i < 300; i++) {
            for (ItemStack drop : Block.getDrops(leaves.defaultBlockState(), h.getLevel(), pos, null, null, tool)) {
                found.add(BuiltInRegistries.ITEM.getKey(drop.getItem()).getPath());
            }
        }
        return found;
    }

    @GameTest
    public void leavesAnswerToTheCrookAndShears(GameTestHelper h) {
        Set<String> crook = leafDrops(h, ModContent.STAR_LEAVES, new ItemStack(ModContent.WOODEN_CROOK));
        h.assertTrue(crook.containsAll(Set.of("star_sapling", "stardust", "string")), "crook drops: " + crook);
        Set<String> hand = leafDrops(h, ModContent.STAR_LEAVES, ItemStack.EMPTY);
        h.assertTrue(!hand.contains("stardust") && !hand.contains("string"), "by hand: " + hand);
        Set<String> shears = leafDrops(h, ModContent.STAR_LEAVES, new ItemStack(Items.SHEARS));
        h.assertTrue(shears.equals(Set.of("star_leaves")), "shears: " + shears);
        h.assertTrue(leafDrops(h, ModContent.STONE_LEAVES, ItemStack.EMPTY).contains("pebble"), "pebbles from stonebloom");
        h.succeed();
    }

    @GameTest
    public void hammerCrushesCobblestoneIntoGravel(GameTestHelper h) {
        BlockPos pos = new BlockPos(1, 1, 1);
        h.setBlock(pos, Blocks.COBBLESTONE);
        ServerPlayer player = survivalPlayer(h);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModContent.WOODEN_HAMMER));
        player.gameMode.destroyBlock(h.absolutePos(pos));
        h.assertTrue(h.getBlockState(pos).isAir(), "block broken");
        List<ItemEntity> items = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(pos)).inflate(1.5));
        h.assertTrue(items.stream().anyMatch(e -> e.getItem().is(Items.GRAVEL)), "gravel dropped");
        h.assertTrue(items.stream().noneMatch(e -> e.getItem().is(Items.COBBLESTONE)), "no cobblestone");
        h.assertTrue(player.getMainHandItem().getDamageValue() == 1, "hammer wore by one");
        player.discard();
        h.succeed();
    }

    @GameTest
    public void sieveTakesAMeshThenGravelAndEmptiesAfterEightClicks(GameTestHelper h) {
        BlockPos pos = new BlockPos(1, 1, 1);
        h.setBlock(pos, ModContent.SIEVE);
        ServerPlayer player = survivalPlayer(h);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(h.absolutePos(pos)), Direction.UP, h.absolutePos(pos), false);
        ItemStack mesh = new ItemStack(ModContent.STRING_MESH);
        h.getBlockState(pos).useItemOn(mesh, h.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        h.assertTrue(h.getBlockState(pos).getValue(SieveBlock.MESH) && mesh.isEmpty(), "mesh placed and used up");
        h.getBlockState(pos).useItemOn(new ItemStack(Items.GRAVEL), h.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        h.assertTrue(h.getBlockState(pos).getValue(SieveBlock.LOAD) == SieveBlock.Load.GRAVEL, "gravel loaded");
        for (int i = 0; i < SieveBlock.CLICKS - 1; i++) h.getBlockState(pos).useWithoutItem(h.getLevel(), player, hit);
        h.assertTrue(h.getBlockState(pos).getValue(SieveBlock.LOAD) == SieveBlock.Load.GRAVEL, "still sifting");
        h.getBlockState(pos).useWithoutItem(h.getLevel(), player, hit);
        h.assertTrue(h.getBlockState(pos).getValue(SieveBlock.LOAD) == SieveBlock.Load.EMPTY, "emptied");
        h.assertTrue(h.getBlockState(pos).getValue(SieveBlock.MESH), "mesh stays");
        player.discard();
        h.succeed();
    }

    @GameTest
    public void everyStarNamesRealItems(GameTestHelper h) {
        for (Chart.Quest quest : Chart.DRIFTWOOD) {
            for (String id : new String[] {quest.icon(), quest.reward()}) {
                h.assertTrue(BuiltInRegistries.ITEM.containsKey(Identifier.parse(id)), quest.id() + ": no item " + id);
            }
            if (quest.needs() != null) {
                boolean some = BuiltInRegistries.ITEM.stream()
                        .anyMatch(item -> ChartItems.matches(new ItemStack(item), quest.needs()));
                h.assertTrue(some, quest.id() + ": nothing is " + quest.needs());
            }
        }
        h.succeed();
    }

    @GameTest
    public void handingInTakesTheItemsAndLightsTheStar(GameTestHelper h) {
        ServerPlayer player = survivalPlayer(h);
        h.assertTrue(QuestProgress.handIn(player, "plant") == QuestProgress.Result.LOCKED, "locked until the ones before");
        h.assertTrue(QuestProgress.handIn(player, "start") == QuestProgress.Result.DONE, "start needs nothing");
        h.assertTrue(QuestProgress.handIn(player, "chest") == QuestProgress.Result.DONE, "chest needs nothing");
        h.assertTrue(QuestProgress.handIn(player, "plant") == QuestProgress.Result.NOT_ENOUGH, "no log yet");
        player.getInventory().add(new ItemStack(ModContent.STAR_LOG, 2));
        h.assertTrue(QuestProgress.handIn(player, "plant") == QuestProgress.Result.DONE, "a log lights it");
        h.assertTrue(player.getInventory().countItem(ModContent.STAR_LOG.asItem()) == 1, "one log taken");
        h.assertTrue(QuestProgress.handIn(player, "plant") == QuestProgress.Result.ALREADY, "only once");
        h.assertTrue(player.getInventory().countItem(ModContent.STAR_LOG.asItem()) == 1, "nothing more taken");
        h.assertTrue(QuestProgress.handIn(player, "logs") == QuestProgress.Result.NOT_ENOUGH, "one of three");
        h.assertTrue(player.getInventory().countItem(ModContent.STAR_LOG.asItem()) == 1, "nothing taken when short");
        player.discard();
        h.succeed();
    }

    @GameTest
    public void aRewardIsClaimedOnceAndWaitsForRoom(GameTestHelper h) {
        ServerPlayer player = survivalPlayer(h);
        h.assertTrue(QuestProgress.claim(player, "start") == QuestProgress.Result.LOCKED, "not lit yet");
        QuestProgress.handIn(player, "start");
        for (int slot = 0; slot < 36; slot++) player.getInventory().setItem(slot, new ItemStack(Items.STONE, 64));
        h.assertTrue(QuestProgress.claim(player, "start") == QuestProgress.Result.NO_ROOM, "full inventory");
        player.getInventory().setItem(0, ItemStack.EMPTY);
        h.assertTrue(QuestProgress.claim(player, "start") == QuestProgress.Result.DONE, "claimed");
        h.assertTrue(player.getInventory().countItem(Items.BONE_MEAL) == 4, "four bone meal");
        h.assertTrue(QuestProgress.claim(player, "start") == QuestProgress.Result.ALREADY, "only once");
        h.assertTrue(player.getInventory().countItem(Items.BONE_MEAL) == 4, "no more");
        player.discard();
        h.succeed();
    }

    /** The other half of the client test: here, outside a Starseed Skies world, Nexium's book is on and no chart is handed out. */
    @GameTest
    public void otherWorldsAreLeftAlone(GameTestHelper h) {
        ServerPlayer player = survivalPlayer(h);
        h.assertTrue(player.getInventory().countItem(ModContent.STAR_CHART) == 0, "no star chart here");
        QuestBook.Quest first = QuestBook.inPlay().getFirst().quests().stream().filter(q -> q.needs().isEmpty()).findFirst().orElseThrow();
        player.getInventory().add(new ItemStack(first.item(), first.count()));
        h.assertTrue(!Quests.check(player).isEmpty(), "Nexium's quest " + first.key() + " finishes here");
        player.discard();
        h.succeed();
    }
}
