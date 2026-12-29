package io.github.asdru22.fridium.systems.render.hud.window;

import io.github.asdru22.fridium.content.skills.SkillNode.Spot;
import io.github.asdru22.fridium.systems.render.hud.window.LineRoute.Point;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LineRouteTest {
    @Test
    void sameColumnOrRowRunsStraight() {
        assertEquals(List.of(new Point(8, 0), new Point(8, 6)),
            LineRoute.between(new Spot(4, 0), new Spot(4, 3), Set.of()));
        assertEquals(List.of(new Point(8, 2), new Point(16, 2)),
            LineRoute.between(new Spot(4, 1), new Spot(8, 1), Set.of()));
    }

    @Test
    void leavesTheSideOfTheParentAndDropsOntoTheChild() {
        assertEquals(List.of(new Point(8, 2), new Point(6, 2), new Point(6, 4)),
            LineRoute.between(new Spot(4, 1), new Spot(3, 2), Set.of()));
    }

    @Test
    void goesDownFirstWhereTheChildsColumnIsTaken() {
        assertEquals(List.of(new Point(10, 8), new Point(10, 19), new Point(6, 19), new Point(6, 20)),
            LineRoute.between(new Spot(5, 4), new Spot(3, 10), Set.of(new Spot(3, 6))));
    }

    @Test
    void runsBetweenColumnsWhereBothAreTaken() {
        assertEquals(List.of(new Point(10, 8), new Point(10, 9), new Point(7, 9), new Point(7, 19),
                new Point(6, 19), new Point(6, 20)),
            LineRoute.between(new Spot(5, 4), new Spot(3, 10), Set.of(new Spot(3, 6), new Spot(5, 7))));
    }
}
