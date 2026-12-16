package io.github.asdru22.fridium.components.physics;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Sorts the entity for drawing as if it stood on the floor below it, ignoring its height. For things that fly
 * through the air, like arrows, so they pass behind or in front of actors by where they are on the ground.
 *
 * @param back tiles it sorts behind its position along each of the view's axes, away from the camera, for things
 *             drawn at the far side of their tile, such as doors
 */
public record GroundDepthComponent(float back) implements Component {
    /**
     * Sorting at its own position.
     */
    public GroundDepthComponent() {
        this(0);
    }
}
