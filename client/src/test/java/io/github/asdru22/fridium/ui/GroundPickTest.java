package io.github.asdru22.fridium.ui;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.physics.Ground;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GroundPickTest {
    // A three block tower at tile (3, 3), with floor around it.
    private final Level level = Level.parse(
        ".......",
        ".......",
        ".......",
        "...3...",
        ".......",
        ".......",
        ".......");

    /**
     * What is picked where the point (f, g, h) of {@code level} is drawn.
     */
    private static Vector3 pick(Level level, float f, float g, float h) {
        var view = IsoView.of(level);
        var screen = view.toScreen(new Vector3(f, g, h), new Vector2());
        var out = new Vector3();
        new GroundPick(level, view).at(screen.x, screen.y, out);
        return out;
    }

    private static void assertNear(float f, float g, float h, Vector3 picked) {
        assertTrue(picked.dst(f, g, h) < 0.08f, picked + " is not near " + new Vector3(f, g, h));
    }

    /**
     * As the server tells it.
     */
    private static boolean onFloor(Level level, Vector3 at) {
        return level.landing(at.x, at.y, at.z) == at.z;
    }

    private static Level.Builder field() {
        var b = Level.builder(7, 7);
        for (int f = 0; f < 7; f++) for (int g = 0; g < 7; g++) b.column(f, g, Blocks.stack(Blocks.GRASS));
        return b;
    }

    @Test
    void openFloorIsThePointItself() {
        var picked = pick(level, 1, 1, 1);
        assertNear(1, 1, 1, picked);
        assertTrue(onFloor(level, picked));
    }

    @Test
    void topOfABlockIsThePointOnIt() {
        // Its edges too, where the line of sight goes in through the side a hair below the top.
        for (float off = -0.48f; off <= 0.48f; off += 0.06f) {
            var picked = pick(level, 3 + off, 3 + off, 4);
            assertNear(3 + off, 3 + off, 4, picked);
            assertTrue(onFloor(level, picked), "off the middle by " + off);
        }
    }

    @Test
    void sideOfATowerIsThePointOnItAtItsHeight() {
        // The middle of the face toward -g, well up the tower.
        var picked = pick(level, 3, 2.5f, 2.5f);
        assertNear(3, 2.5f, 2.5f, picked);
        assertEquals(2, Ground.tile(picked.y), "on the tile in front of it");
        assertTrue(!onFloor(level, picked));
        assertEquals(1, level.landing(picked.x, picked.y, picked.z), "what falls there lands at its foot");
    }

    @Test
    void floorAgainstAWallIsNotOnTopOfIt() {
        var picked = pick(level, 3, 2.4f, 1);
        assertNear(3, 2.4f, 1, picked);
        assertTrue(onFloor(level, picked));
    }

    @Test
    void underABridgeIsTheFloorThereAndOnItItsTop() {
        var b = field();
        // Two blocks of air between floor and bridge, along f.
        for (int f = 0; f < 7; f++) b.column(f, 3, Blocks.stack(Blocks.GRASS, Blocks.AIR, Blocks.AIR, Blocks.WALL));
        var bridged = b.build();
        var under = pick(bridged, 3, 2.6f, 1);
        assertNear(3, 2.6f, 1, under);
        assertEquals(3, Ground.tile(under.y));
        assertTrue(onFloor(bridged, under));
        var over = pick(bridged, 3, 3, 4);
        assertNear(3, 3, 4, over);
        assertTrue(onFloor(bridged, over));
        assertNear(3, 2.5f, 3.5f, pick(bridged, 3, 2.5f, 3.5f));
    }

    @Test
    void aVaseIsItsMiddleWhereverPointedAt() {
        var vased = field().column(2, 2, Blocks.stack(Blocks.GRASS, Blocks.VASE)).build();
        float middle = 1 + Blocks.VASE.shape().top() / 2;
        for (float h = 1.1f; h < 1.8f; h += 0.1f)
            assertEquals(new Vector3(2, 2, middle), pick(vased, 2, 2, h), "pointed at height " + h);
        assertEquals(2.4f, pick(vased, 2.4f, 1.6f, 1).x, 0.05f, "one aims past it on its own tile");
    }
}
