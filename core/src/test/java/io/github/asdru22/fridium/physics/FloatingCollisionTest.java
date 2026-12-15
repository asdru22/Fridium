package io.github.asdru22.fridium.physics;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.level.Marker;
import io.github.asdru22.fridium.level.MarkerKind;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Actors walk under floating blocks with room, and bump into those without. */
class FloatingCollisionTest {
    private static final BlockDef A = Blocks.AIR, G = Blocks.GRASS, D = Blocks.DIRT;

    /** A 3x1 strip: floor, then {@code middle}, then floor. */
    private static Level strip(List<BlockDef> middle) {
        return Level.builder(3, 1)
            .column(0, 0, List.of(G)).column(1, 0, middle).column(2, 0, List.of(G))
            .mark(new Marker(MarkerKind.HERO, 0, 0, null)).build();
    }

    private static Vector3 walkAcross(Level level) {
        var pos = new Vector3(0, 0, Level.FLOOR_H);
        var vel = new Vector3();
        for (int i = 0; i < 120; i++) {
            vel.x = 2;
            Collision.move(level, pos, vel, 1 / 60f, true);
        }
        return pos;
    }

    @Test
    void walksUnderABlockOneGapUp() {
        var pos = walkAcross(strip(List.of(G, A, D)));
        assertTrue(pos.x > 1.5f, "got through at " + pos.x);
        assertEquals(Level.FLOOR_H, pos.z, 1e-4);
    }

    @Test
    void aHalfBlockGapIsTooLow() {
        var level = Level.builder(1, 1).column(0, 0, List.of(G)).mark(new Marker(MarkerKind.HERO, 0, 0, null)).build();
        assertNotNull(level);
        var pos = walkAcross(strip(List.of(D, D)));
        assertTrue(pos.x < 1, "stopped by the wall at " + pos.x);
    }

    @Test
    void jumpingUnderABlockBumpsTheHead() {
        var level = strip(List.of(G, A, D));
        var pos = new Vector3(1, 0, Level.FLOOR_H);
        var vel = new Vector3(0, 0, 8);
        float highest = pos.z;
        for (int i = 0; i < 60; i++) {
            vel.z -= 30 / 60f;
            Collision.move(level, pos, vel, 1 / 60f, true);
            highest = Math.max(highest, pos.z);
        }
        assertEquals(Level.FLOOR_H + 1 - Collision.HEIGHT, highest, 1e-4);
        assertEquals(Level.FLOOR_H, pos.z, 1e-4);
    }

    @Test
    void standsOnTopOfAFloatingBlock() {
        var level = strip(List.of(G, A, D));
        assertEquals(3, Collision.ground(level, 1, 0, 3), 1e-4);
        assertEquals(1, Collision.ground(level, 1, 0, 1), 1e-4);
    }
}
