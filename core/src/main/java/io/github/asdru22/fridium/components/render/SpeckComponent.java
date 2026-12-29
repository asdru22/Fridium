package io.github.asdru22.fridium.components.render;

import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Client side: draws the entity as a twinkling square of light at its
 * {@link io.github.asdru22.fridium.components.physics.TransformComponent}, such as a speck of XP dust. Something else
 * moves it; {@link io.github.asdru22.fridium.systems.render.world.SpeckSystem} only draws it.
 *
 * @param color colour at full brightness
 * @param size  side of the square, in game pixels
 * @param phase where in its twinkle it starts, in radians, so specks spawned together do not blink as one
 */
public record SpeckComponent(Color color, int size, float phase) implements Component {
}
