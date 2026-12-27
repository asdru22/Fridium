package io.github.asdru22.fridium.components.physics;

import io.github.asdru22.fridium.components.control.ControlComponent;
import io.github.asdru22.fridium.physics.AirJumps;

/**
 * Jumps when its player presses SPACE on their client, if on the floor, with an initial upward speed of {@link #speed}
 * tiles per second. The speed is {@link io.github.asdru22.fridium.stats.Stat#JUMP_STRENGTH}, kept up to date like
 * {@link io.github.asdru22.fridium.components.control.WasdMovementComponent#speed}.
 */
public final class JumpComponent implements ControlComponent {
    public float speed;
    /**
     * Jumps it may make in the air before it lands again: {@link io.github.asdru22.fridium.stats.Stat#AIR_JUMPS}, kept up
     * to date like {@link #speed}.
     */
    public int airJumps;
    /**
     * Those it made, on the server; the client keeps its own in its
     * {@link io.github.asdru22.fridium.components.net.PredictionComponent}.
     */
    public final AirJumps air = new AirJumps();

    public JumpComponent(float speed) {
        this.speed = speed;
    }
}
