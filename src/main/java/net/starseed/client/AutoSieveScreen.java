package net.starseed.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.starseed.machine.AutoSieveBlockEntity;
import net.starseed.machine.AutoSieveMenu;

/** The Auto Sieve's screen, in the dark style of Nexium's machines: power on the left, what goes in, and what it found. */
public class AutoSieveScreen extends AbstractContainerScreen<AutoSieveMenu> {
    private static final int FRAME = 0xFF9A9A9A, PANEL = 0xFF3A3A3A, EDGE = 0xFF6A6A6A, HOLLOW = 0xFF262626, TEAL = 0xFF2FD6CF,
            GREEN = 0xFF55E055, GREY = 0xFFA8A8A8, WHITE = 0xFFFFFFFF;

    public AutoSieveScreen(AutoSieveMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 186);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, FRAME);
        g.fill(x + 2, y + 2, x + imageWidth - 2, y + imageHeight - 2, PANEL);
        for (Slot slot : menu.slots) {
            g.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, EDGE);
            g.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, HOLLOW);
        }

        g.fill(x + 8, y + 18, x + 18, y + 72, EDGE); // the power bar, filled from the bottom
        g.fill(x + 9, y + 19, x + 17, y + 71, HOLLOW);
        int filled = (int) Math.min(52, 52 * menu.stored() / Math.max(1, menu.capacity()));
        g.fill(x + 9, y + 71 - filled, x + 17, y + 71, TEAL);

        g.fill(x + 58, y + 42, x + 80, y + 48, EDGE); // the arrow, filling as a block is sifted
        for (int i = 0; i < 7; i++) g.fill(x + 80 + i, y + 39 + i, x + 81 + i, y + 51 - i, EDGE);
        g.fill(x + 58, y + 42, x + 58 + 22 * menu.progress() / AutoSieveBlockEntity.TICKS, y + 48, TEAL);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        g.text(font, title, titleLabelX, titleLabelY, WHITE, true);
        g.text(font, words("energy", shortened(menu.stored()), shortened(menu.capacity())), 8, 77, GREEN, true);
        Component rate = words("rate", menu.cost());
        g.text(font, rate, 168 - font.width(rate), 77, GREY, true);
        g.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, WHITE, true);
    }

    private static Component words(String key, Object... values) {
        return Component.translatable("screen.starseed_skies.auto_sieve." + key, values);
    }

    /** 12000 as 12k, the way Nexium writes it. */
    private static String shortened(long energy) {
        return energy < 1000 ? Long.toString(energy) : energy / 1000 + "k";
    }
}
