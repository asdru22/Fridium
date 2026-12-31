package io.github.asdru22.fridium.components.control;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Component;

/**
 * The direction an entity attacks in: a unit vector on the f and g axes. Unlike
 * {@link io.github.asdru22.fridium.components.physics.FacingComponent}, which only has the
 * four directions the sprites can show, this can point anywhere.
 */
public final class AimComponent implements Component {
    /**
     * Starts toward the bottom right of the screen, matching a hero's default facing.
     */
    public final Vector2 dir = new Vector2(0, -1);
    /**
     * The point being aimed at: of the surface under the mouse cursor for {@link MouseAimComponent}, or the middle of the
     * creature there.
     */
    public final Vector3 target = new Vector3(0, 0, Level.FLOOR_H);
    /**
     * Server side: whether {@link #target} lies on a floor, and not on the side of a block or in a creature. Shots pass
     * over such a point and fly on ({@link io.github.asdru22.fridium.combat.Launch#rise}).
     */
    public boolean onFloor = true;

    /**
     * Points {@link #dir} from {@code from} to {@link #target} on the floor. A target within 0.1 tiles, on the entity's
     * own feet, keeps the last direction.
     */
    public void pointAt(Vector3 from) {
        float df = target.x - from.x;
        float dg = target.y - from.y;
        if (df * df + dg * dg >= 0.01f) dir.set(df, dg).nor();
    }
}
