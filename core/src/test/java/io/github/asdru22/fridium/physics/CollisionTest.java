package io.github.asdru22.fridium.physics;

import com.badlogic.gdx.math.Vector3;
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
            .column(0, 0, List.of(Blocks.GRASS))
            .column(2, 0, List.of(Blocks.GRASS))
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
}
