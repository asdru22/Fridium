package io.github.asdru22.fridium.physics;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.content.blocks.BlockState;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CollisionTest {
    /**
     * On row g = 1: floor at f = 1 and 2, a full block at f = 3.
     */
    private static final Level STEP = Level.parse(
        "#####",
        "#P.1#",
        "#####");
    /**
     * On row g = 1: floor at f = 1, a half block at f = 2.
     */
    private static final Level HALF = Level.parse(
        "####",
        "#Pa#",
        "####");
    private static final float FLOOR = Level.FLOOR_H;
    private static final List<BlockState> TREE = Blocks.stack(Blocks.GRASS, Blocks.TRUNK, Blocks.LEAVES);

    @Test
    void aWallBlocksOneAxisAndTheOtherStillSlides() {
        var pos = new Vector3(1, 1, FLOOR);
        assertEquals(2, Collision.slide(STEP, pos, 0.2f, 0.5f));
        assertEquals(1.2f, pos.x, 1e-6f);
        assertEquals(1, pos.y);
    }

    @Test
    void aHoleIsNeverEntered() {
        var level = Level.builder(3, 1)
            .column(0, 0, Blocks.stack(Blocks.GRASS))
            .column(2, 0, Blocks.stack(Blocks.GRASS))
            .mark(new Marker(MarkerKind.HERO, 0, 0))
            .build();
        var pos = new Vector3(0, 0, FLOOR);
        assertEquals(1, Collision.slide(level, pos, 0.5f, 0));
        assertEquals(0, pos.x);
    }

    @Test
    void walkingClimbsAHalfStepButNotAFullOne() {
        var pos = new Vector3(1, 1, FLOOR);
        Collision.move(HALF, pos, new Vector3(5, 0, 0), 0.2f, true);
        assertEquals(2, pos.x, 1e-6f);
        assertEquals(FLOOR + 0.5f, pos.z, 1e-6f);

        var at = new Vector3(2, 1, FLOOR);
        var vel = new Vector3(5, 0, 0);
        Collision.move(STEP, at, vel, 0.2f, true);
        assertEquals(2, at.x);
        assertEquals(0, vel.x, "stopped by the block");
    }

    @Test
    void aRisingActorClimbsNoStep() {
        var pos = new Vector3(1, 1, FLOOR);
        var vel = new Vector3(5, 0, 1);
        Collision.move(HALF, pos, vel, 0.2f, true);
        assertEquals(1, pos.x);
        assertEquals(0, vel.x);
    }

    @Test
    void aFallStopsOnTheGround() {
        var pos = new Vector3(1, 1, FLOOR + 1);
        var vel = new Vector3(0, 0, -100);
        Collision.move(STEP, pos, vel, 0.1f, true);
        assertEquals(FLOOR, pos.z);
        assertEquals(0, vel.z);
        assertTrue(Collision.onGround(STEP, pos));
    }

    @Test
    void offALedgeAFallingActorStaysUpAndOneThatDoesNotFallDrops() {
        var falling = new Vector3(3, 1, FLOOR + 1);
        Collision.move(STEP, falling, new Vector3(-5, 0, 0), 0.2f, true);
        assertEquals(FLOOR + 1, falling.z, "gravity, not the walk, brings it down");

        var stuck = new Vector3(3, 1, FLOOR + 1);
        Collision.move(STEP, stuck, new Vector3(-5, 0, 0), 0.2f, false);
        assertEquals(FLOOR, stuck.z);
    }

    /**
     * Grass 5 by 3 with {@code blocks} on it at each of the tiles (f, 1).
     */
    private static Level with(List<BlockState> blocks, int... at) {
        var b = Level.builder(5, 3);
        for (int f = 0; f < 5; f++) for (int g = 0; g < 3; g++) b.column(f, g, Blocks.stack(Blocks.GRASS));
        for (int f : at) b.column(f, 1, blocks);
        return b.build();
    }

    /**
     * How far along g an actor gets that walks from (f, 0) through the row g = 1.
     */
    private static float walked(Level level, float f) {
        var pos = new Vector3(f, 0, FLOOR);
        for (int i = 0; i < 100; i++) Collision.move(level, pos, new Vector3(0, 3, 0), 0.01f, true);
        assertEquals(FLOOR, pos.z);
        return pos.y;
    }

    @Test
    void anActorFitsBetweenTwoTrunksAndUnderTheirLeaves() {
        var trees = with(TREE, 1, 2);
        assertTrue(walked(trees, 1.5f) > 2, "through");
        assertEquals(1 - 0.125f - Collision.RADIUS, walked(trees, 1.3f), 0.04f, "against the trunk");
        assertEquals(1 - 0.125f - Collision.RADIUS, walked(trees, 2), 0.04f);
    }

    @Test
    void anActorDoesNotFitBetweenATrunkAndAFullBlock() {
        var level = Level.builder(5, 3);
        for (int f = 0; f < 5; f++) for (int g = 0; g < 3; g++) level.column(f, g, Blocks.stack(Blocks.GRASS));
        var gap = level.column(1, 1, Blocks.stack(Blocks.GRASS, Blocks.WALL)).column(2, 1, TREE).build();
        for (float f = 1; f <= 2.3f; f += 0.05f) assertTrue(walked(gap, f) < 1, "through at " + f);
        assertTrue(walked(gap, 2.5f) > 2, "past the other side of the trunk");
    }

    @Test
    void aRockTakesAJumpToGetOnto() {
        var rock = with(Blocks.stack(Blocks.GRASS, Blocks.ROCK), 2);
        assertEquals(0.5f - Collision.RADIUS, walked(rock, 2), 0.04f);
        assertFalse(Collision.fits(rock, 2, 1, FLOOR + 0.2f, Collision.STEP_UP));
        var pos = new Vector3(2, 0, FLOOR + 1);
        Collision.move(rock, pos, new Vector3(0, 10, 0), 0.1f, true);
        assertEquals(1, pos.y, 1e-6f);
        Collision.move(rock, pos, new Vector3(0, 0, -100), 0.1f, true);
        assertEquals(FLOOR + 0.75f, pos.z, 1e-6f);
    }

    @Test
    void leavesAreStoodOnAndBumpedInto() {
        var tree = with(TREE, 2);
        var on = new Vector3(2, 1, 6);
        Collision.move(tree, on, new Vector3(0, 0, -100), 0.1f, true);
        assertEquals(3, on.z, "on top of the leaves");
        var under = new Vector3(2.4f, 1, FLOOR);
        Collision.move(tree, under, new Vector3(0, 0, 10), 0.1f, true);
        assertEquals(2 - Collision.HEIGHT, under.z, 1e-6f, "its head against them");
        assertEquals(FLOOR, Collision.stand(tree, 2.4f, 1), "appears under a tree rather than on it");
    }

    @Test
    void aBarrierOverAPillarIsPassedAtNoHeight() {
        var level = with(Blocks.stack(Blocks.GRASS, Blocks.PILLAR, Blocks.PILLAR, Blocks.BARRIER), 2);
        for (float h = FLOOR; h < 40; h += 0.25f)
            for (float stepUp : new float[]{0, Collision.STEP_UP, 1})
                assertFalse(Collision.fits(level, 1.3f, 1, h, stepUp), "at " + h);
        assertTrue(Collision.fits(level, 1.2f, 1, FLOOR, 0));
        assertTrue(Float.isNaN(Collision.stand(level, 2, 1)));
    }

    @Test
    void aBarrierHangingOverATileLeavesTheWayUnderIt() {
        var level = with(Blocks.stack(Blocks.GRASS, Blocks.AIR, Blocks.BARRIER), 2);
        assertTrue(walked(level, 2) > 2);
        assertFalse(Collision.fits(level, 2, 1, FLOOR + 0.2f, 0));
    }
}
