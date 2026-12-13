package net.starseed.gametest.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.locale.Language;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.starseed.ModContent;
import net.starseed.StarseedSkies;
import net.starseed.client.ChartScreen;
import net.starseed.client.StarseedSkiesClient;
import net.starseed.machine.AutoSieveBlockEntity;
import net.starseed.quest.Chart;
import net.starseed.quest.ChartItems;
import net.starseed.quest.QuestProgress;
import net.starseed.quest.TrophyProgress;
import net.starseed.quest.Trophies;
import net.starseed.resource.SieveBlock;

/** The Trophies map in a real Starseed world: what the world counts, slots lighting by themselves, a claim, and the trophies set down. */
public class TrophyClientTest implements FabricClientGameTest {
    private static final BlockPos LAWN = new BlockPos(30, 65, 0);

    @Override
    public void runTest(ClientGameTestContext ctx) {
        ctx.getInput().resizeWindow(1280, 720);
        try (TestSingleplayerContext world = ctx.worldBuilder().adjustSettings(creator -> creator.getNormalPresetList().stream()
                .filter(entry -> entry.preset().unwrapKey().map(key -> key.identifier().equals(StarseedSkies.id("starseed"))).orElse(false))
                .findFirst()
                .ifPresentOrElse(creator::setWorldType, () -> {
                    throw new AssertionError("Starseed Skies is not in the world type list");
                })).create()) {
            ctx.waitTicks(40);
            world.getServer().runCommand("gamerule send_command_feedback false");
            world.getServer().runCommand("gamemode survival @a");
            world.getServer().runCommand("time set noon");
            ctx.waitTicks(10);
            dark(ctx);
            counting(ctx, world);
            earning(ctx, world);
            claiming(ctx, world);
            setDown(ctx, world);
        }
    }

    /** A new world's wall, and words for every slot that fit the panel. */
    private static void dark(ClientGameTestContext ctx) {
        openWall(ctx);
        ctx.takeScreenshot("trophies_fresh");
        ctx.runOnClient(client -> {
            ChartScreen chart = (ChartScreen) client.gui.screen();
            for (Trophies.Slot slot : Trophies.SLOTS) {
                String key = "trophy.starseed_skies." + slot.id();
                if (!Language.getInstance().has(key) || !Language.getInstance().has(key + ".desc")) throw new AssertionError("no words for " + slot.id());
                if (chart.descriptionLines(slot.id()) > 3) throw new AssertionError(slot.id() + " is too long");
                if (chart.isLit(slot.id())) throw new AssertionError(slot.id() + " is lit in a new world");
            }
        });
        ctx.setScreen(() -> null);
    }

    /** Sifting by hand and by Auto Sieve, and a tree growing, are counted for the world. */
    private static void counting(ClientGameTestContext ctx, TestSingleplayerContext world) {
        world.getServer().runCommand("fill 18 64 -12 42 64 12 grass_block");
        BlockPos sieve = LAWN.offset(-6, 0, 0), auto = LAWN.offset(-6, 0, 3);
        world.getServer().runOnServer(server -> {
            ServerLevel level = server.overworld();
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            level.setBlockAndUpdate(sieve, ModContent.SIEVE.defaultBlockState().setValue(SieveBlock.MESH, true)
                    .setValue(SieveBlock.LOAD, SieveBlock.Load.GRAVEL));
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(sieve), Direction.UP, sieve, false);
            for (int click = 0; click < 8; click++) level.getBlockState(sieve).useWithoutItem(level, player, hit);
            if (TrophyProgress.world(server).sifted() != 1) throw new AssertionError("by hand: " + TrophyProgress.world(server).sifted());

            level.setBlockAndUpdate(auto, ModContent.AUTO_SIEVE.defaultBlockState());
            AutoSieveBlockEntity machine = (AutoSieveBlockEntity) level.getBlockEntity(auto);
            machine.setItem(AutoSieveBlockEntity.INPUT, new ItemStack(Items.GRAVEL));
            machine.setItem(AutoSieveBlockEntity.MESH, new ItemStack(ModContent.STRING_MESH));
            machine.energy().insert(machine.energy().capacity(), false);
        });
        ctx.waitTicks(100);
        world.getServer().runOnServer(server -> {
            ServerLevel level = server.overworld();
            if (TrophyProgress.world(server).sifted() != 2) throw new AssertionError("by machine: " + TrophyProgress.world(server).sifted());
            level.setBlockAndUpdate(LAWN, ModContent.STAR_SAPLING.defaultBlockState());
            SaplingBlock seed = (SaplingBlock) ModContent.STAR_SAPLING;
            for (int stage = 0; stage < 2; stage++) seed.advanceTree(level, LAWN, level.getBlockState(LAWN), level.getRandom());
            if (level.getBlockState(LAWN).is(seed)) throw new AssertionError("the seed did not grow");
            if (TrophyProgress.world(server).trees() != 1) throw new AssertionError("trees: " + TrophyProgress.world(server).trees());
            if (!TrophyProgress.world(server).orchard().contains("starseed_skies:star_sapling")) throw new AssertionError("no Starwood");
        });
    }

    /** Three gates, a few deeds and a long haul, and the wall notices on its own. */
    private static void earning(ClientGameTestContext ctx, TestSingleplayerContext world) {
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            String gate = null;
            for (Chart.Chapter chapter : Chart.CHAPTERS.subList(0, 3)) {
                if (gate != null) QuestProgress.claim(player, gate);
                for (Chart.Quest quest : chapter.quests()) {
                    light(player, quest.id(), quest.relic() == null);
                    if (quest.relic() != null) gate = quest.id();
                }
            }
            player.getInventory().clearContent();
            player.awardStat(Stats.BLOCK_MINED.get(Blocks.COBBLESTONE), 10_000);
            player.awardStat(Stats.CUSTOM.get(Stats.WALK_ONE_CM), 4_230_000);
            for (int i = 0; i < 8; i++) player.getInventory().add(new ItemStack(item(Trophies.FARMS.get(i))));
        });
        world.getServer().runCommand("advancement grant @a only minecraft:nether/create_full_beacon");
        ctx.waitTicks(40); // the wall looks once a second
        ctx.takeScreenshot("trophies_message");
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            for (String id : new String[] {"trophy_driftwood", "trophy_ember", "trophy_current", "miner", "farmhand", "full_beacon"}) {
                if (!TrophyProgress.lit(player).contains(id)) throw new AssertionError(id + " did not light by itself");
            }
            player.getInventory().clearContent();
        });
    }

    /** The wall part way there: a haul's progress, and a gate's trophy claimed with a click. */
    private static void claiming(ClientGameTestContext ctx, TestSingleplayerContext world) {
        openWall(ctx);
        hover(ctx, "traveller");
        ctx.waitTicks(5);
        ctx.takeScreenshot("trophies_chart");
        ctx.runOnClient(client -> {
            ChartScreen chart = (ChartScreen) client.gui.screen();
            if (chart.value("traveller") != 4_230_000) throw new AssertionError("travelled " + chart.value("traveller"));
            if (chart.value("sifter") != 2) throw new AssertionError("sifted " + chart.value("sifter"));
        });
        hover(ctx, "trophy_current");
        ctx.waitTicks(5);
        ctx.takeScreenshot("trophies_claim");
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.isClaimed("trophy_current"));
        ctx.waitTicks(10);
        ctx.takeScreenshot("trophies_claimed");
        world.getServer().runOnServer(server -> {
            int held = server.getPlayerList().getPlayers().get(0).getInventory().countItem(ModContent.CURRENT_TROPHY.asItem());
            if (held != 1) throw new AssertionError("holding " + held + " Current Trophies");
        });

        ctx.getInput().resizeWindow(854, 480);
        ctx.waitTicks(20);
        hover(ctx, "full_orchard");
        ctx.waitTicks(5);
        ctx.takeScreenshot("trophies_small_window");
        ctx.runOnClient(client -> {
            ChartScreen chart = (ChartScreen) client.gui.screen();
            for (Trophies.Slot slot : Trophies.SLOTS) {
                if (chart.descriptionLines(slot.id()) > 3) throw new AssertionError(slot.id() + " is too long when small");
            }
        });
        ctx.getInput().resizeWindow(1280, 720);
        ctx.waitTicks(20);
        // Back to a chapter's map, which is what the chart shows the next time it opens
        clickChapter(ctx, "driftwood");
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.chapter().equals("driftwood"));
        ctx.setScreen(() -> null);
    }

    /** All five trophies on the lawn, and in the inventory. */
    private static void setDown(ClientGameTestContext ctx, TestSingleplayerContext world) {
        Block[] trophies = {ModContent.DRIFTWOOD_TROPHY, ModContent.EMBER_TROPHY, ModContent.CURRENT_TROPHY, ModContent.VOID_TROPHY,
                ModContent.SUPERNOVA_TROPHY};
        world.getServer().runOnServer(server -> {
            for (int i = 0; i < trophies.length; i++) {
                server.overworld().setBlockAndUpdate(LAWN.offset(2 * i - 4, 0, 8), trophies[i].defaultBlockState());
            }
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            player.getInventory().clearContent();
            for (int i = 0; i < trophies.length; i++) player.getInventory().setItem(i, new ItemStack(trophies[i]));
        });
        world.getServer().runCommand("gamemode spectator @a");
        // From a corner, then from the front
        world.getServer().runCommand("tp @a 35.5 66.2 13.5 facing 30.5 65.4 8.5");
        ctx.waitTicks(60);
        ctx.takeScreenshot("trophies_blocks");
        world.getServer().runCommand("tp @a 30.5 65.8 12.6 180 28");
        ctx.waitTicks(40);
        ctx.takeScreenshot("trophies_blocks_front");
        world.getServer().runCommand("gamemode survival @a");
        ctx.waitTicks(20);
        ctx.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
        ctx.waitTicks(20);
        ctx.takeScreenshot("trophies_inventory");
        ctx.setScreen(() -> null);
    }

    private static void openWall(ClientGameTestContext ctx) {
        ctx.getInput().pressKey(StarseedSkiesClient.STAR_CHART);
        ctx.waitForScreen(ChartScreen.class);
        ctx.waitTicks(10);
        clickChapter(ctx, "trophies");
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.chapter().equals("trophies"));
        ctx.waitTicks(10);
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
    }

    /** Hands a star exactly what it asks for, unless it takes a relic, which the player has to have. */
    private static void light(ServerPlayer player, String id, boolean claim) {
        Chart.Quest quest = Chart.find(id);
        if (quest.needs() != null && !quest.needs().endsWith("_relic")) {
            player.getInventory().clearContent();
            Item item = BuiltInRegistries.ITEM.stream().filter(each -> ChartItems.matches(new ItemStack(each), quest.needs()))
                    .findFirst().orElseThrow();
            for (int left = quest.count(); left > 0; left -= item.getDefaultMaxStackSize()) {
                player.getInventory().add(new ItemStack(item, Math.min(left, item.getDefaultMaxStackSize())));
            }
        }
        QuestProgress.Result result = QuestProgress.handIn(player, id);
        if (result != QuestProgress.Result.DONE) throw new AssertionError(id + ": " + result);
        if (claim) QuestProgress.claim(player, id);
    }

    private static void hover(ClientGameTestContext ctx, String slot) {
        int[] at = ctx.computeOnClient(client -> ((ChartScreen) client.gui.screen()).starInWindow(slot));
        ctx.getInput().setCursorPos(at[0], at[1]);
    }

    private static void clickChapter(ClientGameTestContext ctx, String chapter) {
        int[] at = ctx.computeOnClient(client -> ((ChartScreen) client.gui.screen()).chapterInWindow(chapter));
        ctx.getInput().setCursorPos(at[0], at[1]);
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
    }
}
