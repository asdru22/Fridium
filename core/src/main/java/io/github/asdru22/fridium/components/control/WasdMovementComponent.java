package io.github.asdru22.fridium.components.control;

/**
 * Moves the entity by its player's movement input (W, A, S, D on their client), at {@link #speed} tiles per second.
 * The speed is {@link io.github.asdru22.fridium.stats.Stat#MOVE_SPEED}: on the server
 * {@link io.github.asdru22.fridium.systems.physics.MovementStatsSystem} copies it from the stats every tick; on the
 * client, which predicts its own hero, the snapshot brings it ({@code MovementField}).
 */
public final class WasdMovementComponent implements ControlComponent {
    public float speed;

    public WasdMovementComponent(float speed) {
        this.speed = speed;
    }
}
