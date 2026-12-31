package io.github.asdru22.fridium.physics;

import com.badlogic.gdx.math.GridPoint2;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.net.Network;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RushPathTest {
    /**
     * A brute's 12 tiles per second, and a speed at which a tick passes a whole tile.
     */
    private static final float[] SPEEDS = {12, 30, 70};
    private static final float HOP = 1, GRAVITY = 30;

    private static RushPath path(Level level, float f, float g, Vector2 dir, float speed) {
        return path(level, new Vector3(f, g, level.topAt(f, g)), dir, speed, HOP);
    }

    private static RushPath path(Level level, Vector3 from, Vector2 dir, float speed, float climb) {
        return RushPath.of(level, Hitbox.ACTOR, from, new Vector2(dir).nor(), 6, speed * Network.TICK, climb, GRAVITY, true,
            Network.TICK);
    }

    private static void assertAt(float f, float g, float h, Vector3 at) {
        assertEquals(f, at.x, 0.06f, () -> "f of " + at);
        assertEquals(g, at.y, 0.06f, () -> "g of " + at);
        // It may stop in the air, still falling off a ledge.
        if (!Float.isNaN(h)) assertEquals(h, at.z, 1e-3f, () -> "h of " + at);
    }

    @Test
    void inTheOpenItRunsItsLengthInAnyDirection() {
        var level = Level.parse("P..............", "...............", "...............", "...............",
            "...............", "...............", "...............", "...............", "...............");
        for (float speed : SPEEDS) {
            for (int angle = 0; angle < 90; angle += 7) {
                var dir = new Vector2(1, 0).setAngleDeg(angle);
                var path = path(level, 1, 1, dir, speed);
                assertEquals(6, path.length(), 1e-4f);
                assertAt(1 + dir.x * 6, 1 + dir.y * 6, 1, path.end());
            }
        }
    }

    @Test
    void aWallAPillarAHoleAndTheEdgeStopItAtAnySpeed() {
        var ledge = Level.parse("P....2..");
        var wall = Level.builder(8, 1);
        var pillar = Level.builder(8, 1);
        var hole = Level.builder(8, 1);
        for (int f = 0; f < 8; f++) {
            var floor = Blocks.stack(Blocks.GRASS);
            wall.column(f, 0, f == 5 ? Blocks.stack(Blocks.GRASS, Blocks.WALL, Blocks.BARRIER) : floor);
            pillar.column(f, 0, f == 5 ? Blocks.stack(Blocks.DIRT, Blocks.DIRT, Blocks.DIRT, Blocks.GRASS) : floor);
            hole.column(f, 0, f == 5 ? List.of() : floor);
        }
        for (float speed : SPEEDS) {
            for (var level : List.of(ledge, wall.build(), pillar.build(), hole.build())) {
                var path = path(level, 1, 0, new Vector2(1, 0), speed);
                // Its footprint touches the tile, whose edge is at 4.5.
                assertAt(4.15f, 0, 1, path.end());
                assertEquals(3.15f, path.length(), 0.06f);
                assertEquals(new GridPoint2(5, 0), RushPath.blocker(level, Hitbox.ACTOR, path.end(), new Vector2(1, 0), HOP));
            }
            assertAt(7.15f, 0, 1, path(Level.parse("P......."), 3, 0, new Vector2(1, 0), speed).end());
        }
    }

    @Test
    void itStopsAtAWallItMeetsAtAnAngleInsteadOfSlidingAlong() {
        var level = Level.parse("33333333", "P.......", "........", "........");
        for (float speed : SPEEDS) {
            var dir = new Vector2(2, 1).nor();
            var path = path(level, 1, 0, dir, speed);
            assertTrue(path.length() < 6);
            // Still on its line, right under the wall, whose edge is at 2.5.
            assertEquals(0, dir.crs(path.end().x - 1, path.end().y), 1e-3f);
            assertEquals(2.15f, path.end().y, 0.06f);
            assertEquals(3, RushPath.blocker(level, Hitbox.ACTOR, path.end(), dir, HOP).y);
        }
    }

    @Test
    void itGoesUpLedgesItCanHopAndStopsAtHigherOnes() {
        for (float speed : new float[]{12, 30}) {
            assertAt(7, 0, 2, path(Level.parse("P...1111"), 1, 0, new Vector2(1, 0), speed).end());
            assertAt(7, 0, Float.NaN, path(Level.parse("P..11..."), 1, 0, new Vector2(1, 0), speed).end());
            assertAt(3.15f, 0, 1, path(Level.parse("P...2222"), 1, 0, new Vector2(1, 0), speed).end());
            // One after the other is as high, but it hops each.
            assertAt(7, 0, 3, path(Level.parse("P..11222"), 1, 0, new Vector2(1, 0), speed).end());
        }
        // Who cannot hop only takes half steps.
        var level = Level.parse("P.aa1111");
        assertAt(7, 0, 2, path(level, new Vector3(1, 0, 1), new Vector2(1, 0), 12, Collision.STEP_UP).end());
        assertAt(3.15f, 0, 1, path(Level.parse("P...1111"), new Vector3(1, 0, 1), new Vector2(1, 0), 12,
            Collision.STEP_UP).end());
    }

    @Test
    void itRunsOffAnEdgeAndOnBelow() {
        var path = path(Level.parse("111......."), 0, 0, new Vector2(1, 0), 12);
        assertAt(6, 0, 1, path.end());
        assertEquals(6, path.length(), 1e-4f);
    }

    @Test
    void nothingBlocksWhereItRanItsLength() {
        var level = Level.parse("P.........");
        assertNull(RushPath.blocker(level, Hitbox.ACTOR, path(level, 1, 0, new Vector2(1, 0), 12).end(), new Vector2(1, 0), HOP));
    }

    @Test
    void theTileMostInItsWayIsTheOneItRanInto() {
        // A lone pillar it only clips with its side, then a wall it runs into where two tiles meet.
        var level = Level.parse("........", "....3...", "P.......");
        assertEquals(new GridPoint2(4, 1), RushPath.blocker(level, Hitbox.ACTOR, path(level, 1, 0.4f, new Vector2(1, 0), 12).end(),
            new Vector2(1, 0), HOP));
        var wall = Level.parse("....3...", "....3...", "P...3...");
        assertEquals(new GridPoint2(4, 1), RushPath.blocker(wall, Hitbox.ACTOR, path(wall, 1, 0.6f, new Vector2(1, 0), 12).end(),
            new Vector2(1, 0), HOP));
    }

    @Test
    void howeverItRunsItNeverEndsInAWall() {
        var level = Level.testRoom();
        for (int angle = 0; angle < 360; angle += 3) {
            for (float speed : SPEEDS) {
                var end = path(level, 4, 4, new Vector2(1, 0).setAngleDeg(angle), speed).end();
                assertTrue(Collision.fits(level, Hitbox.ACTOR, end.x, end.y, end.z, 0), angle + " degrees at " + speed + ": " + end);
            }
        }
    }
}
