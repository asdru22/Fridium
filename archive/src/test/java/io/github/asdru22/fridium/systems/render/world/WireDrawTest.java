package io.github.asdru22.fridium.systems.render.world;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WireDrawTest {
    @Test
    void aWireHangsFromItsPegsAndNeverBendsFar() {
        for (int steps = 1; steps < 60; steps++) {
            for (int shape = 0; shape < 40; shape++) {
                assertEquals(0, WireDraw.off(0, steps, shape));
                for (int i = 1; i < steps; i++) assertTrue(Math.abs(WireDraw.off(i, steps, shape)) <= 2);
            }
        }
    }
}
