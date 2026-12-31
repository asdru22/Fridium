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
        assertEquals(2, Collision.slide(STEP, Hitbox.ACTOR, pos, 0.2f, 0.5f));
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
        assertEquals(1, Collision.slide(level, Hitbox.ACTOR, pos, 0.5f, 0));
        assertEquals(0, pos.x);
    }

    @Test
    void walkingClimbsAHalfStepButNotAFullOne() {
        var pos = new Vector3(1, 1, FLOOR);
        Collision.move(HALF, Hitbox.ACTOR, pos, new Vector3(5, 0, 0), 0.2f, true);
        assertEquals(2, pos.x, 1e-6f);
        assertEquals(FLOOR + 0.5f, pos.z, 1e-6f);

        var at = new Vector3(2, 1, FLOOR);
        var vel = new Vector3(5, 0, 0);
        Collision.move(STEP, Hitbox.ACTOR, at, vel, 0.2f, true);
        assertEquals(2, at.x);
        assertEquals(0, vel.x, "stopped by the block");
    }

    @Test
    void aRisingActorClimbsNoStep() {
        var pos = new Vector3(1, 1, FLOOR);
        var vel = new Vector3(5, 0, 1);
        Collision.move(HALF, Hitbox.ACTOR, pos, vel, 0.2f, true);
        assertEquals(1, pos.x);
        assertEquals(0, vel.x);
    }

    @Test
    void aFallStopsOnTheGround() {
        var pos = new Vector3(1, 1, FLOOR + 1);
        var vel = new Vector3(0, 0, -100);
        Collision.move(STEP, Hitbox.ACTOR, pos, vel, 0.1f, true);
        assertEquals(FLOOR, pos.z);
        assertEquals(0, vel.z);
        assertTrue(Collision.onGround(STEP, Hitbox.ACTOR, pos));
    }

    @Test
    void offALedgeAFallingActorStaysUpAndOneThatDoesNotFallDrops() {
        var falling = new Vector3(3, 1, FLOOR + 1);
        Collision.move(STEP, Hitbox.ACTOR, falling, new Vector3(-5, 0, 0), 0.2f, true);
        assertEquals(FLOOR + 1, falling.z, "gravity, not the walk, brings it down");

        var stuck = new Vector3(3, 1, FLOOR + 1);
        Collision.move(STEP, Hitbox.ACTOR, stuck, new Vector3(-5, 0, 0), 0.2f, false);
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
        for (int i = 0; i < 100; i++) Collision.move(level, Hitbox.ACTOR, pos, new Vector3(0, 3, 0), 0.01f, true);
        assertEquals(FLOOR, pos.z);
        return pos.y;
    }

    @Test
    void anActorFitsBetweenTwoTrunksAndUnderTheirLeaves() {
        var trees = with(TREE, 1, 2);
        assertTrue(walked(trees, 1.5f) > 2, "through");
        // Its side meets the corner of the trunk, 0.075 tiles beside its middle.
        assertEquals(1 - 0.125f - (float) Math.sqrt(0.35f * 0.35f - 0.075f * 0.075f), walked(trees, 1.2f), 0.04f,
            "against the trunk");
        assertTrue(walked(trees, 1.41f) > 2, "brushes the trunk and gives way");
        assertEquals(1 - 0.125f - Hitbox.ACTOR.radius(), walked(trees, 2), 0.04f);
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
        assertEquals(0.5f - Hitbox.ACTOR.radius(), walked(rock, 2), 0.04f);
        assertFalse(Collision.fits(rock, Hitbox.ACTOR, 2, 1, FLOOR + 0.2f, Collision.STEP_UP));
        var pos = new Vector3(2, 0, FLOOR + 1);
        Collision.move(rock, Hitbox.ACTOR, pos, new Vector3(0, 10, 0), 0.1f, true);
        assertEquals(1, pos.y, 1e-6f);
        Collision.move(rock, Hitbox.ACTOR, pos, new Vector3(0, 0, -100), 0.1f, true);
        assertEquals(FLOOR + 0.75f, pos.z, 1e-6f);
    }

    @Test
    void leavesAreStoodOnAndBumpedInto() {
        var tree = with(TREE, 2);
        var on = new Vector3(2, 1, 6);
        Collision.move(tree, Hitbox.ACTOR, on, new Vector3(0, 0, -100), 0.1f, true);
        assertEquals(3, on.z, "on top of the leaves");
        var under = new Vector3(2.48f, 1, FLOOR);
        Collision.move(tree, Hitbox.ACTOR, under, new Vector3(0, 0, 10), 0.1f, true);
        assertEquals(2 - Hitbox.ACTOR.height(), under.z, 1e-6f, "its head against them");
        assertEquals(FLOOR, Collision.stand(tree, Hitbox.ACTOR, 2.48f, 1), "appears under a tree rather than on it");
    }

    @Test
    void aBarrierOverAPillarIsPassedAtNoHeight() {
        var level = with(Blocks.stack(Blocks.GRASS, Blocks.PILLAR, Blocks.PILLAR, Blocks.BARRIER), 2);
        for (float h = FLOOR; h < 40; h += 0.25f)
            for (float stepUp : new float[]{0, Collision.STEP_UP, 1})
                assertFalse(Collision.fits(level, Hitbox.ACTOR, 1.3f, 1, h, stepUp), "at " + h);
        assertTrue(Collision.fits(level, Hitbox.ACTOR, 1.14f, 1, FLOOR, 0));
        assertTrue(Float.isNaN(Collision.stand(level, Hitbox.ACTOR, 2, 1)));
    }

    /**
     * Whatever way it comes, one that goes along a wall and presses on it gets past the corner where another begins.
     */
    @Test
    void aBodyThatPressesOnAWallNeverSticksAtItsCorner() {
        var block = with(Blocks.stack(Blocks.GRASS, Blocks.WALL), 2);
        for (float f = 2.6f; f < 3.2f; f += 0.01f) {
            var pos = new Vector3(f, 0, FLOOR);
            for (int i = 0; i < 100; i++) Collision.move(block, Hitbox.ACTOR, pos, new Vector3(-1, 2, 0), 1 / 60f, true);
            // Past it, or beside it on its way there; under it only if it came from there.
            assertTrue(pos.y > 1.4f || pos.x < 2.5f, "from " + f + " it stops at " + pos);
        }
    }

    @Test
    void aBodyTouchesNoTileThatOnlyTheSquareAroundItTouches() {
        var block = with(Blocks.stack(Blocks.GRASS, Blocks.WALL), 2);
        // Off the corner at (1.5, 0.5) by 0.3 on both axes: 0.42 tiles away.
        assertTrue(Collision.fits(block, Hitbox.ACTOR, 1.2f, 0.2f, FLOOR, 0));
        assertEquals(FLOOR, Collision.ground(block, Hitbox.ACTOR, 1.2f, 0.2f, Float.POSITIVE_INFINITY));
        assertEquals(FLOOR, Collision.ground(block, Hitbox.ACTOR, 1.2f, 0.2f, FLOOR + 5));
        assertEquals(Float.POSITIVE_INFINITY, Collision.headroom(block, Hitbox.ACTOR, 1.2f, 0.2f, FLOOR));
        // By 0.2 it does: 0.28 away.
        assertFalse(Collision.fits(block, Hitbox.ACTOR, 1.3f, 0.3f, FLOOR, 0));
        assertEquals(FLOOR + 1, Collision.ground(block, Hitbox.ACTOR, 1.3f, 0.3f, Float.POSITIVE_INFINITY));
    }

    @Test
    void nobodyPassesBetweenTwoBlocksThatTouchAtACorner() {
        var b = Level.builder(4, 4);
        for (int f = 0; f < 4; f++) for (int g = 0; g < 4; g++) b.column(f, g, Blocks.stack(Blocks.GRASS));
        // Above and below the way from (1, 1) to (2, 2).
        var level = b.column(1, 2, Blocks.stack(Blocks.GRASS, Blocks.WALL)).column(2, 1, Blocks.stack(Blocks.GRASS, Blocks.WALL)).build();
        for (float f = 0.6f; f < 1.1f; f += 0.05f) {
            var pos = new Vector3(f, 1, FLOOR);
            for (int i = 0; i < 200; i++) Collision.move(level, Hitbox.ACTOR, pos, new Vector3(2, 2, 0), 1 / 60f, true);
            assertTrue(pos.x < 1.5f && pos.y < 1.5f, "through to " + pos);
        }
    }

    @Test
    void aBigBodyNeedsAWiderAndHigherWay() {
        var big = Hitbox.ACTOR.scaled(1.7f);
        var open = Blocks.stack(Blocks.GRASS);
        var low = Blocks.stack(Blocks.GRASS, Blocks.AIR, Blocks.DIRT);
        var high = Blocks.stack(Blocks.GRASS, Blocks.AIR, Blocks.AIR, Blocks.DIRT);
        for (int wide = 1; wide <= 2; wide++) {
            for (var over : List.of(open, low, high)) {
                var gap = gap(wide, over);
                float middle = 2 + (wide - 1) / 2f;
                assertTrue(passes(gap, Hitbox.ACTOR, middle), "an actor, " + wide + " wide, under " + over);
                assertEquals(wide == 2 && over != low, passes(gap, big, middle), "big, " + wide + " wide, under " + over);
            }
        }
    }

    /**
     * Grass 6 by 6 with a wall along g = 3, open for {@code wide} tiles from f = 2, where {@code over} is.
     */
    private static Level gap(int wide, List<BlockState> over) {
        var level = Level.builder(6, 6);
        for (int f = 0; f < 6; f++)
            for (int g = 0; g < 6; g++)
                level.column(f, g, g != 3 ? Blocks.stack(Blocks.GRASS) : f >= 2 && f < 2 + wide ? over
                    : Blocks.stack(Blocks.GRASS, Blocks.WALL));
        return level.build();
    }

    /**
     * Whether {@code body} gets from before the wall of {@link #gap} to behind it, straight along ({@code f}, g).
     */
    private static boolean passes(Level gap, Hitbox body, float f) {
        var pos = new Vector3(f, 1, FLOOR);
        for (int i = 0; i < 150; i++) Collision.move(gap, body, pos, new Vector3(0, 3, 0), 0.01f, true);
        assertEquals(FLOOR, pos.z);
        return pos.y > 4;
    }

    @Test
    void aBarrierHangingOverATileLeavesTheWayUnderIt() {
        var level = with(Blocks.stack(Blocks.GRASS, Blocks.AIR, Blocks.BARRIER), 2);
        assertTrue(walked(level, 2) > 2);
        assertFalse(Collision.fits(level, Hitbox.ACTOR, 2, 1, FLOOR + 0.2f, 0));
    }
}
