package io.github.asdru22.fridium.components.physics;

import io.github.asdru22.fridium.components.control.ControlComponent;

/**
 * Jumps when its player presses SPACE on their client, if on the floor, with an initial upward speed in tiles per second.
 */
public record JumpComponent(float speed) implements ControlComponent {
}
