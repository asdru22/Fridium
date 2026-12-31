package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TilePixelsTest {
    private static final int WIDTH = 70, HEIGHT = 35;

    /**
     * Settled and halfway through a turn, the pieces on all tiles cover each pixel of the texture once.
     */
    @Test
    void thePiecesAddUpToTheWholeTexture() {
        var view = new IsoView(4, 4);
        assertPieces(view);
        view.turn(1);
        view.update(0.1f);
        assertTrue(view.turning());
        assertPieces(view);
        view.update(1);
        assertPieces(view);
    }

    private static void assertPieces(IsoView view) {
        float h = 1.5f;
        var at = view.toScreen(new Vector3(4.3f, 3.8f, h), new Vector2());
        float x = at.x + Iso.SPRITE_CENTER + 1 - WIDTH / 2f, y = at.y + Iso.FEET - HEIGHT / 2f;
        var pixels = new TilePixels(view);
        var covered = new float[WIDTH][HEIGHT];
        for (int tf = -3; tf <= 11; tf++) {
            for (int tg = -3; tg <= 11; tg++) {
                pixels.each(x, y, WIDTH, HEIGHT, h, tf, tg, (px, py, x0, y0, x1, y1) -> {
                    assertTrue(x0 >= x + px - 0.001f && x1 <= x + px + 1.001f && y0 >= y + py - 0.001f
                        && y1 <= y + py + 1.001f, "a part stays within its pixel");
                    covered[px][py] += (x1 - x0) * (y1 - y0);
                });
            }
        }
        for (var column : covered) for (float area : column) assertEquals(1, area, 0.001f);
    }
}
