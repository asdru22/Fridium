package io.github.asdru22.fridium.components.render;

import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Client side, on the replica of a thing lying or standing in the world that players should find, such as an item or a
 * grave: a vertical light beam over it, drawn by {@link io.github.asdru22.fridium.systems.render.world.RenderSystem}.
 *
 * @param color   never changed in place
 * @param height  how tall it is, in game pixels
 * @param centerX game pixels from the sprite's left edge to the middle of the beam
 * @param footY   game pixels from the sprite's bottom edge up to where the beam starts
 */
public record LightBeamComponent(Color color, float height, float centerX, float footY) implements Component {
}
