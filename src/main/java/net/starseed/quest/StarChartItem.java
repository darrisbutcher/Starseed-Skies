package net.starseed.quest;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.starseed.StarseedSkies;
import net.starseed.island.SkyStart;

/** Right-click to open the star chart, the same as pressing its key. Everyone in a Starseed Skies world is given one. */
public class StarChartItem extends Item {
    private static final AttachmentType<Boolean> GIVEN = AttachmentRegistry.create(StarseedSkies.id("star_chart_given"),
            builder -> builder.persistent(Codec.BOOL).copyOnDeath());

    /** Gives {@code chart} to each player the first time they join a Starseed Skies world. */
    public static void giveOnFirstJoin(Item chart) {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.getPlayer();
            if (!SkyStart.isSkies(server) || player.getAttachedOrElse(GIVEN, false)) return;
            // Tried again next time if there is no room
            if (player.getInventory().add(new ItemStack(chart))) {
                player.setAttached(GIVEN, true);
                // Said once, with whatever key this player has the chart on
                player.sendSystemMessage(Component.translatable("message.starseed_skies.open_chart",
                        Component.keybind("key.starseed_skies.star_chart")));
            }
        });
    }

    public StarChartItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer server && ChartNetwork.allowed(server)) ChartNetwork.send(server, true, "");
        return InteractionResult.SUCCESS;
    }
}
