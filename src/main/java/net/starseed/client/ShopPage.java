package net.starseed.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.starseed.StarseedSkies;
import net.starseed.quest.ChartItems;
import net.starseed.quest.Shop;

/**
 * The shop's page of the star chart: where its wares stand, how they are drawn and what they are called. Positions are in the
 * chart's units, measured from the top left of the first slot.
 */
final class ShopPage {
    static final int SHORT = 0xFFE58A74;
    private static final int TEAL = 0xFF2FD6CF, WHITE = 0xFFF4EFFF, EDGE = 0xFF6E60A8, BACK = 0xD7241C4A;
    /** A slot's side, and the height of a slot with its price under it. */
    private static final int SLOT = 22, TALL = 34;
    private static final Identifier DUST = StarseedSkies.id("textures/item/stardust.png");

    /** The room the rows' names take to the left of the first slot. */
    private static int names(Font font, Shop.Stall stall) {
        return stall.rows().stream().filter(row -> !row.name().isEmpty()).mapToInt(row -> font.width(rowName(row))).max().orElse(0) + 10;
    }

    private static Component rowName(Shop.Row row) {
        return Component.translatable("screen.starseed_skies.chart.shop_row." + row.name());
    }

    /** The box round a tab's wares and their rows' names: left, top, right, bottom. */
    static int[] bounds(Font font, Shop.Stall stall) {
        int columns = stall.wares().stream().mapToInt(Shop.Ware::column).max().orElseThrow();
        return new int[] {-names(font, stall), -6, columns * stall.step() + SLOT + 6, stall.rows().getLast().y() + TALL + 2};
    }

    /** The ware whose slot or price is under this point, or null. */
    static Shop.Ware wareAt(Shop.Stall stall, double x, double y) {
        for (Shop.Row row : stall.rows()) {
            for (Shop.Ware ware : row.wares()) {
                int left = ware.column() * stall.step();
                if (x >= left && x < left + SLOT && y >= row.y() && y < row.y() + TALL) return ware;
            }
        }
        return null;
    }

    /** The middle of a ware's slot. */
    static int[] centre(Shop.Stall stall, Shop.Ware ware) {
        for (Shop.Row row : stall.rows()) {
            if (row.wares().contains(ware)) return new int[] {ware.column() * stall.step() + SLOT / 2, row.y() + SLOT / 2};
        }
        throw new IllegalArgumentException(ware.item());
    }

    /** The wares of a tab, for a player who holds {@code dust}: a price they cannot pay is red. */
    static void draw(GuiGraphicsExtractor g, Font font, Shop.Stall stall, int originX, int originY, int dust) {
        for (Shop.Row row : stall.rows()) {
            if (!row.name().isEmpty()) g.text(font, rowName(row), originX - names(font, stall), originY + row.y() + 7, TEAL, true);
            for (Shop.Ware ware : row.wares()) {
                int x = originX + ware.column() * stall.step(), y = originY + row.y();
                g.fill(x, y, x + SLOT, y + SLOT, EDGE);
                g.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, BACK);
                g.item(stack(ware), x + 3, y + 3);
            }
        }
        g.nextStratum(); // above the items
        for (Shop.Row row : stall.rows()) {
            for (Shop.Ware ware : row.wares()) {
                int x = originX + ware.column() * stall.step(), y = originY + row.y();
                if (ware.count() > 1) {
                    String count = String.valueOf(ware.count());
                    g.text(font, count, x + SLOT - 1 - font.width(count), y + 13, WHITE, true);
                }
                String price = String.valueOf(ware.price());
                int at = x + (SLOT - 9 - font.width(price)) / 2;
                g.blit(RenderPipelines.GUI_TEXTURED, DUST, at, y + 25, 0, 0, 8, 8, 16, 16, 16, 16);
                g.text(font, price, at + 9, y + 25, ware.price() <= dust ? WHITE : SHORT, true);
            }
        }
    }

    static ItemStack stack(Shop.Ware ware) {
        return new ItemStack(ChartItems.of(ware.item()));
    }

    /** What the game calls the thing. Every trim template is a "Smithing Template" and every disc a "Music Disc", so those differ. */
    static Component title(Shop.Ware ware) {
        String path = path(ware);
        String trim = "_armor_trim_smithing_template", disc = "music_disc_";
        if (path.endsWith(trim)) return Component.translatable("trim_pattern.minecraft." + path.substring(0, path.length() - trim.length()));
        if (path.startsWith(disc)) return Component.translatable("jukebox_song.minecraft." + path.substring(disc.length()));
        return stack(ware).getHoverName();
    }

    /** What the panel says of a ware. */
    static Component about(Shop.Ware ware) {
        return Component.translatable("shop.starseed_skies." + path(ware));
    }

    private static String path(Shop.Ware ware) {
        return ware.item().substring(ware.item().indexOf(':') + 1);
    }

    private ShopPage() {}
}
