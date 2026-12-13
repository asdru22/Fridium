package io.github.asdru22.fridium.components.physics;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Downward acceleration in tiles per second squared. Entities with gravity stand on the floor.
 */
public record GravityComponent(float accel) implements Component {
}
