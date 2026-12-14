package net.starseed.gametest;

import com.mojang.authlib.GameProfile;
import com.mojang.serialization.Lifecycle;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldDimensions;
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
import net.starseed.quest.Bounties;
import net.starseed.quest.BountyBoard;
import net.starseed.quest.Chart;
import net.starseed.quest.ChartItems;
import net.starseed.quest.FortressFinder;
import net.starseed.quest.QuestProgress;
import net.starseed.quest.Shop;
import net.starseed.quest.ShopSales;
import net.starseed.quest.TrophyProgress;
import net.starseed.quest.Trophies;
import net.starseed.tree.StarSapling;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.EntityTypes;
import net.starseed.resource.CrucibleBlock;
import net.starseed.resource.DewBarrelBlock;
import net.starseed.resource.MeshTier;
import net.starseed.resource.SieveBlock;
import net.starseed.resource.SieveTable;
import net.minecraft.world.entity.player.Inventory;
import net.starseed.tree.SupernovaShape;
import net.starseed.tree.TrophyBlock;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.starseed.world.VoidNetherGenerator;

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
                "cobblestone_from_pebbles", "stone_sapling", "iron_sapling", "copper_sapling", "gold_sapling", "dew_barrel", "crucible", "auto_sieve",
                "diamond_sapling", "emerald_sapling", "end_portal_frame", "supernova_sapling", "flint_mesh", "iron_mesh",
                "diamond_mesh")) {
            h.assertTrue(recipes.byKey(ResourceKey.create(Registries.RECIPE, StarseedSkies.id(name))).isPresent(), "recipe " + name);
        }
        h.succeed();
    }

    @GameTest
    public void islandHasSoilAndAStartingChest(GameTestHelper h) {
        BlockPos centre = new BlockPos(4, 5, 4);
        Island.build(h.getLevel(), h.absolutePos(centre), 0);
        h.assertTrue(h.getBlockState(centre).is(Blocks.GRASS_BLOCK), "grass in the middle");
        ChestBlockEntity chest = h.getBlockEntity(Island.chestPos(centre), ChestBlockEntity.class);
        h.assertTrue(chest.getItem(11).is(ModContent.STAR_SAPLING.asItem()), "starseeds in the chest");
        h.assertTrue(chest.getItem(11).getCount() == 2 && chest.getItem(13).getCount() == 12 && chest.getItem(15).getCount() == 8,
                "a first world's chest");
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

    /** The two steps past sand: clay for the other woods, and soul soil, which the void Nether has none of. */
    @GameTest
    public void aHammerTurnsSandIntoClayAndSoulSandIntoSoulSoil(GameTestHelper h) {
        BlockPos sand = new BlockPos(1, 1, 1), soul = new BlockPos(5, 1, 5);
        h.setBlock(sand, Blocks.SAND);
        h.setBlock(soul, Blocks.SOUL_SAND);
        ServerPlayer player = survivalPlayer(h);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModContent.STONE_HAMMER));
        player.gameMode.destroyBlock(h.absolutePos(sand));
        player.gameMode.destroyBlock(h.absolutePos(soul));
        h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(sand)).inflate(1.5)).stream()
                .anyMatch(e -> e.getItem().is(Items.CLAY)), "a block of clay");
        h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(soul)).inflate(1.5)).stream()
                .anyMatch(e -> e.getItem().is(Items.SOUL_SOIL)), "soul soil");
        player.discard();
        h.succeed();
    }

    /** Each of the six goes on the mesh, comes back if the sieve is broken, and gives only what its own table holds. */
    @GameTest
    public void aSieveTakesEachOfItsMaterials(GameTestHelper h) {
        BlockPos pos = new BlockPos(1, 1, 1);
        h.setBlock(pos, ModContent.SIEVE);
        ServerPlayer player = survivalPlayer(h);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(h.absolutePos(pos)), Direction.UP, h.absolutePos(pos), false);
        h.getBlockState(pos).useItemOn(new ItemStack(ModContent.DIAMOND_MESH), h.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        AABB around = new AABB(h.absolutePos(pos)).inflate(2);
        for (SieveBlock.Load load : SieveBlock.Load.values()) {
            if (load == SieveBlock.Load.EMPTY) continue;
            ItemStack block = new ItemStack(load.item);
            h.getBlockState(pos).useItemOn(block, h.getLevel(), player, InteractionHand.MAIN_HAND, hit);
            h.assertTrue(block.isEmpty() && h.getBlockState(pos).getValue(SieveBlock.LOAD) == load, load + " loaded");
            h.assertTrue(Block.getDrops(h.getBlockState(pos), h.getLevel(), h.absolutePos(pos), null).stream()
                    .anyMatch(stack -> stack.is(load.item)), load + " comes back");
            for (int i = 0; i < SieveBlock.CLICKS; i++) h.getBlockState(pos).useWithoutItem(h.getLevel(), player, hit);
            h.assertTrue(h.getBlockState(pos).getValue(SieveBlock.LOAD) == SieveBlock.Load.EMPTY, load + " sifted");
            Set<String> possible = load.drops.stream().map(SieveTable.Drop::item).collect(Collectors.toSet());
            h.getLevel().getEntitiesOfClass(ItemEntity.class, around).forEach(entity -> {
                h.assertTrue(possible.contains(BuiltInRegistries.ITEM.getKey(entity.getItem().getItem()).toString()),
                        load + " does not hold " + entity.getItem());
                entity.discard();
            });
        }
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

    /** A better mesh goes on as the string one does, comes back when the sieve is broken, and at twice the odds a pebble is certain. */
    @GameTest
    public void aSieveRemembersItsMeshAndSiftsByIt(GameTestHelper h) {
        BlockPos pos = new BlockPos(1, 1, 1);
        h.setBlock(pos, ModContent.SIEVE);
        ServerPlayer player = survivalPlayer(h);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(h.absolutePos(pos)), Direction.UP, h.absolutePos(pos), false);
        ItemStack mesh = new ItemStack(ModContent.DIAMOND_MESH);
        h.getBlockState(pos).useItemOn(mesh, h.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        h.assertTrue(mesh.isEmpty() && h.getBlockState(pos).getValue(SieveBlock.MESH), "mesh placed");
        h.assertTrue(h.getBlockState(pos).getValue(SieveBlock.TIER) == MeshTier.DIAMOND, "as what it is");

        ItemStack other = new ItemStack(ModContent.FLINT_MESH);
        h.getBlockState(pos).useItemOn(other, h.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        h.assertTrue(other.getCount() == 1 && h.getBlockState(pos).getValue(SieveBlock.TIER) == MeshTier.DIAMOND, "one mesh is all");

        AABB around = new AABB(h.absolutePos(pos)).inflate(2);
        for (int block = 1; block <= 5; block++) {
            h.getBlockState(pos).useItemOn(new ItemStack(Items.DIRT), h.getLevel(), player, InteractionHand.MAIN_HAND, hit);
            for (int i = 0; i < SieveBlock.CLICKS; i++) h.getBlockState(pos).useWithoutItem(h.getLevel(), player, hit);
        }
        long pebbles = h.getLevel().getEntitiesOfClass(ItemEntity.class, around).stream()
                .filter(e -> e.getItem().is(ModContent.PEBBLE)).mapToInt(e -> e.getItem().getCount()).sum();
        h.assertTrue(pebbles == 5, "a pebble from each of five dirt: " + pebbles);

        for (MeshTier tier : MeshTier.values()) {
            BlockState state = ModContent.SIEVE.defaultBlockState().setValue(SieveBlock.MESH, true).setValue(SieveBlock.TIER, tier);
            List<ItemStack> drops = Block.getDrops(state, h.getLevel(), h.absolutePos(pos), null);
            h.assertTrue(drops.stream().filter(stack -> MeshTier.of(stack) != null).count() == 1
                    && drops.stream().anyMatch(stack -> stack.is(tier.item())), tier + " breaks into " + drops);
        }
        h.getLevel().getEntitiesOfClass(ItemEntity.class, around).forEach(ItemEntity::discard);
        player.discard();
        h.succeed();
    }

    /** What the Sieving map shows of the meshes has to be how they are made. */
    @GameTest
    public void eachMeshIsMadeFromTheOneBefore(GameTestHelper h) {
        ItemStack none = ItemStack.EMPTY;
        Item[] studs = {Items.FLINT, Items.IRON_INGOT, Items.DIAMOND};
        for (int i = 0; i < studs.length; i++) {
            ItemStack stud = new ItemStack(studs[i]), before = new ItemStack(MeshTier.values()[i].item());
            ItemStack made = crafted(h, 3, 3, List.of(none, stud, none, stud, before, stud, none, stud, none));
            h.assertTrue(made.is(MeshTier.values()[i + 1].item()), "made " + made);
        }
        h.succeed();
    }

    /** A rare find is paid for in gravel and stardust, and neither is given until there is room for both. */
    @GameTest
    public void aRareFindPaysStardustOnTop(GameTestHelper h) {
        ServerPlayer player = survivalPlayer(h);
        Inventory inventory = player.getInventory();
        h.assertTrue(QuestProgress.handIn(player, "sift_amethyst") == QuestProgress.Result.LOCKED, "before its wheel");
        inventory.setItem(0, new ItemStack(Items.GRAVEL));
        h.assertTrue(QuestProgress.handIn(player, "sift_gravel") == QuestProgress.Result.DONE, "shown");
        h.assertTrue(inventory.getItem(0).is(Items.GRAVEL), "and kept");
        inventory.setItem(0, new ItemStack(Items.AMETHYST_SHARD, 4));
        h.assertTrue(QuestProgress.handIn(player, "sift_amethyst") == QuestProgress.Result.DONE, "handed in");

        for (int slot = 0; slot < inventory.getNonEquipmentItems().size(); slot++) inventory.setItem(slot, new ItemStack(Items.STONE, 64));
        inventory.setItem(0, ItemStack.EMPTY);
        h.assertTrue(QuestProgress.claim(player, "sift_amethyst") == QuestProgress.Result.NO_ROOM, "one slot is not enough");
        inventory.setItem(1, ItemStack.EMPTY);
        h.assertTrue(QuestProgress.claim(player, "sift_amethyst") == QuestProgress.Result.DONE, "claimed");
        h.assertTrue(inventory.countItem(Items.GRAVEL) == 32 && inventory.countItem(ModContent.STARDUST) == 2,
                inventory.countItem(Items.GRAVEL) + " gravel, " + inventory.countItem(ModContent.STARDUST) + " stardust");
        player.discard();
        h.succeed();
    }

    @GameTest
    public void everyStarNamesRealItems(GameTestHelper h) {
        for (Chart.Chapter chapter : Chart.MAPS) {
            for (Chart.Quest quest : chapter.quests()) {
                for (String id : new String[] {quest.icon(), quest.reward(), quest.relic()}) {
                    h.assertTrue(id == null || BuiltInRegistries.ITEM.containsKey(Identifier.parse(id)), quest.id() + ": no item " + id);
                }
                if (quest.needs() != null) sample(h, quest.needs());
            }
        }
        h.succeed();
    }

    @GameTest
    public void everyTreeStarNamesRealItems(GameTestHelper h) {
        for (Chart.Quest quest : Chart.TREES.quests()) {
            for (String id : new String[] {quest.icon(), quest.reward()}) {
                h.assertTrue(id == null || BuiltInRegistries.ITEM.containsKey(Identifier.parse(id)), quest.id() + ": no item " + id);
            }
            if (quest.needs() != null) sample(h, quest.needs());
        }
        h.succeed();
    }

    /** The Star Trees show how each seed is made, so what they show has to make it. */
    @GameTest
    public void theSeedRecipesOnTheStarTreesAreTrue(GameTestHelper h) {
        Chart.SEEDS.forEach((seed, parts) -> {
            List<ItemStack> grid = new ArrayList<>();
            for (String part : parts) grid.add(new ItemStack(ChartItems.of(part)));
            while (grid.size() < 9) grid.add(ItemStack.EMPTY);
            ItemStack made = crafted(h, 3, 3, grid);
            h.assertTrue(made.is(ChartItems.of(seed)), parts + " makes " + made + ", not " + seed);
        });
        h.succeed();
    }

    /** A Nexium star looks at what it asks for, leaves it with the player, and pays stardust once. Any drawer will do for Drawer. */
    @GameTest
    public void aNexiumStarPaysForShowing(GameTestHelper h) {
        ServerPlayer player = survivalPlayer(h);
        Item drawer = BuiltInRegistries.ITEM.getValue(Identifier.parse("nexium:spruce_drawer_2x2"));
        h.assertTrue(QuestProgress.handIn(player, "nx_drawer") == QuestProgress.Result.NOT_ENOUGH, "lit with nothing in hand");
        player.getInventory().add(new ItemStack(drawer));
        h.assertTrue(QuestProgress.handIn(player, "nx_drawer") == QuestProgress.Result.DONE, "a spruce drawer was not taken");
        h.assertTrue(player.getInventory().countItem(drawer) == 1, "the drawer is gone");
        h.assertTrue(!QuestProgress.claimed(player).contains("nx_drawer"), "claimed before it was claimed");
        h.assertTrue(QuestProgress.claim(player, "nx_drawer") == QuestProgress.Result.DONE, "no reward");
        h.assertTrue(player.getInventory().countItem(ModContent.STARDUST) == 2,
                player.getInventory().countItem(ModContent.STARDUST) + " stardust");
        h.assertTrue(QuestProgress.claim(player, "nx_drawer") != QuestProgress.Result.DONE, "paid twice");
        h.assertTrue(QuestProgress.handIn(player, "nx_iron_barrel") == QuestProgress.Result.LOCKED, "open before chapter II");
        player.discard();
        h.succeed();
    }

    /** With the four gates lit, every star of the four Nexium maps can be lit and claimed. */
    @GameTest
    public void everyNexiumStarCanBeLit(GameTestHelper h) {
        ServerPlayer player = survivalPlayer(h);
        for (int i = 0; i < 4; i++) walk(h, player, Chart.CHAPTERS.get(i), null);
        for (Chart.Tab tab : Chart.TABS) {
            walk(h, player, tab.chapter(), null);
            for (Chart.Quest quest : tab.chapter().quests()) {
                h.assertTrue(QuestProgress.lit(player).contains(quest.id()), quest.id() + " is dark");
                h.assertTrue(QuestProgress.claimed(player).contains(quest.id()), quest.id() + " is unclaimed");
            }
        }
        player.discard();
        h.succeed();
    }

    /** A tree's own star is lit by the tree growing, so a click does nothing, and its harvests wait for it. */
    @GameTest
    public void aTreesStarIsNotLitByAClick(GameTestHelper h) {
        ServerPlayer player = survivalPlayer(h);
        h.assertTrue(QuestProgress.handIn(player, "grow_starwood") == QuestProgress.Result.NOT_ENOUGH, "lit by a click");
        h.assertTrue(QuestProgress.handIn(player, "starwood_1") == QuestProgress.Result.LOCKED, "the harvest came first");
        h.assertTrue(QuestProgress.handIn(player, "grow_ironbloom") == QuestProgress.Result.LOCKED, "open in chapter I");
        h.assertTrue(QuestProgress.lit(player).isEmpty(), "lit: " + QuestProgress.lit(player));
        player.discard();
        h.succeed();
    }

    /** An item a star would accept. */
    private static Item sample(GameTestHelper h, String needs) {
        Item item = BuiltInRegistries.ITEM.stream().filter(each -> ChartItems.matches(new ItemStack(each), needs)).findFirst().orElse(null);
        h.assertTrue(item != null, "nothing is " + needs);
        return item;
    }

    /** Hands in every star of a chapter that can be reached, and claims all of them but the named one. */
    private static void walk(GameTestHelper h, ServerPlayer player, Chart.Chapter chapter, String unclaimed) {
        for (int pass = 0; pass < chapter.quests().size(); pass++) {
            for (Chart.Quest quest : chapter.quests()) {
                if (!Chart.open(quest, QuestProgress.lit(player))) continue;
                boolean relic = quest.needs() != null && quest.needs().endsWith("_relic"); // that one has to be the real one
                if (!relic) clearButRelics(player);
                if (quest.needs() != null && !relic) {
                    Item item = sample(h, quest.needs());
                    for (int left = quest.count(); left > 0; left -= item.getDefaultMaxStackSize()) {
                        player.getInventory().add(new ItemStack(item, Math.min(left, item.getDefaultMaxStackSize())));
                    }
                }
                QuestProgress.Result lit = QuestProgress.handIn(player, quest.id());
                h.assertTrue(lit == QuestProgress.Result.DONE, quest.id() + " hand in: " + lit);
                if (quest.keeps()) {
                    int held = ChartItems.held(player.getInventory(), quest.needs());
                    h.assertTrue(held >= quest.count(), quest.id() + " took something: " + held + " left");
                    if (!Chart.paysForShowing(quest)) continue; // and there is nothing to claim
                }
                if (quest.id().equals(unclaimed)) continue;
                QuestProgress.Result claimed = QuestProgress.claim(player, quest.id());
                h.assertTrue(claimed == QuestProgress.Result.DONE, quest.id() + " claim: " + claimed);
            }
        }
    }

    /** Empties the inventory of all but the relics earlier stars gave, which later ones take. */
    private static void clearButRelics(ServerPlayer player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!stack.is(ModContent.EMBER_RELIC) && !stack.is(ModContent.CURRENT_RELIC) && !stack.is(ModContent.VOID_RELIC)
                    && !stack.is(ModContent.NOVA_RELIC)) {
                player.getInventory().setItem(slot, ItemStack.EMPTY);
            }
        }
    }

    /** Also the way of a player who lit the Ember Gate before it gave anything: the claim is made, the relic is still owed. */
    @GameTest
    public void theEmberGateGivesTheCurrentRelic(GameTestHelper h) {
        ServerPlayer player = survivalPlayer(h);
        walk(h, player, Chart.CHAPTERS.getFirst(), null);
        walk(h, player, Chart.CHAPTERS.get(1), "embergate");
        player.getInventory().clearContent();
        h.assertTrue(QuestProgress.claim(player, "embergate") == QuestProgress.Result.DONE, "claimed");
        h.assertTrue(player.getInventory().countItem(Items.DIAMOND) == 1, "a diamond");
        h.assertTrue(player.getInventory().countItem(ModContent.CURRENT_RELIC) == 1, "and the relic");
        player.getInventory().clearContent();
        h.assertTrue(QuestProgress.claim(player, "embergate") == QuestProgress.Result.DONE, "another relic");
        h.assertTrue(player.getInventory().countItem(ModContent.CURRENT_RELIC) == 1, "the relic is back");
        h.assertTrue(player.getInventory().countItem(Items.DIAMOND) == 0, "but no second diamond");
        h.assertTrue(QuestProgress.handIn(player, "spark") == QuestProgress.Result.DONE, "chapter III opens");
        h.assertTrue(QuestProgress.claim(player, "embergate") == QuestProgress.Result.ALREADY, "nothing more once it is used");
        player.discard();
        h.succeed();
    }

    @GameTest
    public void theWholeChartCanBeWalked(GameTestHelper h) {
        ServerPlayer player = survivalPlayer(h);
        for (Chart.Chapter chapter : Chart.CHAPTERS) walk(h, player, chapter, null);
        int stars = Chart.CHAPTERS.stream().mapToInt(chapter -> chapter.quests().size()).sum();
        h.assertTrue(QuestProgress.lit(player).size() == stars, "lit " + QuestProgress.lit(player).size() + " of " + stars);
        h.assertTrue(player.getInventory().countItem(ModContent.EMBER_RELIC) == 0, "the ember relic was used up");
        h.assertTrue(player.getInventory().countItem(ModContent.CURRENT_RELIC) == 0, "and the current relic");
        h.assertTrue(player.getInventory().countItem(ModContent.VOID_RELIC) == 0, "and the void relic");
        h.assertTrue(player.getInventory().countItem(ModContent.NOVA_RELIC) == 0, "and the nova relic");
        player.discard();
        h.succeed();
    }

    @GameTest
    public void theGateGivesItsRelicAndAnotherIfItIsLost(GameTestHelper h) {
        ServerPlayer player = survivalPlayer(h);
        walk(h, player, Chart.CHAPTERS.getFirst(), "gate");
        for (int slot = 0; slot < 36; slot++) player.getInventory().setItem(slot, new ItemStack(Items.STONE, 64));
        player.getInventory().setItem(0, ItemStack.EMPTY);
        h.assertTrue(QuestProgress.claim(player, "gate") == QuestProgress.Result.NO_ROOM, "one slot is not enough for two things");
        h.assertTrue(player.getInventory().countItem(Items.DIAMOND) == 0, "so nothing was given");
        player.getInventory().setItem(1, ItemStack.EMPTY);
        h.assertTrue(QuestProgress.claim(player, "gate") == QuestProgress.Result.DONE, "claimed");
        h.assertTrue(player.getInventory().countItem(Items.DIAMOND) == 1, "a diamond");
        h.assertTrue(player.getInventory().countItem(ModContent.EMBER_RELIC) == 1, "and the relic");
        h.assertTrue(QuestProgress.claim(player, "gate") == QuestProgress.Result.ALREADY, "not while it is held");

        player.getInventory().clearContent(); // lost, or claimed back when there was no relic yet
        h.assertTrue(QuestProgress.claim(player, "gate") == QuestProgress.Result.DONE, "another relic");
        h.assertTrue(player.getInventory().countItem(ModContent.EMBER_RELIC) == 1, "the relic is back");
        h.assertTrue(player.getInventory().countItem(Items.DIAMOND) == 0, "but no second diamond");

        h.assertTrue(QuestProgress.handIn(player, "relic") == QuestProgress.Result.DONE, "chapter II opens");
        h.assertTrue(QuestProgress.claim(player, "gate") == QuestProgress.Result.ALREADY, "nothing more once it is used");
        player.discard();
        h.succeed();
    }

    private static ItemStack crafted(GameTestHelper h, int width, int height, List<ItemStack> grid) {
        CraftingInput input = CraftingInput.of(width, height, grid);
        var recipe = h.getLevel().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, h.getLevel());
        h.assertTrue(recipe.isPresent(), "nothing is made from " + grid);
        return recipe.get().value().assemble(input);
    }

    /** Also catches a recipe of Nexium's or the game's taking the same shape. */
    @GameTest
    public void theNewRecipesMakeWhatTheyShould(GameTestHelper h) {
        ItemStack plank = new ItemStack(Items.OAK_PLANKS), copper = new ItemStack(Items.COPPER_INGOT),
                cobble = new ItemStack(Items.COBBLESTONE), none = ItemStack.EMPTY;
        h.assertTrue(crafted(h, 3, 3, List.of(plank, none, plank, plank, none, plank, plank, copper, plank))
                .is(ModContent.DEW_BARREL.asItem()), "dew barrel");
        h.assertTrue(crafted(h, 3, 3, List.of(cobble, none, cobble, cobble, none, cobble, cobble, cobble, cobble))
                .is(ModContent.CRUCIBLE.asItem()), "crucible");
        ItemStack iron = new ItemStack(Items.IRON_INGOT), red = new ItemStack(Items.REDSTONE), hopper = new ItemStack(Items.HOPPER),
                sieve = new ItemStack(ModContent.SIEVE);
        h.assertTrue(crafted(h, 3, 3, List.of(iron, hopper, iron, red, sieve, red, iron, copper, iron))
                .is(ModContent.AUTO_SIEVE.asItem()), "auto sieve");
        Object[][] seeds = {{Items.IRON_NUGGET, ModContent.IRON_SAPLING}, {Items.COPPER_NUGGET, ModContent.COPPER_SAPLING},
                {Items.GOLD_NUGGET, ModContent.GOLD_SAPLING}};
        for (Object[] seed : seeds) {
            ItemStack nugget = new ItemStack((Item) seed[0]);
            ItemStack out = crafted(h, 3, 2, List.of(new ItemStack(ModContent.STONE_SAPLING), nugget, nugget, nugget, nugget, none));
            h.assertTrue(out.is(((Block) seed[1]).asItem()), "seed from " + seed[0] + " is " + out);
        }

        ItemStack stone = new ItemStack(ModContent.STONE_SAPLING), emerald = new ItemStack(Items.EMERALD),
                chip = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("nexium:diamond_nugget")));
        h.assertTrue(crafted(h, 3, 2, List.of(stone, chip, chip, chip, chip, none)).is(ModContent.DIAMOND_SAPLING.asItem()), "diamond seed");
        h.assertTrue(crafted(h, 2, 1, List.of(stone, emerald)).is(ModContent.EMERALD_SAPLING.asItem()), "emerald seed");
        ItemStack rod = new ItemStack(Items.BLAZE_ROD), gem = new ItemStack(Items.DIAMOND), dark = new ItemStack(Items.OBSIDIAN);
        h.assertTrue(crafted(h, 3, 3, List.of(rod, gem, rod, dark, dark, dark, dark, dark, dark)).is(Items.END_PORTAL_FRAME), "portal frame");
        ItemStack packed = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("nexium:compressed_cobblestone")));
        h.assertTrue(crafted(h, 3, 3, List.of(new ItemStack(Items.IRON_BLOCK), new ItemStack(Items.NETHER_STAR),
                new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("minecraft:copper_block"))), packed, new ItemStack(ModContent.STAR_SAPLING), new ItemStack(Items.GOLD_BLOCK),
                new ItemStack(Items.DIAMOND_BLOCK), new ItemStack(ModContent.STARDUST), new ItemStack(Items.EMERALD_BLOCK)))
                .is(ModContent.SUPERNOVA_SAPLING.asItem()), "supernova seed");
        h.succeed();
    }

    @GameTest
    public void aStarThatOnlyLooksLeavesTheThingAsItWas(GameTestHelper h) {
        ServerPlayer player = survivalPlayer(h);
        for (int i = 0; i < 4; i++) walk(h, player, Chart.CHAPTERS.get(i), null);
        h.assertTrue(QuestProgress.handIn(player, "novarelic") == QuestProgress.Result.DONE, "chapter V opens");
        player.getInventory().clearContent();
        ItemStack tool = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("nexium:netherite_aiot")));
        tool.set(DataComponents.CUSTOM_NAME, Component.literal("Old Faithful"));
        ItemStack before = tool.copy();
        player.getInventory().add(tool);
        h.assertTrue(QuestProgress.handIn(player, "oldtool") == QuestProgress.Result.DONE, "lit");
        h.assertTrue(player.getInventory().contains(stack -> ItemStack.isSameItemSameComponents(stack, before)), "the same tool");
        h.assertTrue(QuestProgress.claim(player, "oldtool") == QuestProgress.Result.ALREADY, "and nothing to claim");
        player.discard();
        h.succeed();
    }

    @GameTest
    public void theSeedStarTakesTheSeedOrTheHeart(GameTestHelper h) {
        String needs = Chart.find("novaseed").needs();
        h.assertTrue(ChartItems.matches(new ItemStack(ModContent.SUPERNOVA_SAPLING), needs), "the seed");
        h.assertTrue(ChartItems.matches(new ItemStack(ModContent.SUPERNOVA_HEART), needs), "the heart");
        h.succeed();
    }

    /** Blocked, the seed waits; cleared, it opens into the whole tree. */
    @GameTest(padding = 16, skyAccess = true)
    public void theSupernovaSeedGrowsItsTreeWhereThereIsRoom(GameTestHelper h) {
        BlockPos pos = new BlockPos(4, 2, 4), inTheWay = pos.offset(1, 3, 1);
        h.setBlock(pos.below(), Blocks.DIRT);
        h.setBlock(pos, ModContent.SUPERNOVA_SAPLING);
        h.setBlock(inTheWay, Blocks.STONE);
        SaplingBlock sapling = (SaplingBlock) ModContent.SUPERNOVA_SAPLING;
        ServerLevel level = h.getLevel();
        for (int stage = 0; stage < 3; stage++) sapling.advanceTree(level, h.absolutePos(pos), h.getBlockState(pos), level.getRandom());
        h.assertTrue(h.getBlockState(pos).is(ModContent.SUPERNOVA_SAPLING), "waiting for room");
        h.setBlock(inTheWay, Blocks.AIR);
        sapling.advanceTree(level, h.absolutePos(pos), h.getBlockState(pos), level.getRandom());
        for (SupernovaShape.At at : SupernovaShape.LOGS) {
            h.assertTrue(h.getBlockState(pos.offset(at.x(), at.y(), at.z())).is(ModContent.SUPERNOVA_LOG), "wood at " + at);
        }
        for (SupernovaShape.At at : SupernovaShape.LEAVES) {
            h.assertTrue(h.getBlockState(pos.offset(at.x(), at.y(), at.z())).is(ModContent.SUPERNOVA_LEAVES), "leaves at " + at);
        }
        SupernovaShape.At heart = SupernovaShape.HEART;
        h.assertTrue(h.getBlockState(pos.offset(heart.x(), heart.y(), heart.z())).is(ModContent.SUPERNOVA_HEART), "the heart");
        h.succeed();
    }

    @GameTest
    public void aBrokenHeartGoesStraightToThePlayer(GameTestHelper h) {
        BlockPos pos = new BlockPos(1, 3, 1);
        h.setBlock(pos, ModContent.SUPERNOVA_HEART);
        ServerPlayer player = survivalPlayer(h);
        player.gameMode.destroyBlock(h.absolutePos(pos));
        h.assertTrue(h.getBlockState(pos).isAir(), "broken");
        h.assertTrue(player.getInventory().countItem(ModContent.SUPERNOVA_HEART.asItem()) == 1, "in the inventory");
        List<ItemEntity> items = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(pos)).inflate(3));
        h.assertTrue(items.stream().noneMatch(e -> e.getItem().is(ModContent.SUPERNOVA_HEART.asItem())), "nothing left to fall");
        player.discard();
        h.succeed();
    }

    @GameTest
    public void supernovaLeavesGiveStardust(GameTestHelper h) {
        Set<String> crook = leafDrops(h, ModContent.SUPERNOVA_LEAVES, new ItemStack(ModContent.WOODEN_CROOK));
        h.assertTrue(crook.equals(Set.of("stardust")), "crook drops: " + crook);
        Set<String> shears = leafDrops(h, ModContent.SUPERNOVA_LEAVES, new ItemStack(Items.SHEARS));
        h.assertTrue(shears.equals(Set.of("supernova_leaves")), "shears: " + shears);
        h.succeed();
    }

    @GameTest
    public void everyTrophySlotNamesRealThings(GameTestHelper h) {
        for (Trophies.Slot slot : Trophies.SLOTS) {
            h.assertTrue(BuiltInRegistries.ITEM.containsKey(Identifier.parse(slot.icon())), slot.id() + " icon " + slot.icon());
            if (slot.reward() != null) {
                h.assertTrue(BuiltInRegistries.ITEM.containsKey(Identifier.parse(slot.reward())), slot.id() + " reward");
            }
        }
        for (String farm : Trophies.FARMS) h.assertTrue(BuiltInRegistries.ITEM.containsKey(Identifier.parse(farm)), farm);
        for (String seed : Trophies.ORCHARD) {
            h.assertTrue(BuiltInRegistries.BLOCK.getValue(Identifier.parse(seed)) instanceof StarSapling, seed);
        }
        h.succeed();
    }

    @GameTest
    public void aGatesTrophyIsClaimedOnTheWallOnce(GameTestHelper h) {
        ServerPlayer player = survivalPlayer(h);
        h.assertTrue(TrophyProgress.claim(player, "trophy_driftwood") == QuestProgress.Result.LOCKED, "not earned yet");
        walk(h, player, Chart.CHAPTERS.getFirst(), null);
        TrophyProgress.update(player);
        Set<String> lit = TrophyProgress.lit(player);
        h.assertTrue(lit.contains("trophy_driftwood") && !lit.contains("trophy_ember"), "lit: " + lit);
        h.assertTrue(TrophyProgress.claim(player, "sifter") == QuestProgress.Result.UNKNOWN, "a haul gives nothing");
        h.assertTrue(TrophyProgress.claim(player, "trophy_supernova") == QuestProgress.Result.UNKNOWN, "New Dawn gives that one");
        player.getInventory().clearContent();
        for (int slot = 0; slot < 36; slot++) player.getInventory().setItem(slot, new ItemStack(Items.STONE, 64));
        h.assertTrue(TrophyProgress.claim(player, "trophy_driftwood") == QuestProgress.Result.NO_ROOM, "full inventory");
        player.getInventory().setItem(0, ItemStack.EMPTY);
        h.assertTrue(TrophyProgress.claim(player, "trophy_driftwood") == QuestProgress.Result.DONE, "claimed");
        h.assertTrue(TrophyProgress.claim(player, "trophy_driftwood") == QuestProgress.Result.ALREADY, "only once");
        h.assertTrue(player.getInventory().countItem(ModContent.DRIFTWOOD_TROPHY.asItem()) == 1, "one trophy");
        player.discard();
        h.succeed();
    }

    @GameTest
    public void aPlayersOwnDeedsLightTheirSlots(GameTestHelper h) {
        ServerPlayer player = survivalPlayer(h);
        TrophyProgress.update(player);
        h.assertTrue(TrophyProgress.lit(player).isEmpty(), "nothing yet: " + TrophyProgress.lit(player));

        player.awardStat(Stats.ENTITY_KILLED.get(EntityTypes.WITHER));
        TrophyProgress.update(player);
        h.assertTrue(TrophyProgress.lit(player).equals(Set.of("wither_down")), "after the Wither: " + TrophyProgress.lit(player));

        // Blocks of every kind add up, and only blocks count as placed
        player.awardStat(Stats.BLOCK_MINED.get(Blocks.COBBLESTONE), 9_999);
        h.assertTrue(value(player, "miner") == 9_999, "mined " + value(player, "miner"));
        player.awardStat(Stats.BLOCK_MINED.get(Blocks.STONE));
        player.awardStat(Stats.ITEM_USED.get(Items.COBBLESTONE), 5);
        player.awardStat(Stats.ITEM_USED.get(Items.DIAMOND_PICKAXE), 70);
        h.assertTrue(value(player, "builder") == 5, "placed " + value(player, "builder"));
        player.awardStat(Stats.CUSTOM.get(Stats.WALK_ONE_CM), 100_000);
        player.awardStat(Stats.CUSTOM.get(Stats.AVIATE_ONE_CM), 23_000);
        player.awardStat(Stats.CUSTOM.get(Stats.FALL_ONE_CM), 5_000_000);
        h.assertTrue(value(player, "traveller") == 123_000, "travelled " + value(player, "traveller"));
        TrophyProgress.update(player);
        h.assertTrue(TrophyProgress.lit(player).contains("miner"), "ten thousand mined");

        for (int i = 0; i < 7; i++) {
            Item farm = BuiltInRegistries.ITEM.getValue(Identifier.parse(Trophies.FARMS.get(i)));
            player.getInventory().setItem(i, new ItemStack(farm));
        }
        TrophyProgress.update(player);
        h.assertTrue(value(player, "farmhand") == 7, "farms " + value(player, "farmhand"));
        player.getInventory().clearContent(); // had once is enough
        player.awardStat(Stats.ITEM_USED.get(BuiltInRegistries.ITEM.getValue(Identifier.parse("nexium:gem_farm"))));
        TrophyProgress.update(player);
        h.assertTrue(TrophyProgress.lit(player).contains("farmhand"), "an eighth, set down: " + value(player, "farmhand"));

        var beacon = h.getLevel().getServer().getAdvancements().get(Identifier.withDefaultNamespace("nether/create_full_beacon"));
        h.assertTrue(beacon != null, "the full beacon advancement is there");
        for (String criterion : beacon.value().criteria().keySet()) player.getAdvancements().award(beacon, criterion);
        TrophyProgress.update(player);
        h.assertTrue(TrophyProgress.lit(player).contains("full_beacon"), "a full beacon");
        h.assertTrue(!TrophyProgress.lit(player).contains("dragon_down"), "the dragon still stands");
        player.discard();
        h.succeed();
    }

    private static int value(ServerPlayer player, String slot) {
        return TrophyProgress.value(player, Trophies.find(slot));
    }

    @GameTest
    public void aTrophyTurnsToWhoeverSetsItDown(GameTestHelper h) {
        ServerPlayer player = survivalPlayer(h);
        BlockPos pos = h.absolutePos(new BlockPos(1, 1, 1));
        for (Direction looking : new Direction[] {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
            player.setYRot(looking.toYRot());
            ItemStack stack = new ItemStack(ModContent.CURRENT_TROPHY);
            BlockPlaceContext context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack,
                    new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            BlockState placed = ModContent.CURRENT_TROPHY.getStateForPlacement(context);
            h.assertTrue(placed.getValue(TrophyBlock.FACING) == looking.getOpposite(), "looking " + looking + ": " + placed);
        }
        player.discard();
        h.succeed();
    }

    @GameTest
    public void trophiesDropThemselves(GameTestHelper h) {
        BlockPos pos = h.absolutePos(new BlockPos(1, 1, 1));
        for (Block trophy : new Block[] {ModContent.DRIFTWOOD_TROPHY, ModContent.EMBER_TROPHY, ModContent.CURRENT_TROPHY,
                ModContent.VOID_TROPHY}) {
            List<ItemStack> drops = Block.getDrops(trophy.defaultBlockState(), h.getLevel(), pos, null, null,
                    new ItemStack(Items.IRON_PICKAXE));
            h.assertTrue(drops.size() == 1 && drops.getFirst().is(trophy.asItem()), trophy + " drops " + drops);
        }
        h.succeed();
    }

    /** Only a Starseed Skies world counts toward New Dawn, and this test world is not one. */
    @GameTest
    public void otherWorldsCountForNoNewDawn(GameTestHelper h) {
        h.assertTrue(SkyStart.finish(h.getLevel().getServer()) == 0, "nothing counted");
        h.assertTrue(SkyStart.dawn(h.getLevel()) == 0, "and no bonus here");
        h.succeed();
    }

    @GameTest
    public void gemLeavesGiveTheirGemsAndSeeds(GameTestHelper h) {
        Object[][] trees = {{ModContent.DIAMOND_LEAVES, "diamond_nugget", "diamond"}, {ModContent.EMERALD_LEAVES, "emerald", "emerald"}};
        for (Object[] tree : trees) {
            String seed = tree[2] + "_sapling";
            // The emerald is rare: 300 breaks miss a 3 in 100 chance about once in ten thousand runs, so break three times as many
            Set<String> crook = new HashSet<>();
            for (int i = 0; i < 3; i++) crook.addAll(leafDrops(h, (Block) tree[0], new ItemStack(ModContent.WOODEN_CROOK)));
            h.assertTrue(crook.equals(Set.of((String) tree[1], seed)), "crook drops: " + crook);
            Set<String> shears = leafDrops(h, (Block) tree[0], new ItemStack(Items.SHEARS));
            h.assertTrue(shears.equals(Set.of(tree[2] + "_leaves")), "shears: " + shears);
        }
        h.succeed();
    }

    @GameTest(padding = 8, skyAccess = true)
    public void diamondbloomGrows(GameTestHelper h) {
        grows(h, ModContent.DIAMOND_SAPLING, ModContent.DIAMOND_LEAVES);
    }

    @GameTest(padding = 8, skyAccess = true)
    public void emeraldbloomGrows(GameTestHelper h) {
        grows(h, ModContent.EMERALD_SAPLING, ModContent.EMERALD_LEAVES);
    }

    /** A player who has already claimed the Current Gate, back when it gave no relic, is owed one. */
    @GameTest
    public void theCurrentGateGivesTheVoidRelic(GameTestHelper h) {
        ServerPlayer player = survivalPlayer(h);
        for (int i = 0; i < 2; i++) walk(h, player, Chart.CHAPTERS.get(i), null);
        walk(h, player, Chart.CHAPTERS.get(2), "currentgate");
        player.getInventory().clearContent();
        h.assertTrue(QuestProgress.claim(player, "currentgate") == QuestProgress.Result.DONE, "claimed");
        h.assertTrue(player.getInventory().countItem(Items.DIAMOND) == 1, "a diamond");
        h.assertTrue(player.getInventory().countItem(ModContent.VOID_RELIC) == 1, "and the relic");
        player.getInventory().clearContent();
        h.assertTrue(QuestProgress.claim(player, "currentgate") == QuestProgress.Result.DONE, "another relic");
        h.assertTrue(player.getInventory().countItem(ModContent.VOID_RELIC) == 1, "the relic is back");
        h.assertTrue(QuestProgress.handIn(player, "voidrelic") == QuestProgress.Result.DONE, "chapter IV opens");
        player.discard();
        h.succeed();
    }

    @GameTest
    public void aNewStarseedWorldHasAVoidNetherThatIsNotExperimental(GameTestHelper h) {
        var preset = h.getLevel().registryAccess().lookupOrThrow(Registries.WORLD_PRESET)
                .getValueOrThrow(ResourceKey.create(Registries.WORLD_PRESET, StarseedSkies.id("starseed")));
        WorldDimensions dimensions = preset.createWorldDimensions();
        var nether = dimensions.get(LevelStem.NETHER).orElseThrow().generator();
        h.assertTrue(nether instanceof VoidNetherGenerator, "the Nether is made by " + nether);
        Lifecycle lifecycle = dimensions.bake(new MappedRegistry<>(Registries.LEVEL_STEM, Lifecycle.stable())).lifecycle();
        h.assertTrue(lifecycle == Lifecycle.stable(), "the game would call this world " + lifecycle);
        h.succeed();
    }

    /** The test world makes no structures, so the way has nothing to point at. The client test finds a real fortress. */
    @GameTest
    public void noFortressIsFoundWhereNoStructuresAreMade(GameTestHelper h) {
        var server = h.getLevel().getServer();
        h.assertTrue(!server.getWorldGenSettings().options().generateStructures(), "the test world makes structures");
        BlockPos found = FortressFinder.nearest(server.getLevel(Level.NETHER), BlockPos.ZERO);
        h.assertTrue(found == null, "found a fortress at " + found);
        h.succeed();
    }

    /** Frames can only be lifted in a Starseed world, which this test world is not: the client test does the lifting. */
    @GameTest
    public void portalFramesElsewhereAreLeftAlone(GameTestHelper h) {
        BlockPos pos = new BlockPos(1, 1, 1);
        h.setBlock(pos, Blocks.END_PORTAL_FRAME);
        ServerPlayer player = survivalPlayer(h);
        player.setShiftKeyDown(true);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(h.absolutePos(pos)), Direction.UP, h.absolutePos(pos), false);
        player.gameMode.useItemOn(player, h.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
        h.assertTrue(h.getBlockState(pos).is(Blocks.END_PORTAL_FRAME), "still there");
        player.discard();
        h.succeed();
    }

    @GameTest
    public void metalLeavesGiveTheirNuggetsAndSeeds(GameTestHelper h) {
        Object[][] trees = {{ModContent.IRON_LEAVES, "iron"}, {ModContent.COPPER_LEAVES, "copper"}, {ModContent.GOLD_LEAVES, "gold"}};
        for (Object[] tree : trees) {
            Set<String> crook = leafDrops(h, (Block) tree[0], new ItemStack(ModContent.WOODEN_CROOK));
            h.assertTrue(crook.equals(Set.of(tree[1] + "_nugget", tree[1] + "_sapling")), "crook drops: " + crook);
            Set<String> shears = leafDrops(h, (Block) tree[0], new ItemStack(Items.SHEARS));
            h.assertTrue(shears.equals(Set.of(tree[1] + "_leaves")), "shears: " + shears);
        }
        h.succeed();
    }

    private void grows(GameTestHelper h, Block seed, Block leaves) {
        BlockPos pos = new BlockPos(4, 2, 4);
        h.setBlock(pos.below(), Blocks.DIRT);
        h.setBlock(pos, seed);
        ServerLevel level = h.getLevel();
        for (int stage = 0; stage < 2; stage++) {
            ((SaplingBlock) seed).advanceTree(level, h.absolutePos(pos), h.getBlockState(pos), level.getRandom());
        }
        h.assertTrue(h.getBlockState(pos).is(ModContent.STAR_LOG), "trunk grew where the seed was");
        boolean crown = BlockPos.betweenClosedStream(pos.offset(-2, 1, -2), pos.offset(2, 6, 2))
                .anyMatch(at -> h.getBlockState(at).is(leaves));
        h.assertTrue(crown, "with its own leaves");
        h.succeed();
    }

    @GameTest(padding = 8, skyAccess = true)
    public void ironbloomGrows(GameTestHelper h) {
        grows(h, ModContent.IRON_SAPLING, ModContent.IRON_LEAVES);
    }

    @GameTest(padding = 8, skyAccess = true)
    public void copperbloomGrows(GameTestHelper h) {
        grows(h, ModContent.COPPER_SAPLING, ModContent.COPPER_LEAVES);
    }

    @GameTest(padding = 8, skyAccess = true)
    public void goldbloomGrows(GameTestHelper h) {
        grows(h, ModContent.GOLD_SAPLING, ModContent.GOLD_LEAVES);
    }

    private static void use(GameTestHelper h, ServerPlayer player, BlockPos pos, ItemStack held) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(h.absolutePos(pos)), Direction.UP, h.absolutePos(pos), false);
        h.getBlockState(pos).useItemOn(held, h.getLevel(), player, InteractionHand.MAIN_HAND, hit);
    }

    // The next two wait out the real minute, so they also show the timers are started

    @GameTest(maxTicks = 2600)
    public void aDewBarrelFillsInAMinuteAndAgainOnceEmptied(GameTestHelper h) {
        BlockPos pos = new BlockPos(1, 1, 1);
        h.setBlock(pos, ModContent.DEW_BARREL);
        ServerPlayer player = survivalPlayer(h);
        use(h, player, pos, new ItemStack(Items.BUCKET));
        h.assertTrue(player.getMainHandItem().is(Items.BUCKET), "nothing to take yet");
        h.runAfterDelay(DewBarrelBlock.FILL_TICKS - 100, () -> h.assertBlockProperty(pos, DewBarrelBlock.FULL, false));
        h.runAfterDelay(DewBarrelBlock.FILL_TICKS + 2, () -> {
            h.assertBlockProperty(pos, DewBarrelBlock.FULL, true);
            use(h, player, pos, new ItemStack(Items.BUCKET));
            h.assertTrue(player.getMainHandItem().is(Items.WATER_BUCKET), "a bucket of water");
            h.assertBlockProperty(pos, DewBarrelBlock.FULL, false);
        });
        h.runAfterDelay(2L * DewBarrelBlock.FILL_TICKS + 6, () -> {
            h.assertBlockProperty(pos, DewBarrelBlock.FULL, true);
            player.discard();
            h.succeed();
        });
    }

    @GameTest(maxTicks = 1400)
    public void aCrucibleMeltsSixteenCobblestoneOverAFlame(GameTestHelper h) {
        BlockPos hot = new BlockPos(1, 2, 1), cold = new BlockPos(3, 2, 1), unlit = new BlockPos(5, 2, 1);
        ServerPlayer player = survivalPlayer(h);
        for (BlockPos pos : List.of(hot, cold, unlit)) {
            h.setBlock(pos.below(2), Blocks.STONE);
            h.setBlock(pos, ModContent.CRUCIBLE);
        }
        h.setBlock(unlit.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        ItemStack cobble = new ItemStack(Items.COBBLESTONE, 20);
        for (int i = 0; i < 20; i++) use(h, player, hot, cobble);
        h.assertBlockProperty(hot, CrucibleBlock.COBBLE, CrucibleBlock.COBBLE_NEEDED);
        h.assertTrue(cobble.getCount() == 4, "sixteen taken, " + cobble.getCount() + " left");
        for (BlockPos pos : List.of(cold, unlit)) {
            ItemStack more = new ItemStack(Items.COBBLESTONE, 16);
            for (int i = 0; i < 16; i++) use(h, player, pos, more);
        }
        h.setBlock(hot.below(), Blocks.TORCH); // the flame may come after the cobblestone
        h.runAfterDelay(CrucibleBlock.MELT_TICKS - 100, () -> h.assertBlockProperty(hot, CrucibleBlock.LAVA, false));
        h.runAfterDelay(CrucibleBlock.MELT_TICKS + 2, () -> {
            h.assertBlockProperty(hot, CrucibleBlock.LAVA, true);
            h.assertBlockProperty(cold, CrucibleBlock.LAVA, false);
            h.assertBlockProperty(unlit, CrucibleBlock.LAVA, false);
            use(h, player, hot, new ItemStack(Items.BUCKET));
            h.assertTrue(player.getMainHandItem().is(Items.LAVA_BUCKET), "a bucket of lava");
            h.assertBlockProperty(hot, CrucibleBlock.LAVA, false);
            h.assertBlockProperty(hot, CrucibleBlock.COBBLE, 0);
            player.discard();
            h.succeed();
        });
    }

    @GameTest
    public void aBrokenCrucibleGivesBackItsCobblestone(GameTestHelper h) {
        BlockPos pos = h.absolutePos(new BlockPos(1, 1, 1));
        BlockState held = ModContent.CRUCIBLE.defaultBlockState().setValue(CrucibleBlock.COBBLE, 5);
        List<ItemStack> drops = Block.getDrops(held, h.getLevel(), pos, null, null, ItemStack.EMPTY);
        h.assertTrue(drops.stream().anyMatch(s -> s.is(ModContent.CRUCIBLE.asItem())), "the crucible: " + drops);
        h.assertTrue(drops.stream().filter(s -> s.is(Items.COBBLESTONE)).mapToInt(ItemStack::getCount).sum() == 5, "five back: " + drops);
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

    /** A star lit before a restart must still be lit after it: see {@link SavedDataCheck}. */
    @GameTest
    public void everythingSavedOnAPlayerIsKnownBeforeAnyoneJoins(GameTestHelper h) {
        h.assertTrue(SavedDataCheck.missing != null, Component.literal("no server start was seen"));
        h.assertTrue(SavedDataCheck.missing.isEmpty(), Component.literal("not there as the server started: " + SavedDataCheck.missing));
        h.succeed();
    }

    @GameTest
    public void theShopTakesStardustAndGivesTheThing(GameTestHelper h) {
        ServerPlayer player = survivalPlayer(h);
        Inventory inventory = player.getInventory();
        inventory.clearContent();
        inventory.add(new ItemStack(ModContent.STARDUST, 40));
        h.assertTrue(ShopSales.buy(player, "minecraft:angler_pottery_sherd") == QuestProgress.Result.DONE, "a sherd for 16");
        h.assertTrue(inventory.countItem(Items.ANGLER_POTTERY_SHERD) == 1 && inventory.countItem(ModContent.STARDUST) == 24, "paid");
        h.assertTrue(ShopSales.buy(player, "minecraft:sentry_armor_trim_smithing_template") == QuestProgress.Result.NOT_ENOUGH,
                "a trim is 64");
        h.assertTrue(ShopSales.buy(player, "minecraft:nether_star") == QuestProgress.Result.UNKNOWN, "not sold");
        h.assertTrue(inventory.countItem(ModContent.STARDUST) == 24, "nothing taken");
        h.assertTrue(ShopSales.buy(player, "minecraft:dirt") == QuestProgress.Result.DONE, "dirt by the stack");
        h.assertTrue(inventory.countItem(Items.DIRT) == 64 && inventory.countItem(ModContent.STARDUST) == 8, "64 dirt for 16");
        player.discard();
        h.succeed();
    }

    /** Paying can empty the very slot the thing goes into; with no slot for it, the stardust stays. */
    @GameTest
    public void theShopSellsOnlyWhereThereIsRoom(GameTestHelper h) {
        ServerPlayer player = survivalPlayer(h);
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < 36; slot++) inventory.setItem(slot, new ItemStack(Items.STONE, 64));
        inventory.setItem(0, new ItemStack(ModContent.STARDUST, 32));
        h.assertTrue(ShopSales.buy(player, "minecraft:angler_pottery_sherd") == QuestProgress.Result.NO_ROOM, "16 stay in the slot");
        h.assertTrue(inventory.getItem(0).getCount() == 32, "nothing taken");
        inventory.setItem(0, new ItemStack(ModContent.STARDUST, 16));
        h.assertTrue(ShopSales.buy(player, "minecraft:angler_pottery_sherd") == QuestProgress.Result.DONE, "the slot is freed");
        h.assertTrue(inventory.getItem(0).is(Items.ANGLER_POTTERY_SHERD), "into the freed slot: " + inventory.getItem(0));
        player.discard();
        h.succeed();
    }

    @GameTest
    public void everythingInTheShopIsARealThing(GameTestHelper h) {
        for (Shop.Stall stall : Shop.STALLS) {
            for (Shop.Ware ware : stall.wares()) {
                h.assertTrue(BuiltInRegistries.ITEM.containsKey(Identifier.parse(ware.item())), ware.item());
            }
        }
        h.succeed();
    }

    @GameTest
    public void aFilledBountyPaysAndAnotherTakesItsPlace(GameTestHelper h) {
        ServerPlayer player = survivalPlayer(h);
        Inventory inventory = player.getInventory();
        inventory.clearContent();
        List<Bounties.Job> board = BountyBoard.jobs(player);
        h.assertTrue(board.size() == Bounties.SIZE && board.stream().allMatch(job -> job.chapter() == 1), "six first jobs: " + board);
        h.assertTrue(BountyBoard.jobs(player).equals(board), "the same jobs stay up");
        Bounties.Job job = board.get(2);
        Item asked = ChartItems.of(job.item());
        h.assertTrue(BountyBoard.handIn(player, job.key()) == QuestProgress.Result.NOT_ENOUGH, "with nothing");
        h.assertTrue(BountyBoard.handIn(player, "minecraft:nether_star*1") == QuestProgress.Result.UNKNOWN, "not on the board");
        give(inventory, asked, job.count() + 3);
        h.assertTrue(BountyBoard.handIn(player, job.key()) == QuestProgress.Result.DONE, "filled");
        h.assertTrue(inventory.countItem(asked) == 3, "took what it asked for");
        h.assertTrue(inventory.countItem(ModContent.STARDUST) == job.pay(), "paid " + job.pay());
        List<Bounties.Job> after = BountyBoard.jobs(player);
        h.assertTrue(!after.get(2).item().equals(job.item()), "another in its place");
        for (int place = 0; place < Bounties.SIZE; place++) {
            h.assertTrue(place == 2 || after.get(place).equals(board.get(place)), "the others stay");
        }
        h.assertTrue(BountyBoard.filled(player) == 1, "counted");
        player.discard();
        h.succeed();
    }

    @GameTest
    public void swappingABountyCostsStardust(GameTestHelper h) {
        ServerPlayer player = survivalPlayer(h);
        Inventory inventory = player.getInventory();
        inventory.clearContent();
        Bounties.Job job = BountyBoard.jobs(player).get(0);
        inventory.add(new ItemStack(ModContent.STARDUST, 1));
        h.assertTrue(BountyBoard.swap(player, job.key()) == QuestProgress.Result.NOT_ENOUGH, "it costs 2");
        inventory.add(new ItemStack(ModContent.STARDUST, 4));
        h.assertTrue(BountyBoard.swap(player, job.key()) == QuestProgress.Result.DONE, "swapped");
        h.assertTrue(inventory.countItem(ModContent.STARDUST) == 3, "for 2");
        h.assertTrue(!BountyBoard.jobs(player).get(0).item().equals(job.item()), "for another thing");
        h.assertTrue(BountyBoard.swap(player, job.key()) == QuestProgress.Result.UNKNOWN, "it is gone");
        h.assertTrue(BountyBoard.filled(player) == 0, "a swap fills nothing");
        player.discard();
        h.succeed();
    }

    /** With no slot for the stardust, nothing is taken and the job stays. */
    @GameTest
    public void aBountyIsFilledOnlyWhereThereIsRoomToPay(GameTestHelper h) {
        ServerPlayer player = survivalPlayer(h);
        Inventory inventory = player.getInventory();
        inventory.clearContent();
        // A job for less than a stack, so that handing in can leave its slot taken
        for (int tries = 0; BountyBoard.jobs(player).get(0).count() >= 64; tries++) {
            h.assertTrue(tries < 500, "a small job comes up");
            inventory.add(new ItemStack(ModContent.STARDUST, Bounties.SWAP_COST));
            BountyBoard.swap(player, BountyBoard.jobs(player).get(0).key());
        }
        Bounties.Job job = BountyBoard.jobs(player).get(0);
        Item asked = ChartItems.of(job.item());
        for (int slot = 0; slot < 36; slot++) inventory.setItem(slot, new ItemStack(Items.BREAD, 64));
        inventory.setItem(0, new ItemStack(asked, job.count() + 1));
        h.assertTrue(BountyBoard.handIn(player, job.key()) == QuestProgress.Result.NO_ROOM, "one is left in the slot");
        h.assertTrue(inventory.countItem(asked) == job.count() + 1 && BountyBoard.jobs(player).get(0).equals(job), "nothing taken");
        inventory.setItem(0, new ItemStack(asked, job.count()));
        h.assertTrue(BountyBoard.handIn(player, job.key()) == QuestProgress.Result.DONE, "the slot is freed");
        h.assertTrue(inventory.getItem(0).is(ModContent.STARDUST), "into the freed slot: " + inventory.getItem(0));
        player.discard();
        h.succeed();
    }

    private static void give(Inventory inventory, Item item, int count) {
        for (int left = count; left > 0; left -= 64) inventory.add(new ItemStack(item, Math.min(64, left)));
    }

    @GameTest
    public void everyBountyAsksForARealThing(GameTestHelper h) {
        for (Bounties.Job job : Bounties.JOBS) {
            h.assertTrue(BuiltInRegistries.ITEM.containsKey(Identifier.parse(job.item())), job.item());
        }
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
