package io.github.asdru22.fridium.components.control;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.ecs.Component;

/**
 * The direction an entity attacks in: a unit vector on the f and g axes. Unlike {@link Facing}, which only has the
 * four directions the sprites can show, this can point anywhere.
 */
public final class AimComponent implements Component {
	/** Starts toward the bottom right of the screen, matching the default {@link Facing}. */
	public final Vector2 dir = new Vector2(0, -1);
	/** The floor point being aimed at, on the f and g axes: under the mouse cursor for {@link MouseAimComponent}. */
	public final Vector2 target = new Vector2();
}
