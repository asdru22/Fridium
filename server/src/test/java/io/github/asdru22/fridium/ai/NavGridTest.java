package io.github.asdru22.fridium.ai;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.content.blocks.BlockState;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.physics.Hitbox;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NavGridTest {
    private static final float CLIMB = 0.5f;
    private static final List<BlockState> TREE = Blocks.stack(Blocks.GRASS, Blocks.TRUNK, Blocks.LEAVES);

    private final NavGrid grid = NavGrid.of(Level.parse(
        "....",
        "....",
        "P..."), Hitbox.ACTOR);

    @Test
    void thereIsRoomOnOpenFloorUpToTheEdge() {
        assertTrue(grid.roomAt(1, 1, CLIMB));
        assertTrue(grid.roomAt(0, 0, CLIMB));
        assertTrue(grid.roomAt(3, 2, CLIMB));
    }

    /**
     * Just past an edge a footprint still covers tiles of the grid, while the tile it stands on has none.
     */
    @Test
    void thereIsNoRoomJustPastAnyEdge() {
        for (float g = -0.6f; g <= 2.6f; g += 0.4f) {
            assertFalse(grid.roomAt(-0.6f, g, CLIMB));
            assertFalse(grid.roomAt(3.6f, g, CLIMB));
        }
        for (float f = -0.6f; f <= 3.6f; f += 0.4f) {
            assertFalse(grid.roomAt(f, -0.6f, CLIMB));
            assertFalse(grid.roomAt(f, 2.6f, CLIMB));
        }
    }

    @Test
    void nobodyStepsInFromOutside() {
        assertFalse(grid.canStep(-1, 0, 0, 0, CLIMB));
        assertFalse(grid.canStep(3, 3, 3, 2, CLIMB));
        assertTrue(grid.canStep(1, 0, 0, 0, CLIMB));
    }

    /**
     * Grass 6 by 5, cut in two along g = 2 by walls nobody gets over but at the tiles {@code open}, where trees stand.
     */
    private static NavGrid cut(int... open) {
        var b = Level.builder(6, 5);
        for (int f = 0; f < 6; f++) for (int g = 0; g < 5; g++)
            b.column(f, g, g == 2 ? Blocks.stack(Blocks.GRASS, Blocks.WALL, Blocks.BARRIER) : Blocks.stack(Blocks.GRASS));
        for (int f : open) b.column(f, 2, TREE);
        return NavGrid.of(b.build(), Hitbox.ACTOR);
    }

    private static Array<Vector2> path(NavGrid grid, float f, float g, float toF, float toG) {
        var path = new Array<Vector2>();
        assertEquals(grid.findPath(new Vector3(f, g, 1), new Vector3(toF, toG, 1), CLIMB, path), !path.isEmpty());
        return path;
    }

    @Test
    void aPathGoesThroughTheGapBetweenTwoTrunks() {
        assertTrue(path(cut(2, 3), 0, 0, 5, 4).contains(new Vector2(2.5f, 2), false));
        assertFalse(cut(2, 3).lineOfSight(new Vector3(2.5f, 0, 1), 2.5f, 4, CLIMB),
            "too narrow to be sure of: it goes from point to point");
    }

    @Test
    void thereIsNoPathWhereAnActorDoesNotFit() {
        assertTrue(path(cut(2), 0, 0, 5, 4).isEmpty(), "between a trunk and a wall");
        assertTrue(path(cut(), 0, 0, 5, 4).isEmpty());
        assertFalse(cut(2, 3).lineOfSight(new Vector3(2.2f, 0, 1), 2.2f, 4, CLIMB), "catches on a trunk");
    }

    @Test
    void someoneRightBesideATrunkOrUnderATreeIsReached() {
        var b = Level.builder(5, 5);
        for (int f = 0; f < 5; f++) for (int g = 0; g < 5; g++) b.column(f, g, Blocks.stack(Blocks.GRASS));
        var grid = NavGrid.of(b.column(2, 2, TREE).build(), Hitbox.ACTOR);
        for (float[] at : new float[][]{{1.62f, 2}, {2.38f, 2}, {2, 1.62f}, {2.4f, 2.4f}, {1.7f, 1.6f}}) {
            var path = path(grid, 0, 0, at[0], at[1]);
            assertTrue(path.notEmpty() && path.peek().dst(at[0], at[1]) <= 0.5f, at[0] + ", " + at[1] + " by " + path);
            assertEquals(1, grid.height(path.peek().x, path.peek().y), "not on the tree");
        }
        assertTrue(Float.isNaN(grid.height(2, 2)) || grid.height(2, 2) > 1, "nobody stands in a trunk");
    }
}
