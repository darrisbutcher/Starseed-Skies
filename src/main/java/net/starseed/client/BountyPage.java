package net.starseed.client;

import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.starseed.quest.Bounties;
import net.starseed.quest.ChartItems;
import net.starseed.quest.Shop;

/**
 * The bounty board's page of the star chart: a card for each job, three side by side where there is room. Positions are in the
 * chart's units, measured from the top left of the first card.
 */
final class BountyPage {
    private static final int TEAL = 0xFF2FD6CF, WHITE = 0xFFF4EFFF, GREY = 0xFF8A84A8, EDGE = 0xFF6E60A8, CARD = 0xFF191236,
            SLOT = 0xD7241C4A, TRACK = 0xFF2A2350;
    private static final int TALL = 104, GAP = 6;

    /** How the cards stand in a map of some width: how many side by side, and how wide each is. */
    record Layout(int columns, int wide) {
        static Layout in(int room) {
            if (room >= 3 * 160 + 2 * GAP) return new Layout(3, 160);
            return new Layout(room >= 2 * 148 + GAP ? 2 : 1, 148);
        }

        /** The top left of the card in this place. */
        int[] card(int place) {
            return new int[] {place % columns * (wide + GAP), place / columns * (TALL + GAP)};
        }

        /** The box round all the cards: left, top, right, bottom. */
        int[] bounds() {
            int rows = (Bounties.SIZE + columns - 1) / columns;
            return new int[] {0, 0, columns * wide + (columns - 1) * GAP, rows * TALL + (rows - 1) * GAP};
        }

        /** The place of the card under this point, or -1. */
        int at(double x, double y) {
            for (int place = 0; place < Bounties.SIZE; place++) {
                int[] card = card(place);
                if (x >= card[0] && x < card[0] + wide && y >= card[1] && y < card[1] + TALL) return place;
            }
            return -1;
        }

        /** Whether this point is on the word that swaps the card in this place. */
        boolean onSwap(Font font, int place, double x, double y) {
            int[] card = card(place);
            int right = card[0] + wide - 8;
            return x >= right - font.width(swap()) - 4 && x < right + 4 && y >= card[1] + 70 && y < card[1] + 86;
        }

        /** The middle of the word that swaps the card in this place. */
        int[] swapAt(Font font, int place) {
            int[] card = card(place);
            return new int[] {card[0] + wide - 8 - font.width(swap()) / 2, card[1] + 78};
        }
    }

    private static Component swap() {
        return Component.translatable("screen.starseed_skies.chart.swap");
    }

    static ItemStack stack(Bounties.Job job) {
        return new ItemStack(ChartItems.of(job.item()));
    }

    /**
     * One card. {@code held} is how many of its thing the player carries; {@code hovered} marks the card under the pointer, and
     * {@code onSwap} its Swap.
     */
    static void draw(GuiGraphicsExtractor g, Font font, Layout layout, Bounties.Job job, int x, int y, int held, boolean hovered,
            boolean onSwap) {
        boolean ready = held >= job.count();
        int wide = layout.wide();
        g.fill(x, y, x + wide, y + TALL, hovered ? WHITE : ready ? TEAL : EDGE);
        g.fill(x + 1, y + 1, x + wide - 1, y + TALL - 1, CARD);
        g.fill(x + 6, y + 6, x + 42, y + 42, SLOT);
        ItemStack stack = stack(job);
        g.pose().pushMatrix();
        g.pose().translate(x + 8, y + 8);
        g.pose().scale(2, 2);
        g.item(stack, 0, 0);
        g.pose().popMatrix();

        Component amount = Component.literal("x" + job.count());
        if (font.width(stack.getHoverName()) <= wide - 52) {
            g.text(font, stack.getHoverName(), x + 48, y + 13, WHITE, true);
            g.text(font, amount, x + 48, y + 26, GREY, true);
        } else { // a long name takes two lines
            List<FormattedCharSequence> name = font.split(stack.getHoverName(), wide - 52);
            for (int i = 0; i < Math.min(2, name.size()); i++) g.text(font, name.get(i), x + 48, y + 8 + i * 11, WHITE, true);
            g.text(font, amount, x + 48, y + 31, GREY, true);
        }

        int counted = Math.min(held, job.count());
        g.text(font, Component.translatable("screen.starseed_skies.chart.short", counted, job.count()), x + 8, y + 49, WHITE, true);
        g.fill(x + 8, y + 61, x + wide - 8, y + 66, TRACK);
        g.fill(x + 8, y + 61, x + 8 + (wide - 16) * counted / job.count(), y + 66, TEAL);

        g.item(new ItemStack(ChartItems.of(Shop.STARDUST)), x + 6, y + 70);
        g.text(font, "x" + job.pay(), x + 26, y + 74, WHITE, true);
        g.text(font, swap(), x + wide - 8 - font.width(swap()), y + 74, onSwap ? WHITE : GREY, true);
        g.text(font, Component.translatable("screen.starseed_skies.chart." + (ready ? "bounty_ready" : "bounty_gathering")), x + 8,
                y + 90, ready ? TEAL : GREY, true);
    }

    private BountyPage() {}
}
