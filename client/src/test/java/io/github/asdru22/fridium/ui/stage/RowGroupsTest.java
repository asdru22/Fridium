package io.github.asdru22.fridium.ui.stage;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RowGroupsTest {
    /**
     * Rows 0-2 on the left, 3-4 on the right, 5-6 under both.
     */
    private final RowGroups groups = new RowGroups(7, 3, 2);

    @Test
    void leftAndRightKeepTheHeight() {
        assertEquals(4, groups.across(1, 1));
        assertEquals(1, groups.across(4, -1));
        assertEquals(4, groups.across(1, -1), "round the side");
    }

    @Test
    void aShorterColumnGivesItsLastRow() {
        assertEquals(4, groups.across(2, 1));
    }

    @Test
    void rowsUnderTheColumnsAreSideBySide() {
        assertEquals(6, groups.across(5, 1));
        assertEquals(6, groups.across(5, -1), "round the side");
    }

    @Test
    void eachRowKnowsItsGroup() {
        assertEquals(0, groups.first(2));
        assertEquals(2, groups.last(0));
        assertEquals(3, groups.first(4));
        assertEquals(4, groups.last(3));
        assertEquals(5, groups.first(6));
        assertEquals(6, groups.last(5));
    }

    @Test
    void aListWithoutColumnsIsOneGroup() {
        var list = new RowGroups(4);
        assertEquals(0, list.first(3));
        assertEquals(3, list.last(0));
        assertEquals(2, list.across(2, 1));
    }
}
