package io.github.asdru22.fridium.components.physics;

import io.github.asdru22.fridium.components.control.ControlComponent;

/**
 * Jumps when its player presses SPACE on their client, if on the floor, with an initial upward speed of {@link #speed}
 * tiles per second. The speed is {@link io.github.asdru22.fridium.stats.Stat#JUMP_STRENGTH}, kept up to date like
 * {@link io.github.asdru22.fridium.components.control.WasdMovementComponent#speed}.
 */
public final class JumpComponent implements ControlComponent {
    public float speed;

    public JumpComponent(float speed) {
        this.speed = speed;
    }
}
