package io.github.asdru22.fridium.render;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HudTooltipsTest {
    private final HudTooltips tooltips = new HudTooltips();

    @Test
    void theLastAreaOfferedUnderThePointerWins() {
        tooltips.clear(5, 5);
        tooltips.offer(new HudLayout.Rect(0, 0, 10, 10), List.of("first"));
        tooltips.offer(new HudLayout.Rect(4, 4, 2, 2), List.of("second"));
        tooltips.offer(new HudLayout.Rect(20, 20, 10, 10), List.of("elsewhere"));
        assertEquals(List.of("second"), tooltips.shown());
    }

    @Test
    void nothingOutsideAnyAreaAndAfterClear() {
        tooltips.clear(10, 0);
        tooltips.offer(new HudLayout.Rect(0, 0, 10, 10), List.of("just left of the pointer"));
        assertTrue(tooltips.shown().isEmpty());
        tooltips.clear(5, 5);
        tooltips.offer(new HudLayout.Rect(0, 0, 10, 10), List.of("under"));
        tooltips.clear(5, 5);
        assertTrue(tooltips.shown().isEmpty());
    }
}
