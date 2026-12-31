package io.github.asdru22.fridium.ui;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Hitbox;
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
        assertEquals(1, Collision.highestGround(level, Hitbox.ACTOR, spot.x, spot.y));
        assertEquals(3, spot.x, 0.05f);
        assertEquals(2.14f, spot.y, 0.05f);
    }

    @Test
    void aVaseIsItsMiddleWhereverPointedAt() {
        var b = Level.builder(5, 5);
        for (int f = 0; f < 5; f++) for (int g = 0; g < 5; g++) b.column(f, g, Blocks.stack(Blocks.GRASS));
        var level = b.column(2, 2, Blocks.stack(Blocks.GRASS, Blocks.VASE)).build();
        var view = IsoView.of(level);
        var pick = new GroundPick(level, view);
        for (float h = 1.1f; h < 1.8f; h += 0.1f) {
            var screen = view.toScreen(new Vector3(2, 2, h), new Vector2());
            var out = new Vector2();
            pick.at(screen.x, screen.y, out);
            assertEquals(new Vector2(2, 2), out, "pointed at height " + h);
            assertEquals(1, Collision.highestGround(level, Hitbox.ACTOR, out.x, out.y), "shots go for its foot");
        }
        var beside = view.toScreen(new Vector3(2.4f, 1.6f, 1), new Vector2());
        var out = new Vector2();
        pick.at(beside.x, beside.y, out);
        assertEquals(2.4f, out.x, 0.05f, "one aims past it on its own tile");
    }

    @Test
    void floorAgainstAWallIsNotOnTopOfIt() {
        var spot = pickDrawn(3, 2.4f, 1);
        assertEquals(1, Collision.highestGround(level, Hitbox.ACTOR, spot.x, spot.y));
    }
}
