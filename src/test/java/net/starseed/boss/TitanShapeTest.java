package net.starseed.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class TitanShapeTest {
    /** No two boxes share any of the picture, and none goes off it. */
    private static void laidOut(TitanShape.Model model) {
        List<TitanShape.Box> boxes = new ArrayList<>();
        model.parts().forEach(part -> boxes.addAll(part.boxes));
        boolean[][] taken = new boolean[model.textureWidth()][model.textureHeight()];
        for (TitanShape.Box box : boxes) {
            for (int u = box.u(); u < box.u() + 2 * (box.w + box.d); u++) {
                for (int v = box.v(); v < box.v() + box.d + box.h; v++) {
                    // the two corners above the sides are no face's
                    if (v < box.v() + box.d && (u < box.u() + box.d || u >= box.u() + box.d + 2 * box.w)) continue;
                    assertTrue(!taken[u][v], "two boxes at " + u + " " + v);
                    taken[u][v] = true;
                }
            }
        }
    }

    private static void pictures(TitanShape.Model model, String... names) throws IOException {
        for (String name : names) {
            String path = "/assets/starseed_skies/textures/entity/" + name + ".png";
            try (var in = TitanShapeTest.class.getResourceAsStream(path)) {
                BufferedImage picture = ImageIO.read(in);
                assertEquals(model.textureWidth() * TitanShape.DETAIL, picture.getWidth(), name);
                assertEquals(model.textureHeight() * TitanShape.DETAIL, picture.getHeight(), name);
            }
        }
    }

    @Test
    void theBoxesHaveTheirOwnPlaceOnThePicture() {
        laidOut(TitanShape.TITAN);
        laidOut(TitanShape.BOULDER);
    }

    @Test
    void thePicturesAreDrawnAtThirtyTwoPixelsABlock() throws IOException {
        pictures(TitanShape.TITAN, "titan", "titan_glow", "titan_angry", "titan_angry_glow");
        pictures(TitanShape.BOULDER, "titan_boulder", "titan_boulder_glow");
    }
}
