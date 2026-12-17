package io.github.asdru22.fridium.components.render;

import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.ecs.Component;

/**
 * A circle on the floor around the entity's {@link io.github.asdru22.fridium.components.physics.TransformComponent},
 * marking where an area effect reaches. Its radius, colour, fill and pulse come from the server's
 * {@link io.github.asdru22.fridium.components.ability.AreaComponent} through
 * {@code net.sync.AreaField}. Drawn by
 * {@link io.github.asdru22.fridium.systems.render.RenderSystem} above the floor tiles and under every actor.
 */
public final class AreaIndicatorComponent implements Component {
    /**
     * Radius in tiles.
     */
    public float radius;
    /**
     * Tint of the circle; set in place, never shared.
     */
    public final Color color = new Color(Color.WHITE);
    /**
     * True for a solid outline around a faint fill, false for the outline alone.
     */
    public boolean fill;
    /**
     * Whether its opacity throbs; steady when false.
     */
    public boolean pulse;
    /**
     * Seconds since it appeared, for fading in and pulsing.
     */
    public float age;
}
