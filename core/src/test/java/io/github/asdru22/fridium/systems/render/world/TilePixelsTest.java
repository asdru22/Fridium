package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.physics.Ground;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class TilePixelsTest {
    private static final int WIDTH = 70, HEIGHT = 35;

    /**
     * Settled and halfway through a turn, each tile gets the pixels a look at the whole texture finds.
     */
    @Test
    void everyPixelGoesToTheTileUnderIt() {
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
        float f = 4.3f, g = 3.8f, h = 1.5f, lift = Iso.FEET, shift = 1;
        var at = view.toScreen(new Vector3(f, g, h), new Vector2());
        float x = at.x + Iso.SPRITE_CENTER + shift - WIDTH / 2f, y = at.y + lift - HEIGHT / 2f;
        var pixels = new TilePixels(view);
        var world = new Vector2();
        int found = 0;
        for (int tf = -3; tf <= 11; tf++) {
            for (int tg = -3; tg <= 11; tg++) {
                Set<Integer> expected = new HashSet<>(), actual = new HashSet<>();
                for (int px = 0; px < WIDTH; px++) {
                    for (int py = 0; py < HEIGHT; py++) {
                        view.screenToWorld(x + px + 0.5f - Iso.SPRITE_CENTER - shift, y + py + 0.5f - lift, h, world);
                        if (Ground.tile(world.x) == tf && Ground.tile(world.y) == tg) expected.add(px * HEIGHT + py);
                    }
                }
                pixels.each(x, y, WIDTH, HEIGHT, lift, shift, h, tf, tg, (px, py) -> actual.add(px * HEIGHT + py));
                assertEquals(expected.size(), actual.size(), "tile " + tf + ", " + tg);
                found += actual.size();
            }
        }
        assertEquals(WIDTH * HEIGHT, found, "the pieces add up to the whole texture");
    }
}
