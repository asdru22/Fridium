package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side: on a circle on the floor ({@link AreaComponent}) that only shows where something just acted, such as a
 * taunt, sent to clients as a {@link io.github.asdru22.fridium.components.net.NetKind#AREA}.
 * {@link io.github.asdru22.fridium.systems.ability.AreaFlashSystem} despawns it once {@link #left} runs out.
 */
public final class AreaFlashComponent implements Component {
    /**
     * Seconds it still shows.
     */
    public float left;

    public AreaFlashComponent(float seconds) {
        this.left = seconds;
    }
}
