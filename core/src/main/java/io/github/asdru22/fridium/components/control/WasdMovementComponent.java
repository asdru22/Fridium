package io.github.asdru22.fridium.components.control;

import io.github.asdru22.fridium.ecs.Component;

/** Moves the entity with W, A, S, D, at {@code speed} tiles per second. */
public record WasdMovementComponent(float speed) implements Component {
}
