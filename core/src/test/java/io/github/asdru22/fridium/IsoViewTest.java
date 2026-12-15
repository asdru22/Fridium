package io.github.asdru22.fridium;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.physics.FacingComponent.Direction;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class IsoViewTest {
    private static IsoView turned(int quarters) {
        var view = new IsoView(5, 5);
        view.turn(quarters);
        view.update(10);
        return view;
    }

    @Test
    void turnsAroundTheCenterAndBack() {
        var view = turned(1);
        var at = view.toView(7, 5, new Vector2());
        assertEquals(5, at.x, 1e-6);
        assertEquals(7, at.y, 1e-6);
        var back = view.fromView(at.x, at.y, new Vector2());
        assertEquals(7, back.x, 1e-6);
        assertEquals(5, back.y, 1e-6);
    }

    @Test
    void screenPointsMapBackToTheWorldPoint() {
        for (int q = 0; q < 4; q++) {
            var view = turned(q);
            var screen = view.toScreen(new Vector3(3, 8, 2), new Vector2());
            var world = view.screenToWorld(screen.x, screen.y, 2, new Vector2());
            assertEquals(3, world.x, 1e-4, "quarter " + q);
            assertEquals(8, world.y, 1e-4, "quarter " + q);
        }
    }

    @Test
    void facingTurnsWithTheView() {
        for (var d : Direction.values()) assertEquals(d, turned(0).facing(d));
        for (var d : Direction.values()) assertEquals(d, turned(4).facing(d));
        // Each quarter turn moves every facing on to the next diagonal on screen, the same way round.
        var once = turned(1);
        var next = once.facing(Direction.DOWN_RIGHT);
        assertEquals(once.facing(once.facing(Direction.DOWN_RIGHT)), turned(2).facing(Direction.DOWN_RIGHT));
        assertEquals(Direction.DOWN_RIGHT, turned(-1).facing(next));
    }

    @Test
    void unturnedViewMatchesIso() {
        var view = new IsoView(5, 5);
        view.update(0);
        var pos = new Vector3(2, 9, 1.5f);
        var screen = view.toScreen(pos, new Vector2());
        var iso = Iso.toScreen(pos, new Vector2());
        assertEquals(iso, screen);
        assertEquals(Iso.depth(pos), view.depth(pos), 1e-6);
    }
}
