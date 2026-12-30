package io.github.asdru22.fridium.systems.render.world;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SeeThroughTest {
    private final BehindBlocks behind = new BehindBlocks();

    @Test
    void aBlockHidesOnlyWhoIsBehindItAndOverlapsIt() {
        behind.add(100, 100, 5);
        assertTrue(behind.hidden(100, 100, 6));
        assertTrue(behind.hidden(108, 110, 6), "part of it");
        assertFalse(behind.hidden(100, 100, 4), "in front of the block");
        assertFalse(behind.hidden(120, 100, 6), "beside it");
        assertFalse(behind.hidden(100, 120, 6), "below it");
        behind.clear();
        assertFalse(behind.hidden(100, 100, 6));
    }

    @Test
    void itFadesAndComesBackInItsTime() {
        var leaves = new SeeThrough();
        assertEquals(1, leaves.update(false, 0.1f));
        float half = leaves.update(true, SeeThrough.FADE_TIME / 2);
        assertEquals((1 + SeeThrough.FADED) / 2, half, 1e-5f);
        assertEquals(SeeThrough.FADED, leaves.update(true, SeeThrough.FADE_TIME));
        assertEquals(half, leaves.update(false, SeeThrough.FADE_TIME / 2), 1e-5f);
        assertEquals(1, leaves.update(false, SeeThrough.FADE_TIME));
    }
}
