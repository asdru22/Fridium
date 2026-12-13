package io.github.asdru22.fridium.components.physics;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Sorts the entity for drawing as if it stood on the floor below it, ignoring its height. For things that fly
 * through the air, like arrows, so they pass behind or in front of actors by where they are on the ground.
 */
public record GroundDepthComponent() implements Component {
}
