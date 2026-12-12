package io.github.asdru22.fridium.components;

import io.github.asdru22.fridium.ecs.Component;

/** Downward acceleration in tiles per second squared. Entities with gravity stand on the floor. */
public record Gravity(float accel) implements Component {
}
