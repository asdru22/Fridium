package io.github.asdru22.fridium.level;

import io.github.asdru22.fridium.content.blocks.BlockState;
import io.github.asdru22.fridium.content.blocks.Blocks;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FloatShadowsTest {
    private static final BlockState A = Blocks.AIR.state(), D = Blocks.DIRT.state(), G = Blocks.GRASS.state();

    @Test
    void floatingBlocksShadeTheBlockUnderTheirGap() {
        var columns = List.of(
            List.of(G, A, A, D),        // (0, 0): two blocks up, over grass
            List.of(G, A, D),           // (1, 0): one up, beside it
            List.of(A, D),              // (2, 0): over a hole, nothing to shade
            List.of(G, A, D, A, D));    // (3, 0): two floating blocks, one over the other
        var shadows = FloatShadows.of(4, 1, (f, g) -> g == 0 && f < 4 ? columns.get(f) : List.of());
        assertEquals(List.of(
            new FloatShadows.Shadow(0, 0, 1, 2),
            new FloatShadows.Shadow(1, 0, 1, 1),
            new FloatShadows.Shadow(3, 0, 1, 1),
            new FloatShadows.Shadow(3, 0, 3, 1)), shadows.all());
        assertTrue(shadows.has(1, 0, 1));
        assertFalse(shadows.has(2, 0, 1));
        assertFalse(shadows.has(1, 0, 3));
    }
}
