package io.github.asdru22.fridium.components.physics;

import io.github.asdru22.fridium.ecs.Component;

/** Jumps with SPACE when on the floor, with an initial upward speed in tiles per second. */
public record JumpComponent(float speed) implements Component {
}
