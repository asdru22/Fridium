package io.github.asdru22.fridium.components.render;

import io.github.asdru22.fridium.ecs.Component;

/**
 * A pulsing red circle on the floor around the entity's {@link io.github.asdru22.fridium.components.physics.TransformComponent}, marking where an ability will hit. Drawn by
 * {@link io.github.asdru22.fridium.systems.render.RenderSystem} above the floor tiles and under every actor.
 */
public final class AreaIndicatorComponent implements Component {
    /**
     * Radius in tiles.
     */
    public final float radius;
    /**
     * Seconds since it appeared, for fading in and pulsing.
     */
    public float age;

    public AreaIndicatorComponent(float radius) {
        this.radius = radius;
    }
}
