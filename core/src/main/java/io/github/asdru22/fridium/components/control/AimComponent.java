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
     * The floor point being aimed at, on the f and g axes: under the mouse cursor for {@link MouseAimComponent}.
     */
    public final Vector2 target = new Vector2();
    /**
     * Server side: height of the ground at {@link #target}, for shots at something higher or lower than the shooter.
     */
    public float ground = Level.FLOOR_H;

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
