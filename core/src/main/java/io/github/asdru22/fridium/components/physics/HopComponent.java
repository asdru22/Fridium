package io.github.asdru22.fridium.components.physics;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Makes a walker that never jumps on purpose, like an orc, hop up steps too high to walk up: as soon as one blocks its
 * way, it leaps at {@code speed} tiles per second, if the step is at most {@code maxStep} blocks. Needs a
 * {@link GravityComponent} to come back down.
 */
public record HopComponent(float speed, float maxStep) implements Component {
}
