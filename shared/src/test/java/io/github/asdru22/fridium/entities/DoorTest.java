package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.components.physics.FacingComponent.Direction;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DoorTest {
    @Test
    void unturnedLooksAsItsSpriteIsDrawn() {
        assertEquals(Direction.DOWN_RIGHT, Door.facing(0));
    }

    @Test
    void fourTurnsLookEveryWayAndComeBack() {
        var seen = EnumSet.noneOf(Direction.class);
        for (int turn = 0; turn < 4; turn++) seen.add(Door.facing(turn));
        assertEquals(EnumSet.allOf(Direction.class), seen);
        assertEquals(Door.facing(1), Door.facing(5));
        assertEquals(Door.facing(3), Door.facing(-1));
    }
}
