package io.github.asdru22.fridium.components.control;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Moves the entity by its player's movement input (W, A, S, D on their client), at {@code speed} tiles per second.
 */
public record WasdMovementComponent(float speed) implements Component {
}
