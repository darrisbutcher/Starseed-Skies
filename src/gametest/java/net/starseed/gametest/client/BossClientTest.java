package net.starseed.gametest.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.starseed.ModContent;
import net.starseed.StarseedSkies;
import net.starseed.boss.Arena;
import net.starseed.boss.OfferingBlockEntity;
import net.starseed.boss.Offerings;
import net.starseed.boss.TitanBoulder;
import net.starseed.boss.TitanEntity;
import net.starseed.quest.ChartItems;

/** The boss in a real Starseed world: the altar set out and lit, the fight's moves in the arena, and the way home with the winnings. */
public class BossClientTest implements FabricClientGameTest {
    private static final BlockPos ALTAR = new BlockPos(30, 65, 0);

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
            world.getServer().runCommand("difficulty normal");
            world.getServer().runCommand("time set noon");
            ctx.waitTicks(10);
            setOut(ctx, world);
            call(ctx, world);
            moves(ctx, world);
            win(ctx, world);
        }
    }

    /** The altar and its thirteen pedestals on a floor of stone bricks, everything on them. */
    private static void setOut(ClientGameTestContext ctx, TestSingleplayerContext world) {
        world.getServer().runCommand("fill 22 64 -8 38 64 8 stone_bricks");
        world.getServer().runOnServer(server -> {
            ServerLevel level = server.overworld();
            level.setBlockAndUpdate(ALTAR, ModContent.ALTAR.defaultBlockState());
            ((OfferingBlockEntity) level.getBlockEntity(ALTAR)).set(new ItemStack(ModContent.SUPERNOVA_HEART));
            List<String> offered = new ArrayList<>();
            for (int i = 0; i < Offerings.NETHER_STARS; i++) {
                offered.add(Offerings.NETHER_STAR);
                offered.add(Offerings.NEXIUM_BLOCK);
            }
            offered.addAll(Offerings.STARS);
            for (int i = 0; i < offered.size(); i++) {
                BlockPos at = ALTAR.offset(Offerings.PLACES.get(i)[0], 0, Offerings.PLACES.get(i)[1]);
                level.setBlockAndUpdate(at, ModContent.PEDESTAL.defaultBlockState());
                ((OfferingBlockEntity) level.getBlockEntity(at)).set(new ItemStack(ChartItems.of(offered.get(i))));
            }
        });
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            for (String star : Offerings.STARS) player.getInventory().add(new ItemStack(ChartItems.of(star)));
        });
        ctx.waitTicks(5);
        ctx.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
        ctx.waitTicks(20);
        ctx.takeScreenshot("boss_stars");
        ctx.setScreen(() -> null);
        world.getServer().runCommand("gamemode spectator @a");
        world.getServer().runCommand("tp @a 37.5 69 9.5 facing 30.5 65.5 0.5");
        ctx.waitTicks(60);
        ctx.takeScreenshot("boss_altar");
        world.getServer().runCommand("tp @a 30.5 65.6 3.2 180 25");
        ctx.waitTicks(40);
        ctx.takeScreenshot("boss_altar_near");
    }

    /** Lit with flint and steel: beams of light, then the arena. */
    private static void call(ClientGameTestContext ctx, TestSingleplayerContext world) {
        world.getServer().runCommand("gamemode survival @a");
        world.getServer().runCommand("tp @a 34.5 65 5.5 facing 30.5 66.5 0.5");
        world.getServer().runCommand("effect give @a resistance infinite 4 true");
        ctx.waitTicks(20);
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            player.getInventory().clearContent();
            player.getInventory().add(new ItemStack(Items.FLINT_AND_STEEL));
            if (!Arena.light(player, server.overworld(), ALTAR)) {
                throw new AssertionError("the altar did not light: " + Arena.wanting(server.overworld(), ALTAR));
            }
        });
        ctx.waitTicks(45);
        ctx.takeScreenshot("boss_calling");
        ctx.waitFor(client -> client.level != null && client.level.dimension().equals(Arena.LEVEL));
        ctx.waitTicks(30);
        ctx.takeScreenshot("boss_arrival");
    }

    /** Each thing the titan does, seen from a little way off. */
    private static void moves(ClientGameTestContext ctx, TestSingleplayerContext world) {
        world.getServer().runCommand("gamemode spectator @a");
        titan(world, titan -> {
            titan.snapTo(Arena.TITAN_STANDS, 0.0F, 0.0F);
            titan.setYBodyRot(0);
            titan.setYHeadRot(0);
        });
        inArena(world, "6.5 66 7.5 facing 0.5 67.5 -4.5");
        ctx.waitTicks(60);
        ctx.takeScreenshot("boss_titan");
        inArena(world, "0.5 66 6.5 facing 0.5 67.3 -4.5");
        ctx.waitTicks(20);
        ctx.takeScreenshot("boss_titan_front");
        inArena(world, "9.5 68 7.5 facing 0.5 66 -4.5");
        ctx.waitTicks(10);
        titan(world, titan -> titan.begin(TitanEntity.SLAM));
        ctx.waitTicks(23);
        ctx.takeScreenshot("boss_slam_raised");
        ctx.waitTicks(TitanEntity.SLAM_HITS - 23 + 9);
        ctx.takeScreenshot("boss_slam_ring");
        ctx.waitTicks(40);
        titan(world, titan -> titan.begin(TitanEntity.THROW));
        ctx.waitTicks(23);
        ctx.takeScreenshot("boss_throw");
        ctx.waitTicks(30);
        titan(world, titan -> TitanBoulder.launch((ServerLevel) titan.level(), titan, titan.position().add(2.6, 6.8, 0),
                titan.position().add(1, 0, 14), 1.0F));
        ctx.waitTicks(8);
        ctx.takeScreenshot("boss_boulder");
        ctx.waitTicks(30);
        titan(world, titan -> titan.setHealth(TitanEntity.HEALTH / 2 - 1));
        inArena(world, "5.5 66 6.5 facing 0.5 67.5 -4.5");
        ctx.waitTicks(30);
        ctx.takeScreenshot("boss_angry");
    }

    /** It falls, the winner is sent home, and the trophy is set down. */
    private static void win(ClientGameTestContext ctx, TestSingleplayerContext world) {
        inArena(world, "0.5 64 10.5 180 -10");
        world.getServer().runCommand("gamemode survival @a");
        ctx.waitTicks(10);
        titan(world, titan -> titan.kill((ServerLevel) titan.level()));
        ctx.waitTicks(12);
        ctx.takeScreenshot("boss_falls");
        ctx.waitFor(client -> client.level != null && !client.level.dimension().equals(Arena.LEVEL), Arena.HOME_AFTER + 100);
        ctx.waitTicks(60);
        ctx.takeScreenshot("boss_home");
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            if (player.getInventory().countItem(ModContent.TITAN_TROPHY.asItem()) != 1) throw new AssertionError("no trophy");
            if (player.position().distanceTo(new Vec3(34.5, 65, 5.5)) > 2) throw new AssertionError("home at " + player.position());
            server.overworld().setBlockAndUpdate(ALTAR.offset(0, 0, 7), ModContent.TITAN_TROPHY.defaultBlockState());
        });
        ctx.waitTicks(10);
        ctx.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
        ctx.waitTicks(20);
        ctx.takeScreenshot("boss_winnings");
        ctx.setScreen(() -> null);
        world.getServer().runCommand("gamemode spectator @a");
        world.getServer().runCommand("tp @a 31.2 65.2 9.2 160 30");
        ctx.waitTicks(40);
        ctx.takeScreenshot("boss_trophy");
        world.getServer().runCommand("gamemode survival @a");
    }

    /** A command from the server speaks of the overworld unless told otherwise. */
    private static void inArena(TestSingleplayerContext world, String where) {
        world.getServer().runCommand("execute in starseed_skies:arena run tp @a " + where);
    }

    private static void titan(TestSingleplayerContext world, Consumer<TitanEntity> what) {
        world.getServer().runOnServer(server -> {
            TitanEntity titan = Arena.titan(server.getLevel(Arena.LEVEL));
            if (titan == null) throw new AssertionError("no titan");
            what.accept(titan);
        });
    }
}
