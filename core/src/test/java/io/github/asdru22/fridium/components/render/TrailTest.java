package io.github.asdru22.fridium.components.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TrailTest {
    @Test
    void newTrailShowsFirstFractionAtOnce() {
        var trail = new Trail(1);
        trail.update(0.1f, 0.3f);
        assertEquals(0.3f, trail.value());
    }

    @Test
    void lossHoldsThenDrains() {
        var trail = new Trail(1);
        trail.update(0.1f, 1);
        trail.hold();
        trail.update(Trail.DELAY, 0.5f);
        assertEquals(1, trail.value());
        trail.update(0.1f, 0.5f);
        assertEquals(0.9f, trail.value(), 1e-6f);
    }
}
