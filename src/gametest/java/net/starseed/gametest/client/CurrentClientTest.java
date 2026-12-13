package net.starseed.gametest.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.nexium.energy.MachineEnergy;
import net.starseed.ModContent;
import net.starseed.StarseedSkies;
import net.starseed.client.AutoSieveScreen;
import net.starseed.client.ChartScreen;
import net.starseed.client.StarseedSkiesClient;
import net.starseed.island.SkyStart;
import net.starseed.machine.AutoSieveBlockEntity;
import net.starseed.quest.Chart;
import net.starseed.quest.ChartItems;
import net.starseed.quest.ChartNetwork;
import net.starseed.quest.QuestProgress;

/** Goes into chapter III with the mouse, then opens a working Auto Sieve's screen and takes what it found. */
public class CurrentClientTest implements FabricClientGameTest {
    private static final BlockPos SIEVE = SkyStart.CENTRE.offset(0, 1, -1);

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
            chart(ctx, world);
            screen(ctx, world);
            scene(ctx, world);
        }
    }

    private static void chart(ClientGameTestContext ctx, TestSingleplayerContext world) {
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            for (Chart.Chapter chapter : Chart.CHAPTERS.subList(0, 2)) {
                for (Chart.Quest quest : chapter.quests()) light(player, quest.id(), !quest.id().equals("embergate"));
            }
            player.getInventory().clearContent();
        });
        ctx.getInput().pressKey(StarseedSkiesClient.STAR_CHART);
        ctx.waitForScreen(ChartScreen.class);
        ctx.waitTicks(10);

        clickChapter(ctx, "ember"); // the screen opens on whichever chapter was last looked at
        ctx.waitTicks(10);
        click(ctx, "embergate");
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.isClaimed("embergate"));
        ctx.waitTicks(10);
        world.getServer().runOnServer(server -> {
            int held = server.getPlayerList().getPlayers().get(0).getInventory().countItem(ModContent.CURRENT_RELIC);
            if (held != 1) throw new AssertionError("holding " + held + " current relics");
        });
        clickChapter(ctx, "current");
        ctx.waitTicks(10);
        expectChapter(ctx, "current");
        ctx.takeScreenshot("current_fresh");
        click(ctx, "spark");
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.isLit("spark"));
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            QuestProgress.claim(player, "spark");
            for (String id : new String[] {"assembler", "gravelfarm", "ontap", "conduit"}) light(player, id, !id.equals("ontap"));
            player.getInventory().clearContent();
            ChartNetwork.send(player, false, "");
        });
        ctx.waitFor(client -> client.gui.screen() instanceof ChartScreen chart && chart.isLit("conduit"));
        hover(ctx, "autosieve");
        ctx.waitTicks(5);
        ctx.takeScreenshot("current_chart");
        ctx.getInput().resizeWindow(854, 480);
        ctx.waitTicks(20);
        ctx.takeScreenshot("current_small_window");
        ctx.getInput().resizeWindow(1280, 720);
        ctx.setScreen(() -> null);
    }

    private static void screen(ClientGameTestContext ctx, TestSingleplayerContext world) {
        world.getServer().runOnServer(server -> {
            ServerLevel level = server.overworld();
            level.setBlockAndUpdate(SIEVE, ModContent.AUTO_SIEVE.defaultBlockState());
            AutoSieveBlockEntity sieve = (AutoSieveBlockEntity) level.getBlockEntity(SIEVE);
            sieve.setItem(AutoSieveBlockEntity.INPUT, new ItemStack(Items.GRAVEL, 64));
            sieve.setItem(AutoSieveBlockEntity.MESH, new ItemStack(ModContent.STRING_MESH));
            sieve.energy().insert(12_000, false);
            sieve.setItem(AutoSieveBlockEntity.FIRST_OUTPUT, new ItemStack(Items.FLINT, 3)); // so there is surely something to take
        });
        world.getServer().runCommand("tp @a 0.5 65 2.2 180 22"); // north and down, onto the sieve's near side
        ctx.waitTicks(200);
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
        ctx.waitForScreen(AutoSieveScreen.class);
        ctx.waitTicks(10);
        ctx.takeScreenshot("auto_sieve_screen");
        ctx.runOnClient(client -> {
            var menu = ((AutoSieveScreen) client.gui.screen()).getMenu();
            if (menu.capacity() != MachineEnergy.scale(AutoSieveBlockEntity.CAPACITY)) throw new AssertionError("holds " + menu.capacity());
            if (menu.stored() <= 0 || menu.stored() >= 12_000) throw new AssertionError("stored " + menu.stored());
            if (menu.cost() != MachineEnergy.scale(AutoSieveBlockEntity.COST)) throw new AssertionError("uses " + menu.cost());
        });

        // Shift-click the first thing it found out into the inventory
        ItemStack first = ctx.computeOnClient(client -> ((AutoSieveScreen) client.gui.screen()).getMenu()
                .getSlot(AutoSieveBlockEntity.FIRST_OUTPUT).getItem().copy());
        if (first.isEmpty()) throw new AssertionError("the output is empty");
        double[] at = ctx.computeOnClient(client -> {
            AutoSieveScreen screen = (AutoSieveScreen) client.gui.screen();
            Slot slot = screen.getMenu().getSlot(AutoSieveBlockEntity.FIRST_OUTPUT);
            double scale = client.getWindow().getGuiScale();
            return new double[] {((screen.width - 176) / 2 + slot.x + 8) * scale, ((screen.height - 186) / 2 + slot.y + 8) * scale};
        });
        ctx.getInput().setCursorPos(at[0], at[1]);
        ctx.getInput().holdShift();
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        ctx.waitTicks(10);
        ctx.getInput().releaseShift();
        world.getServer().runOnServer(server -> {
            int held = server.getPlayerList().getPlayers().get(0).getInventory().countItem(first.getItem());
            if (held < first.getCount()) throw new AssertionError("got " + held + " of " + first);
        });
        ctx.setScreen(() -> null);
        ctx.waitTicks(5);
    }

    /** Four sieves side by side: empty, meshed, sifting gravel and sifting dirt; then the new things in the inventory. */
    private static void scene(ClientGameTestContext ctx, TestSingleplayerContext world) {
        world.getServer().runCommand("fill 8 64 -3 18 64 3 grass_block");
        world.getServer().runOnServer(server -> {
            ServerLevel level = server.overworld();
            Item[] loads = {null, null, Items.GRAVEL, Items.DIRT};
            for (int i = 0; i < loads.length; i++) {
                BlockPos at = new BlockPos(10 + i * 2, 65, 0);
                level.setBlockAndUpdate(at, ModContent.AUTO_SIEVE.defaultBlockState());
                AutoSieveBlockEntity sieve = (AutoSieveBlockEntity) level.getBlockEntity(at);
                if (i > 0) sieve.setItem(AutoSieveBlockEntity.MESH, new ItemStack(ModContent.STRING_MESH));
                if (loads[i] != null) {
                    sieve.setItem(AutoSieveBlockEntity.INPUT, new ItemStack(loads[i], 64));
                    sieve.energy().insert(sieve.energy().capacity(), false);
                }
            }
        });
        world.getServer().runCommand("gamemode spectator @a");
        world.getServer().runCommand("tp @a 13.5 66.2 3.8 180 35");
        ctx.waitTicks(60);
        ctx.takeScreenshot("auto_sieves");
        world.getServer().runCommand("gamemode survival @a");
        world.getServer().runCommand("tp @a 13.5 65 3 180 0");

        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            player.getInventory().clearContent();
            Item[] items = {ModContent.AUTO_SIEVE.asItem(), ModContent.CURRENT_RELIC, ModContent.EMBER_RELIC, Items.SUGAR_CANE};
            for (int slot = 0; slot < items.length; slot++) player.getInventory().setItem(slot, new ItemStack(items[slot]));
        });
        ctx.waitTicks(20);
        ctx.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
        ctx.waitTicks(20);
        ctx.takeScreenshot("current_inventory");
        ctx.setScreen(() -> null);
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

    private static void expectChapter(ClientGameTestContext ctx, String chapter) {
        String shown = ctx.computeOnClient(client -> ((ChartScreen) client.gui.screen()).chapter());
        if (!shown.equals(chapter)) throw new AssertionError("showing " + shown + ", not " + chapter);
    }

    private static void hover(ClientGameTestContext ctx, String star) {
        int[] at = ctx.computeOnClient(client -> ((ChartScreen) client.gui.screen()).starInWindow(star));
        ctx.getInput().setCursorPos(at[0], at[1]);
    }

    private static void click(ClientGameTestContext ctx, String star) {
        hover(ctx, star);
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
    }

    private static void clickChapter(ClientGameTestContext ctx, String chapter) {
        int[] at = ctx.computeOnClient(client -> ((ChartScreen) client.gui.screen()).chapterInWindow(chapter));
        ctx.getInput().setCursorPos(at[0], at[1]);
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
    }
}
