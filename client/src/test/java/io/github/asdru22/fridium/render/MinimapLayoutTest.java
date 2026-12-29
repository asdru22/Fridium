package io.github.asdru22.fridium.render;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.IsoView;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MinimapLayoutTest {
    private static final int WIDTH = 107, HEIGHT = 40;

    @Test
    void turnsTheWayTheViewDoes() {
        var view = new IsoView((WIDTH - 1) / 2f, (HEIGHT - 1) / 2f);
        var corner = new Vector2();
        var at = new Vector2();
        for (int q = 0; q < 4; q++) {
            var layout = new MinimapLayout(WIDTH, HEIGHT, view.quarters());
            assertEquals(q, layout.quarters());
            // The view's tile at the map's lower left corner, wherever the turn put it.
            view.toView(0, 0, corner);
            view.toView(WIDTH - 1, HEIGHT - 1, at);
            float left = Math.min(corner.x, at.x), low = Math.min(corner.y, at.y);
            view.toView(30, 12, at);
            assertEquals(at.x - left, layout.column(30, 12), 1e-3f);
            assertEquals(at.y - low, layout.row(30, 12), 1e-3f);
            view.turn(1);
            view.update(1);
        }
    }

    @Test
    void everyTileIsOnTheMap() {
        for (int q = 0; q < 4; q++) {
            var layout = new MinimapLayout(WIDTH, HEIGHT, q);
            var seen = new boolean[layout.columns()][layout.rows()];
            for (int f = 0; f < WIDTH; f++)
                for (int g = 0; g < HEIGHT; g++) seen[(int) layout.column(f, g)][(int) layout.row(f, g)] = true;
            for (var column : seen) for (var tile : column) assertTrue(tile);
        }
    }

    @Test
    void largeLevelScrollsAndStopsAtItsEdges() {
        var layout = new MinimapLayout(WIDTH, HEIGHT, 0);
        assertEquals(1, layout.cell());
        assertEquals(MinimapLayout.SIDE, layout.shownColumns());
        assertEquals(HEIGHT, layout.shownRows());
        assertEquals(0, layout.firstColumn(2, 20));
        assertEquals(50 - MinimapLayout.SIDE / 2, layout.firstColumn(50, 20));
        assertEquals(WIDTH - MinimapLayout.SIDE, layout.firstColumn(WIDTH - 1, 20));
        assertEquals(0, layout.firstRow(50, HEIGHT - 1));
    }

    @Test
    void smallLevelIsShownWholeAndLarger() {
        var layout = new MinimapLayout(18, 16, 1);
        assertEquals(3, layout.cell());
        assertEquals(16, layout.shownColumns());
        assertEquals(18, layout.shownRows());
        assertEquals(0, layout.firstColumn(17, 15));
        assertEquals(0, layout.firstRow(17, 15));
    }
}
