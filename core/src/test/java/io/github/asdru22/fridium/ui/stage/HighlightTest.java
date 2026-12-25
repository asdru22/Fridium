package io.github.asdru22.fridium.ui.stage;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HighlightTest {
    private final Highlight highlight = new Highlight(5, 0);

    @Test
    void mouseAndArrowsMoveOneHighlight() {
        highlight.point(2);
        highlight.step(-1);
        assertEquals(1, highlight.row(), "from the row the mouse was on");
        highlight.step(1);
        assertEquals(2, highlight.row());
    }

    @Test
    void arrowsGoRoundTheEnds() {
        highlight.step(-1);
        assertEquals(4, highlight.row());
        highlight.step(1);
        assertEquals(0, highlight.row());
    }

    @Test
    void theWheelKeepsTheHighlightAmongTheRowsShown() {
        highlight.keepWithin(1, 2);
        assertEquals(1, highlight.row(), "scrolled off the top");
        highlight.keepWithin(1, 3);
        assertEquals(1, highlight.row(), "still shown");
        highlight.point(4);
        highlight.keepWithin(0, 1);
        assertEquals(1, highlight.row(), "scrolled off the bottom");
    }

    @Test
    void aRowTooTallToShowWholeIsStillHighlighted() {
        highlight.keepWithin(3, 2);
        assertEquals(3, highlight.row());
    }

    /**
     * As after the last row was deleted.
     */
    @Test
    void startsOnTheLastRowWhenItsOwnIsGone() {
        assertEquals(2, new Highlight(3, 3).row());
    }
}
