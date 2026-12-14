package net.starseed.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.starseed.ModContent;
import net.starseed.StarseedSkies;
import net.starseed.client.boss.BossClient;
import net.starseed.quest.ChartNetwork;

public class StarseedSkiesClient implements ClientModInitializer {
    public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(StarseedSkies.id("main"));
    public static final KeyMapping STAR_CHART = new KeyMapping("key.starseed_skies.star_chart", InputConstants.KEY_N, CATEGORY);

    @Override
    public void onInitializeClient() {
        KeyMappingHelper.registerKeyMapping(STAR_CHART);
        MenuScreens.register(ModContent.AUTO_SIEVE_MENU, AutoSieveScreen::new);
        FortressHint.register();
        BossClient.register();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (STAR_CHART.consumeClick()) {
                if (client.player != null) ClientPlayNetworking.send(new ChartNetwork.Request(ChartNetwork.OPEN, ""));
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(ChartNetwork.State.TYPE, (state, context) -> {
            Minecraft client = context.client();
            if (client.gui.screen() instanceof ChartScreen chart) chart.update(state);
            else if (state.open()) client.gui.setScreen(new ChartScreen(state));
        });
    }
}
