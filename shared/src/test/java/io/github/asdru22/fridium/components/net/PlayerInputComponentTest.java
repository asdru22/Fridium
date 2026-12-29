package io.github.asdru22.fridium.components.net;

import io.github.asdru22.fridium.net.Protocol;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerInputComponentTest {
    private final PlayerInputComponent component = new PlayerInputComponent();

    private static Protocol.Input input(float moveF, float moveG, float aimF, float aimG) {
        var in = new Protocol.Input();
        in.moveF = moveF;
        in.moveG = moveG;
        in.aimF = aimF;
        in.aimG = aimG;
        return in;
    }

    @Test
    void nobodyWalksFasterThanWalkingOrAimsWithoutEnd() {
        component.add(input(50, 0, 1e10f, -1e10f));
        assertEquals(1, component.move.len(), 1e-5);
        assertTrue(Math.abs(component.aim.x) <= 1000 && Math.abs(component.aim.y) <= 1000);
    }

    @Test
    void whatIsNoNumberChangesNothing() {
        component.add(input(0.5f, 0, 3, 4));
        component.add(input(Float.NaN, 0, Float.POSITIVE_INFINITY, 2));
        assertEquals(0.5f, component.move.x);
        assertEquals(3, component.aim.x);
        assertEquals(4, component.aim.y);
    }
}
