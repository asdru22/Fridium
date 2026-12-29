package io.github.asdru22.fridium.ui;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.physics.Collision;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GroundPickTest {
    // A three block tower at tile (3, 3), with floor around it.
    private final Level level = Level.parse(
        ".......",
        ".......",
        ".......",
        "...3...",
        ".......",
        ".......",
        ".......");
    private final IsoView view = IsoView.of(level);
    private final GroundPick pick = new GroundPick(level, view);

    private Vector2 pickDrawn(float f, float g, float h) {
        var screen = view.toScreen(new Vector3(f, g, h), new Vector2());
        var out = new Vector2();
        pick.at(screen.x, screen.y, out);
        return out;
    }

    @Test
    void openFloorIsTheSpotItself() {
        var spot = pickDrawn(1, 1, 1);
        assertEquals(1, spot.x, 0.05f);
        assertEquals(1, spot.y, 0.05f);
    }

    @Test
    void topOfABlockIsTheSpotOnIt() {
        var spot = pickDrawn(3, 3, 4);
        assertEquals(3, spot.x, 0.05f);
        assertEquals(3, spot.y, 0.05f);
    }

    @Test
    void sideOfATowerStaysAtItsFoot() {
        // The middle of the face toward -g, well up the tower.
        var spot = pickDrawn(3, 2.5f, 2.5f);
        assertEquals(1, Collision.highestGround(level, spot.x, spot.y));
        assertEquals(3, spot.x, 0.05f);
        assertEquals(2.24f, spot.y, 0.05f);
    }

    @Test
    void floorAgainstAWallIsNotOnTopOfIt() {
        var spot = pickDrawn(3, 2.4f, 1);
        assertEquals(1, Collision.highestGround(level, spot.x, spot.y));
    }
}
