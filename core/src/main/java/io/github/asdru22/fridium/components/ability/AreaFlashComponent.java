package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side: a circle on the floor that only shows where something just acted, such as a taunt, sent to clients as a
 * {@link io.github.asdru22.fridium.net.NetKind#AREA}. {@link io.github.asdru22.fridium.systems.ability.AreaFlashSystem}
 * despawns it once {@link #left} runs out.
 */
public final class AreaFlashComponent implements Component {
    /**
     * Radius in tiles.
     */
    public final float radius;
    /**
     * Seconds it still shows.
     */
    public float left;

    public AreaFlashComponent(float radius, float seconds) {
        this.radius = radius;
        this.left = seconds;
    }
}
